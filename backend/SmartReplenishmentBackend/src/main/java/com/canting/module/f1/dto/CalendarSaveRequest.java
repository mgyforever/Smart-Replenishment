package com.canting.module.f1.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 促销/团餐/节假日日历新增/修改请求。 */
public record CalendarSaveRequest(
        @NotNull Long storeId,
        @NotNull LocalDate eventDate,
        @NotBlank String eventType,
        @NotBlank @Size(max = 100) String eventName,
        @NotNull @DecimalMin("0.0001") BigDecimal upliftFactor,
        @Size(max = 200) String note) {
}
