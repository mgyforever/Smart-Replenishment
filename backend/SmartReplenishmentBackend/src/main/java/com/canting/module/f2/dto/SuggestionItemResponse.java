package com.canting.module.f2.dto;

import java.math.BigDecimal;

/**
 * 补货建议明细（含解释用快照字段）。
 */
public record SuggestionItemResponse(
        Long itemId,
        Long skuId,
        String skuName,
        String baseUnit,
        String categoryCode,
        BigDecimal forecastQty,
        BigDecimal safetyStock,
        BigDecimal targetStock,
        BigDecimal availableQty,
        BigDecimal inTransitQty,
        BigDecimal netDemand,
        BigDecimal suggestQty,
        BigDecimal suggestMin,
        BigDecimal suggestMax,
        String confidence,
        String constraintNote,
        Boolean algoDegraded,
        String forecastMethod,
        BigDecimal sigma,
        BigDecimal serviceLevel,
        Integer leadTimeDays,
        BigDecimal moq,
        BigDecimal cartonQty,
        Integer sampleWeeks) {
}
