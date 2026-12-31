package com.canting.common.dto;

import java.math.BigDecimal;

/**
 * 菜品 BOM 的一行配方：每份菜品消耗 qtyPerDish 个基本单位，损耗率 lossRate ∈ [0,1]。
 */
public record BomLineDto(
        Long bomId,
        Long skuId,
        String skuName,
        BigDecimal qtyPerDish,
        String unit,
        BigDecimal lossRate,
        Boolean isOptional) {
}
