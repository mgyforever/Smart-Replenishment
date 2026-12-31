package com.canting.module.f1.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** SKU 新增/修改请求（F1）。 */
public record SkuSaveRequest(
        @NotBlank @Size(max = 32) String skuCode,
        @NotBlank @Size(max = 100) String skuName,
        @NotBlank @Size(max = 32) String categoryCode,
        @NotBlank @Size(max = 16) String baseUnit,
        @NotNull @Min(1) Integer shelfLifeDays,
        @NotNull Long supplierId,
        @NotNull @DecimalMin("0") BigDecimal stdCost,
        String status) {
}
