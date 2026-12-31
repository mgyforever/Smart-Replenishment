package com.canting.module.f1.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** BOM 行请求。 */
public record BomLineRequest(
        @NotNull Long skuId,
        @NotNull @DecimalMin(value = "0.000001", inclusive = true) BigDecimal qtyPerDish,
        @NotBlank String unit,
        @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal lossRate,
        @NotNull Boolean isOptional) {
}
