package com.canting.module.f2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.api.MasterQueryApi;
import com.canting.common.dto.ParamDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.module.f2.dto.ParamResponse;
import com.canting.module.f2.dto.ParamUpdateRequest;
import com.canting.module.f2.entity.ReplenishmentParam;
import com.canting.module.f2.mapper.ReplenishmentParamMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 补货参数（UC-24）：查询（生效日期 ≤ 当天的版本列表）与修改（保存为新版本，不追溯已生成建议）。
 * 校验口径（编码规范 §9.2）：服务水平 [0.80, 0.99]、提前期 1–7 天、MOQ 为正且为箱规整数倍、
 * 预测窗口 7–56 天、生效日期不早于今天；不满足统一 422 + 42200。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParamService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final ReplenishmentParamMapper paramMapper;
    private final MasterQueryApi masterQueryApi;

    /** 参数版本列表（skuId 可空 = 全部 SKU）：按 skuId 升序、生效日期降序（同 SKU 最新版本在前）。 */
    public List<ParamResponse> listVersions(Long storeId, Long skuId) {
        LambdaQueryWrapper<ReplenishmentParam> qw = new LambdaQueryWrapper<ReplenishmentParam>()
                .eq(ReplenishmentParam::getStoreId, storeId)
                .orderByAsc(ReplenishmentParam::getSkuId)
                .orderByDesc(ReplenishmentParam::getEffectiveDate)
                .orderByDesc(ReplenishmentParam::getParamId);
        if (skuId != null) {
            qw.eq(ReplenishmentParam::getSkuId, skuId);
        }
        List<ReplenishmentParam> list = paramMapper.selectList(qw);
        Map<Long, SkuDto> cache = new HashMap<>();
        return list.stream()
                .map(p -> toResponse(p, cache.computeIfAbsent(p.getSkuId(), masterQueryApi::sku), null))
                .toList();
    }

    /**
     * 修改参数 → 保存为新版本：同 (store, sku, effectiveDate) 已存在则更新该版本，否则插入新行；
     * 返回新版本（versionOf = 被修改的 paramId）。
     */
    @Transactional(rollbackFor = Exception.class)
    public ParamResponse update(Long paramId, ParamUpdateRequest req, Long operatorUserId) {
        ReplenishmentParam old = paramMapper.selectById(paramId);
        if (old == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "补货参数不存在: " + paramId);
        }
        AccessGuard.requireStore(old.getStoreId());
        validate(req);

        ReplenishmentParam same = paramMapper.selectOne(new LambdaQueryWrapper<ReplenishmentParam>()
                .eq(ReplenishmentParam::getStoreId, old.getStoreId())
                .eq(ReplenishmentParam::getSkuId, old.getSkuId())
                .eq(ReplenishmentParam::getEffectiveDate, req.effectiveDate()));
        ReplenishmentParam target;
        if (same != null) {
            target = same;
        } else {
            target = new ReplenishmentParam();
            target.setStoreId(old.getStoreId());
            target.setSkuId(old.getSkuId());
            target.setEffectiveDate(req.effectiveDate());
            target.setIsActive(true);
        }
        target.setServiceLevel(req.serviceLevel());
        target.setLeadTimeDays(req.leadTimeDays());
        target.setMoq(req.moq());
        target.setCartonQty(req.cartonQty());
        target.setAvgWindowDays(req.avgWindowDays());
        target.setUpdatedBy(operatorUserId);
        if (target.getParamId() == null) {
            paramMapper.insert(target);
        } else {
            paramMapper.updateById(target);
        }
        log.info("补货参数已保存 paramId={} versionOf={} storeId={} skuId={} effectiveDate={} operator={}",
                target.getParamId(), old.getParamId(), target.getStoreId(), target.getSkuId(),
                target.getEffectiveDate(), operatorUserId);
        return toResponse(target, masterQueryApi.sku(target.getSkuId()), old.getParamId());
    }

    /** 当前生效参数（effective_date ≤ date 的最新一条）；无则 null。 */
    public ReplenishmentParam effectiveEntity(Long storeId, Long skuId, LocalDate date) {
        if (storeId == null || skuId == null || date == null) {
            return null;
        }
        List<ReplenishmentParam> list = paramMapper.selectList(new LambdaQueryWrapper<ReplenishmentParam>()
                .eq(ReplenishmentParam::getStoreId, storeId)
                .eq(ReplenishmentParam::getSkuId, skuId)
                .eq(ReplenishmentParam::getIsActive, true)
                .le(ReplenishmentParam::getEffectiveDate, date)
                .orderByDesc(ReplenishmentParam::getEffectiveDate)
                .orderByDesc(ReplenishmentParam::getParamId));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 门面用：某门店某 SKU 当前（今天）生效的补货参数；无则 null。 */
    public ParamDto effectiveParam(Long storeId, Long skuId, LocalDate date) {
        ReplenishmentParam p = effectiveEntity(storeId, skuId, date);
        if (p == null) {
            return null;
        }
        return new ParamDto(p.getParamId(), p.getStoreId(), p.getSkuId(), p.getLeadTimeDays(), p.getServiceLevel(),
                p.getMoq(), p.getCartonQty(), p.getAvgWindowDays(), p.getEffectiveDate(), p.getIsActive());
    }

    private static void validate(ParamUpdateRequest req) {
        LocalDate today = LocalDate.now(ZONE);
        if (req.serviceLevel().compareTo(new BigDecimal("0.80")) < 0
                || req.serviceLevel().compareTo(new BigDecimal("0.99")) > 0) {
            throw new BizException(ErrorCode.BIZ_RULE, "服务水平须在 0.80–0.99 之间");
        }
        if (req.leadTimeDays() < 1 || req.leadTimeDays() > 7) {
            throw new BizException(ErrorCode.BIZ_RULE, "提前期须在 1–7 天之间");
        }
        if (req.moq().signum() <= 0 || req.cartonQty().signum() <= 0) {
            throw new BizException(ErrorCode.BIZ_RULE, "MOQ 与箱规必须大于 0");
        }
        if (req.moq().remainder(req.cartonQty()).compareTo(BigDecimal.ZERO) != 0) {
            throw new BizException(ErrorCode.BIZ_RULE, "MOQ 必须为箱规的整数倍");
        }
        if (req.avgWindowDays() < 7 || req.avgWindowDays() > 56) {
            throw new BizException(ErrorCode.BIZ_RULE, "预测窗口须在 7–56 天之间");
        }
        if (req.effectiveDate().isBefore(today)) {
            throw new BizException(ErrorCode.BIZ_RULE, "生效日期不得早于今天");
        }
    }

    private static ParamResponse toResponse(ReplenishmentParam p, SkuDto sku, Long versionOf) {
        return new ParamResponse(p.getParamId(), p.getStoreId(), p.getSkuId(),
                sku == null ? null : sku.skuName(), sku == null ? null : sku.baseUnit(), versionOf,
                p.getLeadTimeDays(), p.getServiceLevel(), p.getMoq(), p.getCartonQty(), p.getAvgWindowDays(),
                p.getEffectiveDate(), p.getIsActive(), p.getUpdatedBy());
    }
}
