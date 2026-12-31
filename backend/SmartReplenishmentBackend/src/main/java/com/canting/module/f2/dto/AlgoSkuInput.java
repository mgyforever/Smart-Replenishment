package com.canting.module.f2.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 算法入参：单 SKU（FastAPI SkuInput）。
 */
public record AlgoSkuInput(
        Long skuId,
        List<AlgoHistoryPoint> history,
        List<AlgoEvent> events,
        AlgoParam param,
        BigDecimal availableQty,
        BigDecimal inTransitQty,
        AlgoBatchInfo batchInfo,
        BigDecimal categoryDailyAvg) {
}
