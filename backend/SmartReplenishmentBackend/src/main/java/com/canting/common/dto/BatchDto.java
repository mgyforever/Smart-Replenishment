package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 库存批次（F4 门面 DTO）。
 */
public record BatchDto(
        Long batchId,
        String batchNo,
        Long skuId,
        LocalDate expiryDate,
        BigDecimal availableQty,
        LocalDateTime firstReceivedAt) {
}
