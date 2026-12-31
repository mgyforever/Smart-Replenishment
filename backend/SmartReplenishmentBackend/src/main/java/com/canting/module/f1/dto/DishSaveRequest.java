package com.canting.module.f1.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 菜品新增/修改请求。 */
public record DishSaveRequest(
        @NotBlank @Size(max = 32) String dishCode,
        @NotBlank @Size(max = 100) String dishName,
        @NotBlank @Size(max = 32) String dishCategory,
        @NotNull @DecimalMin("0") BigDecimal salePrice,
        String status,
        @NotNull LocalDate effectiveDate) {
}
