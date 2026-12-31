package com.canting.common.dto;

import java.math.BigDecimal;

/**
 * 补货建议明细（F2 门面 DTO）。
 */
public record SuggestionItemDto(
        Long itemId,
        Long skuId,
        String skuName,
        BigDecimal suggestQty,
        BigDecimal suggestMin,
        BigDecimal suggestMax,
        BigDecimal forecastQty,
        BigDecimal safetyStock,
        BigDecimal availableQty,
        BigDecimal inTransitQty,
        BigDecimal netDemand,
        String confidence,
        String constraintNote,
        Boolean algoDegraded) {
}
