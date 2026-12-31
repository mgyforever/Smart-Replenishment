package com.canting.module.f2.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 手动重算请求（UC-23）。
 */
public record RecalculateRequest(
        @NotNull(message = "storeId 不能为空")
        Long storeId,
        @NotNull(message = "sugDate 不能为空")
        LocalDate sugDate) {
}
