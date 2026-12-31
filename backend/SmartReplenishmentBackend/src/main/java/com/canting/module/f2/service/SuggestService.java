package com.canting.module.f2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.api.InventoryQueryApi;
import com.canting.common.api.MasterQueryApi;
import com.canting.common.api.OrderQueryApi;
import com.canting.common.dto.BatchDto;
import com.canting.common.dto.CalendarEventDto;
import com.canting.common.dto.InTransitDto;
import com.canting.common.dto.SalesDailyDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.StoreDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.module.f2.client.ForecastClient;
import com.canting.module.f2.dto.AlgoBatchInfo;
import com.canting.module.f2.dto.AlgoEvent;
import com.canting.module.f2.dto.AlgoHistoryPoint;
import com.canting.module.f2.dto.AlgoParam;
import com.canting.module.f2.dto.AlgoSkuInput;
import com.canting.module.f2.dto.AlgoSuggestItem;
import com.canting.module.f2.dto.AlgoSuggestRequest;
import com.canting.module.f2.dto.AlgoSuggestResponse;
import com.canting.module.f2.dto.RecalculateResponse;
import com.canting.module.f2.dto.SuggestionCardResponse;
import com.canting.module.f2.dto.SuggestionItemResponse;
import com.canting.module.f2.dto.SuggestionResponse;
import com.canting.module.f2.entity.DemandForecast;
import com.canting.module.f2.entity.ReplenishmentParam;
import com.canting.module.f2.entity.ReplenishmentSuggestion;
import com.canting.module.f2.entity.SuggestionItem;
import com.canting.module.f2.mapper.DemandForecastMapper;
import com.canting.module.f2.mapper.ReplenishmentParamMapper;
import com.canting.module.f2.mapper.ReplenishmentSuggestionMapper;
import com.canting.module.f2.mapper.SuggestionItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * F2 核心编排（UC-21 定时生成 / UC-23 手动重算 / UC-22 读取已发布建议）：
 * 读参数 → 经门面取销量/日历/可用库存/在途/批次效期 → 调算法（失败用 Java 降级）→ 同事务写
 * rp_forecast / rp_suggestion / rp_suggestion_item，旧 PUBLISHED 置 SUPERSEDED。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SuggestService {

    public static final String MODE_SCHEDULED = "SCHEDULED";
    public static final String MODE_MANUAL = "MANUAL";
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final ReplenishmentParamMapper paramMapper;
    private final DemandForecastMapper forecastMapper;
    private final ReplenishmentSuggestionMapper suggestionMapper;
    private final SuggestionItemMapper itemMapper;
    private final MasterQueryApi masterQueryApi;
    private final ObjectProvider<InventoryQueryApi> inventoryQueryApiProvider;
    private final ObjectProvider<OrderQueryApi> orderQueryApiProvider;
    private final ForecastClient forecastClient;

    /** 手动重算（UC-23）：成功返回新版本信息；旧 PUBLISHED 已被置 SUPERSEDED。 */
    @Transactional(rollbackFor = Exception.class)
    public RecalculateResponse recalculate(Long storeId, LocalDate sugDate, Long operatorUserId) {
        return generate(storeId, sugDate, MODE_MANUAL, operatorUserId);
    }

    /**
     * 生成某门店某建议日期的补货建议并直接发布（versionNo = 该店该日最大版本号 + 1）。
     */
    @Transactional(rollbackFor = Exception.class)
    public RecalculateResponse generate(Long storeId, LocalDate sugDate, String generateMode, Long operatorUserId) {
        if (storeId == null || sugDate == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "storeId 与 sugDate 不能为空");
        }
        StoreDto store = masterQueryApi.store(storeId);
        if (store == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在: " + storeId);
        }
        List<Long> skuIds = masterQueryApi.assortment(storeId, sugDate);
        if (skuIds == null || skuIds.isEmpty()) {
            skuIds = masterQueryApi.skus(storeId, "ENABLED").stream().map(SkuDto::skuId).toList();
        }
        if (skuIds.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_RULE, "该门店没有可补货的 SKU");
        }

        LocalDate histFrom = sugDate.minusDays(56);
        LocalDate histTo = sugDate.minusDays(1);
        List<SalesDailyDto> sales = masterQueryApi.salesDaily(storeId, null, histFrom, histTo);
        Map<Long, List<SalesDailyDto>> salesBySku = sales.stream()
                .collect(Collectors.groupingBy(SalesDailyDto::skuId));
        List<CalendarEventDto> events = masterQueryApi.calendar(storeId, histFrom, sugDate);

        Map<Long, SkuDto> skuMap = new HashMap<>();
        for (Long skuId : skuIds) {
            SkuDto sku = masterQueryApi.sku(skuId);
            if (sku == null) {
                log.warn("SKU 主数据不存在，跳过 skuId={}", skuId);
            } else {
                skuMap.put(skuId, sku);
            }
        }
        if (skuMap.isEmpty()) {
            throw new BizException(ErrorCode.NOT_FOUND, "没有可用的 SKU 主数据");
        }
        Map<String, BigDecimal> categoryDailyAvg = categoryDailyAvg(skuMap, salesBySku, sugDate);
        Map<Long, ReplenishmentParam> paramMap = effectiveParams(storeId, skuIds, sugDate);

        List<AlgoSkuInput> inputs = new ArrayList<>();
        for (Long skuId : skuIds) {
            SkuDto sku = skuMap.get(skuId);
            if (sku == null) {
                continue;
            }
            ReplenishmentParam param = paramMap.get(skuId);
            if (param == null) {
                log.warn("SKU 缺少生效补货参数，使用默认值 storeId={} skuId={}", storeId, skuId);
                param = defaultParam(storeId, skuId, sugDate);
            }
            List<AlgoHistoryPoint> history = salesBySku.getOrDefault(skuId, List.of()).stream()
                    .map(s -> new AlgoHistoryPoint(s.saleDate(), s.qtySold()))
                    .toList();
            List<AlgoEvent> evs = events.stream()
                    .map(e -> new AlgoEvent(e.eventDate(), e.eventType(), e.upliftFactor()))
                    .toList();
            AlgoParam algoParam = new AlgoParam(param.getLeadTimeDays(), param.getServiceLevel(), param.getMoq(),
                    param.getCartonQty(), param.getAvgWindowDays());
            inputs.add(new AlgoSkuInput(skuId, history, evs, algoParam,
                    availableQty(storeId, skuId), inTransitQty(storeId, skuId), earliestBatch(storeId, skuId),
                    categoryDailyAvg.get(sku.categoryCode())));
        }
        if (inputs.isEmpty()) {
            throw new BizException(ErrorCode.NOT_FOUND, "没有可用的 SKU 主数据");
        }

        AlgoSuggestRequest algoRequest = new AlgoSuggestRequest(storeId, sugDate, inputs);
        AlgoSuggestResponse algoResponse;
        boolean degraded = false;
        try {
            algoResponse = forecastClient.suggest(algoRequest);
        } catch (Exception e) {
            log.warn("补货算法服务不可用，改用 Java 降级算法 storeId={} sugDate={}：{}", storeId, sugDate, e.getMessage());
            try {
                algoResponse = forecastClient.fallbackSuggest(algoRequest);
            } catch (Exception ex) {
                log.error("Java 降级算法也失败 storeId={} sugDate={}", storeId, sugDate, ex);
                throw new BizException(ErrorCode.SERVICE_UNAVAILABLE, "算法服务不可用，且降级计算失败");
            }
            degraded = true;
        }
        Map<Long, AlgoSuggestItem> bySku = new HashMap<>();
        for (AlgoSuggestItem it : algoResponse.items()) {
            if (it != null && it.skuId() != null) {
                bySku.put(it.skuId(), it);
            }
        }

        LocalDateTime now = LocalDateTime.now(ZONE);
        // 1) 旧 PUBLISHED → SUPERSEDED
        List<ReplenishmentSuggestion> published = suggestionMapper.selectList(new LambdaQueryWrapper<ReplenishmentSuggestion>()
                .eq(ReplenishmentSuggestion::getStoreId, storeId)
                .eq(ReplenishmentSuggestion::getSugDate, sugDate)
                .eq(ReplenishmentSuggestion::getStatus, "PUBLISHED")
                .orderByDesc(ReplenishmentSuggestion::getSugId));
        Long supersededSugId = null;
        for (ReplenishmentSuggestion old : published) {
            if (supersededSugId == null) {
                supersededSugId = old.getSugId();
            }
            old.setStatus("SUPERSEDED");
            suggestionMapper.updateById(old);
        }
        // 2) 新版本号 = 该店该日最大 versionNo + 1
        int maxVersion = suggestionMapper.selectList(new LambdaQueryWrapper<ReplenishmentSuggestion>()
                        .select(ReplenishmentSuggestion::getVersionNo)
                        .eq(ReplenishmentSuggestion::getStoreId, storeId)
                        .eq(ReplenishmentSuggestion::getSugDate, sugDate))
                .stream().map(ReplenishmentSuggestion::getVersionNo).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(0);
        ReplenishmentSuggestion head = new ReplenishmentSuggestion();
        head.setStoreId(storeId);
        head.setSugDate(sugDate);
        head.setGenerateMode(generateMode);
        head.setVersionNo(maxVersion + 1);
        head.setStatus("PUBLISHED");
        head.setCreatedBy(operatorUserId);
        head.setCreatedAt(now);
        head.setPublishedAt(now);
        suggestionMapper.insert(head);

        // 3) 明细 + 预测（uk_forecast 幂等 upsert）
        int itemCount = 0;
        for (AlgoSkuInput in : inputs) {
            AlgoSuggestItem it = bySku.get(in.skuId());
            if (it == null) {
                log.warn("算法未返回该 SKU 的结果，跳过 skuId={} storeId={} sugDate={}", in.skuId(), storeId, sugDate);
                continue;
            }
            DemandForecast fc = forecastMapper.selectOne(new LambdaQueryWrapper<DemandForecast>()
                    .eq(DemandForecast::getStoreId, storeId)
                    .eq(DemandForecast::getSkuId, in.skuId())
                    .eq(DemandForecast::getForecastDate, sugDate)
                    .eq(DemandForecast::getModelVersion, ForecastClient.MODEL_VERSION));
            if (fc == null) {
                fc = new DemandForecast();
                fc.setStoreId(storeId);
                fc.setSkuId(in.skuId());
                fc.setForecastDate(sugDate);
                fc.setModelVersion(ForecastClient.MODEL_VERSION);
                fc.setPredQty(it.forecastQty());
                fc.setLowerQty(it.lowerQty());
                fc.setUpperQty(it.upperQty());
                fc.setCreatedAt(now);
                forecastMapper.insert(fc);
            } else {
                fc.setPredQty(it.forecastQty());
                fc.setLowerQty(it.lowerQty());
                fc.setUpperQty(it.upperQty());
                forecastMapper.updateById(fc);
            }

            SuggestionItem item = new SuggestionItem();
            item.setSugId(head.getSugId());
            item.setForecastId(fc.getForecastId());
            item.setSkuId(in.skuId());
            item.setForecastQty(it.forecastQty());
            item.setSafetyStock(it.safetyStock());
            item.setTargetStock(it.targetStock());
            item.setAvailableQty(nz(in.availableQty()));
            item.setInTransitQty(nz(in.inTransitQty()));
            item.setNetDemand(it.netDemand());
            item.setSuggestQty(it.suggestQty());
            item.setSuggestMin(it.suggestMin());
            item.setSuggestMax(it.suggestMax());
            item.setConfidence(it.confidence());
            String note = it.constraintNote() == null ? "" : it.constraintNote();
            if (degraded && !note.contains(ForecastClient.DEGRADED_NOTE)) {
                note = note.isBlank() ? ForecastClient.DEGRADED_NOTE : note + "；" + ForecastClient.DEGRADED_NOTE;
            }
            if (note.length() > 200) {
                note = note.substring(0, 200);
            }
            item.setConstraintNote(note);
            item.setAlgoDegraded(degraded);
            item.setForecastMethod(it.forecastMethod());
            item.setSigma(it.sigma());
            item.setServiceLevel(in.param().serviceLevel());
            item.setLeadTimeDays(in.param().leadTimeDays());
            item.setMoq(in.param().moq());
            item.setCartonQty(in.param().cartonQty());
            item.setSampleWeeks(it.sampleWeeks());
            itemMapper.insert(item);
            itemCount++;
        }
        log.info("补货建议已发布 storeId={} sugDate={} mode={} version={} items={} degraded={}",
                storeId, sugDate, generateMode, head.getVersionNo(), itemCount, degraded);
        return new RecalculateResponse(head.getSugId(), storeId, sugDate, generateMode, head.getVersionNo(),
                "PUBLISHED", supersededSugId, itemCount);
    }

    /** 当前 PUBLISHED 建议头（无则 null）。 */
    public ReplenishmentSuggestion findPublished(Long storeId, LocalDate sugDate) {
        if (storeId == null || sugDate == null) {
            return null;
        }
        List<ReplenishmentSuggestion> list = suggestionMapper.selectList(new LambdaQueryWrapper<ReplenishmentSuggestion>()
                .eq(ReplenishmentSuggestion::getStoreId, storeId)
                .eq(ReplenishmentSuggestion::getSugDate, sugDate)
                .eq(ReplenishmentSuggestion::getStatus, "PUBLISHED")
                .orderByDesc(ReplenishmentSuggestion::getSugId));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 某建议头的明细（按 skuId 升序）。 */
    public List<SuggestionItem> listItems(Long sugId) {
        return itemMapper.selectList(new LambdaQueryWrapper<SuggestionItem>()
                .eq(SuggestionItem::getSugId, sugId).orderByAsc(SuggestionItem::getSkuId));
    }

    /** REST 查看（UC-22）：无建议抛 404。 */
    public SuggestionResponse getPublished(Long storeId, LocalDate sugDate) {
        ReplenishmentSuggestion head = findPublished(storeId, sugDate);
        if (head == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "该日期暂无补货建议");
        }
        List<SuggestionItem> items = listItems(head.getSugId());
        Map<Long, SkuDto> skuCache = new HashMap<>();
        List<SuggestionItemResponse> itemViews = items.stream()
                .map(it -> toItemResponse(it, skuCache.computeIfAbsent(it.getSkuId(), masterQueryApi::sku)))
                .toList();
        SuggestionCardResponse card = new SuggestionCardResponse(head.getSugId(), head.getGenerateMode(),
                head.getVersionNo(), head.getStatus(), head.getCreatedAt(), toOffset(head.getPublishedAt()),
                head.getCreatedBy(), itemViews.size(), itemViews);
        return new SuggestionResponse(storeId, sugDate, List.of(card));
    }

    public static SuggestionItemResponse toItemResponse(SuggestionItem it, SkuDto sku) {
        return new SuggestionItemResponse(
                it.getItemId(), it.getSkuId(),
                sku == null ? null : sku.skuName(),
                sku == null ? null : sku.baseUnit(),
                sku == null ? null : sku.categoryCode(),
                it.getForecastQty(), it.getSafetyStock(), it.getTargetStock(), it.getAvailableQty(),
                it.getInTransitQty(), it.getNetDemand(), it.getSuggestQty(), it.getSuggestMin(), it.getSuggestMax(),
                it.getConfidence(), it.getConstraintNote(), it.getAlgoDegraded(), it.getForecastMethod(), it.getSigma(),
                it.getServiceLevel(), it.getLeadTimeDays(), it.getMoq(), it.getCartonQty(), it.getSampleWeeks());
    }

    public static java.time.OffsetDateTime toOffset(LocalDateTime t) {
        return t == null ? null : t.atZone(ZONE).toOffsetDateTime();
    }

    // ------------------------------------------------------------ 取数工具
    private Map<Long, ReplenishmentParam> effectiveParams(Long storeId, List<Long> skuIds, LocalDate sugDate) {
        List<ReplenishmentParam> params = paramMapper.selectList(new LambdaQueryWrapper<ReplenishmentParam>()
                .eq(ReplenishmentParam::getStoreId, storeId)
                .in(ReplenishmentParam::getSkuId, skuIds)
                .eq(ReplenishmentParam::getIsActive, true)
                .le(ReplenishmentParam::getEffectiveDate, sugDate)
                .orderByDesc(ReplenishmentParam::getEffectiveDate)
                .orderByDesc(ReplenishmentParam::getParamId));
        Map<Long, ReplenishmentParam> map = new HashMap<>();
        for (ReplenishmentParam p : params) {
            map.putIfAbsent(p.getSkuId(), p);
        }
        return map;
    }

    private static ReplenishmentParam defaultParam(Long storeId, Long skuId, LocalDate sugDate) {
        ReplenishmentParam p = new ReplenishmentParam();
        p.setStoreId(storeId);
        p.setSkuId(skuId);
        p.setLeadTimeDays(1);
        p.setServiceLevel(new BigDecimal("0.9500"));
        p.setMoq(BigDecimal.ONE);
        p.setCartonQty(BigDecimal.ONE);
        p.setAvgWindowDays(28);
        p.setEffectiveDate(sugDate);
        p.setIsActive(true);
        return p;
    }

    /** 冷启动用的“同店同品类日均”：近 28 天该品类全部在售 SKU 总销量 ÷ 28 ÷ 该品类 SKU 数。 */
    private static Map<String, BigDecimal> categoryDailyAvg(Map<Long, SkuDto> skuMap,
                                                            Map<Long, List<SalesDailyDto>> salesBySku, LocalDate sugDate) {
        LocalDate from = sugDate.minusDays(28);
        Map<String, BigDecimal> totals = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        for (SkuDto sku : skuMap.values()) {
            if (sku.categoryCode() == null) {
                continue;
            }
            counts.merge(sku.categoryCode(), 1, Integer::sum);
            for (SalesDailyDto s : salesBySku.getOrDefault(sku.skuId(), List.of())) {
                if (!s.saleDate().isBefore(from) && s.saleDate().isBefore(sugDate) && s.qtySold() != null) {
                    totals.merge(sku.categoryCode(), s.qtySold(), BigDecimal::add);
                }
            }
        }
        Map<String, BigDecimal> out = new HashMap<>();
        for (Map.Entry<String, BigDecimal> e : totals.entrySet()) {
            int n = counts.getOrDefault(e.getKey(), 1);
            BigDecimal avg = e.getValue().divide(BigDecimal.valueOf(28L * n), 3, RoundingMode.HALF_UP);
            if (avg.signum() > 0) {
                out.put(e.getKey(), avg);
            }
        }
        return out;
    }

    /** 可用库存（F4 门面；F4 未落地时按 0 并 WARN）。 */
    private BigDecimal availableQty(Long storeId, Long skuId) {
        InventoryQueryApi api = inventoryQueryApiProvider.getIfAvailable();
        if (api == null) {
            log.warn("InventoryQueryApi 未就绪（F4 未接入），可用库存按 0 处理 storeId={} skuId={}", storeId, skuId);
            return BigDecimal.ZERO;
        }
        try {
            BigDecimal v = api.availability(storeId, skuId);
            return v == null || v.signum() < 0 ? BigDecimal.ZERO : v;
        } catch (Exception e) {
            log.warn("InventoryQueryApi.availability 调用失败，按 0 处理 storeId={} skuId={}: {}", storeId, skuId, e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    /** 在途量（F3 门面；F3 未落地时按 0 并 WARN）。 */
    private BigDecimal inTransitQty(Long storeId, Long skuId) {
        OrderQueryApi api = orderQueryApiProvider.getIfAvailable();
        if (api == null) {
            log.warn("OrderQueryApi 未就绪（F3 未接入），在途量按 0 处理 storeId={} skuId={}", storeId, skuId);
            return BigDecimal.ZERO;
        }
        try {
            InTransitDto dto = api.inTransit(storeId, skuId);
            if (dto == null || dto.qty() == null || dto.qty().signum() < 0) {
                return BigDecimal.ZERO;
            }
            return dto.qty();
        } catch (Exception e) {
            log.warn("OrderQueryApi.inTransit 调用失败，按 0 处理 storeId={} skuId={}: {}", storeId, skuId, e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    /** 最早到期批次（F4 门面 batches；无实现或无批次时返回空 BatchInfo）。 */
    private AlgoBatchInfo earliestBatch(Long storeId, Long skuId) {
        InventoryQueryApi api = inventoryQueryApiProvider.getIfAvailable();
        if (api == null) {
            return new AlgoBatchInfo(null, BigDecimal.ZERO);
        }
        try {
            List<BatchDto> batches = api.batches(storeId, skuId, true);
            if (batches == null || batches.isEmpty()) {
                return new AlgoBatchInfo(null, BigDecimal.ZERO);
            }
            BatchDto earliest = batches.stream()
                    .filter(b -> b.expiryDate() != null && b.availableQty() != null && b.availableQty().signum() > 0)
                    .min((a, b) -> {
                        int c = a.expiryDate().compareTo(b.expiryDate());
                        if (c != 0) {
                            return c;
                        }
                        if (a.firstReceivedAt() != null && b.firstReceivedAt() != null) {
                            return a.firstReceivedAt().compareTo(b.firstReceivedAt());
                        }
                        return Long.compare(a.batchId() == null ? 0 : a.batchId(), b.batchId() == null ? 0 : b.batchId());
                    })
                    .orElse(null);
            if (earliest == null) {
                return new AlgoBatchInfo(null, BigDecimal.ZERO);
            }
            return new AlgoBatchInfo(earliest.expiryDate(), earliest.availableQty());
        } catch (Exception e) {
            log.warn("InventoryQueryApi.batches 调用失败，忽略批次效期 storeId={} skuId={}: {}", storeId, skuId, e.getMessage());
            return new AlgoBatchInfo(null, BigDecimal.ZERO);
        }
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

}
