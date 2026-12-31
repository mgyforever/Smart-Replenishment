package com.canting.module.f2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 回测记录（列表项与新建返回共用）。
 */
public record BacktestResponse(
        Long btId,
        Long storeId,
        LocalDate startDate,
        LocalDate endDate,
        String scope,
        BigDecimal mape,
        BigDecimal bias,
        Integer sampleCount,
        String modelVersion,
        LocalDateTime createdAt) {
}
