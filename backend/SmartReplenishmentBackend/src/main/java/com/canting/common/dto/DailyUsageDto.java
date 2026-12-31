package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 每日用量（F4 门面 DTO）。
 */
public record DailyUsageDto(
        Long storeId,
        Long skuId,
        LocalDate bizDate,
        BigDecimal usageQty) {
}
