package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 区间订货汇总（F3 门面 DTO）。
 */
public record OrderSummaryDto(
        Long storeId,
        LocalDate from,
        LocalDate to,
        Integer orderCount,
        BigDecimal totalAmount) {
}
