package com.canting.common.dto;

import java.math.BigDecimal;

/**
 * SKU 单位换算行：1 fromUnit = factor toUnit；isBase=true 的行为基本单位行（每个 SKU 仅一条）。
 */
public record UnitConversionDto(
        String fromUnit,
        String toUnit,
        BigDecimal factor,
        Boolean isBase) {
}
