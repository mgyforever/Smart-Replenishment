package com.canting.module.f2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.api.MasterQueryApi;
import com.canting.common.dto.SalesDailyDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.StoreDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.module.f2.client.ForecastClient;
import com.canting.module.f2.dto.AlgoBacktestItem;
import com.canting.module.f2.dto.AlgoBacktestRequest;
import com.canting.module.f2.dto.AlgoBacktestResponse;
import com.canting.module.f2.dto.AlgoBacktestResult;
import com.canting.module.f2.dto.AlgoBacktestSample;
import com.canting.module.f2.dto.BacktestResponse;
import com.canting.module.f2.entity.BacktestRecord;
import com.canting.module.f2.mapper.BacktestRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 回测（UC-25）：对区间最后 4 周（28 天）滚动留出，每天用此前 4 周 WMA 生成预测，与实际销量比较；
 * 调用 FastAPI /algo/v1/replenishment/backtest 计算 MAPE / Bias，结果写入 rp_backtest（scope=ALL）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BacktestService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int HOLD_OUT_DAYS = 28;

    private final BacktestRecordMapper backtestRecordMapper;
    private final MasterQueryApi masterQueryApi;
    private final ForecastClient forecastClient;

    @Transactional(rollbackFor = Exception.class)
    public BacktestResponse run(Long storeId, LocalDate startDate, LocalDate endDate) {
        StoreDto store = masterQueryApi.store(storeId);
        if (store == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在: " + storeId);
        }
        if (startDate.isAfter(endDate)) {
            throw new BizException(ErrorCode.BIZ_RULE, "回测开始日期不能晚于结束日期");
        }
        if (startDate.plusDays(HOLD_OUT_DAYS - 1).isAfter(endDate)) {
            throw new BizException(ErrorCode.BIZ_RULE, "回测区间至少 28 天（滚动留出 4 周）");
        }
        LocalDate trainFrom = startDate.minusDays(56);
        List<Long> skuIds = masterQueryApi.assortment(storeId, endDate);
        if (skuIds == null || skuIds.isEmpty()) {
            skuIds = masterQueryApi.skus(storeId, "ENABLED").stream().map(SkuDto::skuId).toList();
        }
        if (skuIds.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_RULE, "该门店没有可回测的 SKU");
        }
        List<SalesDailyDto> sales = masterQueryApi.salesDaily(storeId, null, trainFrom, endDate);
        Map<Long, Map<LocalDate, Double>> bySku = new HashMap<>();
        Map<Long, LocalDate> firstSale = new HashMap<>();
        for (SalesDailyDto s : sales) {
            if (s.qtySold() == null || s.qtySold().doubleValue() <= 0) {
                continue;
            }
            bySku.computeIfAbsent(s.skuId(), k -> new HashMap<>()).put(s.saleDate(), s.qtySold().doubleValue());
            LocalDate cur = firstSale.get(s.skuId());
            if (cur == null || s.saleDate().isBefore(cur)) {
                firstSale.put(s.skuId(), s.saleDate());
            }
        }

        LocalDate firstTarget = endDate.minusDays(HOLD_OUT_DAYS - 1);
        List<AlgoBacktestSample> samples = new ArrayList<>();
        for (Long skuId : skuIds) {
            Map<LocalDate, Double> series = bySku.getOrDefault(skuId, Map.of());
            if (series.isEmpty()) {
                continue;
            }
            LocalDate first = firstSale.get(skuId);
            if (first == null || first.isAfter(firstTarget.minusDays(28))) {
                log.info("回测跳过 SKU（训练窗口不足 28 天）storeId={} skuId={} firstSale={}", storeId, skuId, first);
                continue;
            }
            for (LocalDate d = firstTarget; !d.isAfter(endDate); d = d.plusDays(1)) {
                double actual = series.getOrDefault(d, 0.0);
                double pred = wmaBefore(series, d);
                samples.add(new AlgoBacktestSample(d, bd(actual), bd(pred)));
            }
        }
        if (samples.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_RULE, "区间内没有可回测的样本（有效销售历史不足）");
        }

        AlgoBacktestResponse resp;
        try {
            resp = forecastClient.backtest(new AlgoBacktestRequest(List.of(new AlgoBacktestItem(0L, samples))));
        } catch (Exception e) {
            log.warn("回测算法服务不可用 storeId={}：{}", storeId, e.getMessage());
            throw new BizException(ErrorCode.SERVICE_UNAVAILABLE, "算法服务不可用，回测失败");
        }
        if (resp.items() == null || resp.items().isEmpty()) {
            throw new BizException(ErrorCode.SERVICE_UNAVAILABLE, "算法服务返回空结果，回测失败");
        }
        AlgoBacktestResult r = resp.items().get(0);
        BacktestRecord rec = new BacktestRecord();
        rec.setStoreId(storeId);
        rec.setStartDate(startDate);
        rec.setEndDate(endDate);
        rec.setScope("ALL");
        rec.setMape(r.mape());
        rec.setBias(r.bias());
        rec.setSampleCount(r.sampleCount() == null ? 0 : r.sampleCount());
        rec.setModelVersion(ForecastClient.MODEL_VERSION);
        rec.setCreatedAt(LocalDateTime.now(ZONE));
        backtestRecordMapper.insert(rec);
        log.info("回测完成 storeId={} {}~{} mape={} bias={} samples={}", storeId, startDate, endDate, r.mape(), r.bias(), r.sampleCount());
        return toResponse(rec);
    }

    /** 回测记录列表：按 endDate 过滤（from/to 可空），btId 降序。 */
    public List<BacktestResponse> list(Long storeId, LocalDate from, LocalDate to) {
        LambdaQueryWrapper<BacktestRecord> qw = new LambdaQueryWrapper<BacktestRecord>()
                .eq(BacktestRecord::getStoreId, storeId)
                .orderByDesc(BacktestRecord::getBtId);
        if (from != null) {
            qw.ge(BacktestRecord::getEndDate, from);
        }
        if (to != null) {
            qw.le(BacktestRecord::getEndDate, to);
        }
        return backtestRecordMapper.selectList(qw).stream().map(BacktestService::toResponse).toList();
    }

    /** 目标日 d 的预测：前面 4 周（d−28..d−1）周均值的 0.4/0.3/0.2/0.1 加权（由新到旧）。 */
    static double wmaBefore(Map<LocalDate, Double> series, LocalDate d) {
        double[] weeks = new double[4];
        for (int k = 0; k < 4; k++) {
            double sum = 0;
            for (int i = 0; i < 7; i++) {
                LocalDate day = d.minusDays(7L * k + i + 1);
                sum += series.getOrDefault(day, 0.0);
            }
            weeks[k] = sum / 7.0;
        }
        return 0.4 * weeks[0] + 0.3 * weeks[1] + 0.2 * weeks[2] + 0.1 * weeks[3];
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(3, RoundingMode.HALF_UP);
    }

    private static BacktestResponse toResponse(BacktestRecord r) {
        return new BacktestResponse(r.getBtId(), r.getStoreId(), r.getStartDate(), r.getEndDate(), r.getScope(),
                r.getMape(), r.getBias(), r.getSampleCount(), r.getModelVersion(), r.getCreatedAt());
    }
}
