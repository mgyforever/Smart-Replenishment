package com.canting.module.f2.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 发起回测请求（UC-25）。
 */
public record BacktestRequest(
        @NotNull(message = "storeId 不能为空")
        Long storeId,
        @NotNull(message = "startDate 不能为空")
        LocalDate startDate,
        @NotNull(message = "endDate 不能为空")
        LocalDate endDate) {
}
