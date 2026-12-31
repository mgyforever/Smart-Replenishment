package com.canting.module.f1.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** SKU 单位换算维护行。 */
public record UnitConversionRequest(
        @NotBlank String fromUnit,
        @NotBlank String toUnit,
        @NotNull @DecimalMin(value = "0.000001", inclusive = true) BigDecimal factor,
        @NotNull Boolean isBase) {
}
