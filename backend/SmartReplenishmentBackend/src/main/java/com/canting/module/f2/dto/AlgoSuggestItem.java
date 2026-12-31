package com.canting.module.f2.dto;

import java.math.BigDecimal;

/**
 * 算法出参：单 SKU 计算结果（映射到 rp_suggestion_item）。
 */
public record AlgoSuggestItem(
        Long skuId,
        BigDecimal forecastQty,
        BigDecimal lowerQty,
        BigDecimal upperQty,
        String forecastMethod,
        BigDecimal safetyStock,
        BigDecimal targetStock,
        BigDecimal netDemand,
        BigDecimal suggestQty,
        BigDecimal suggestMin,
        BigDecimal suggestMax,
        String confidence,
        String constraintNote,
        BigDecimal sigma,
        Integer sampleWeeks) {
}
