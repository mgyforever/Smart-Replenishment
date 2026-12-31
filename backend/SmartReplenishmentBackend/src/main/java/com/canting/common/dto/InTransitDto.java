package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 在途量（F3 门面 DTO）：qty 为已提交/已批准未验收的量，expectedDate 为预计到货日（可空）。
 */
public record InTransitDto(
        Long storeId,
        Long skuId,
        BigDecimal qty,
        LocalDate expectedDate) {
}
