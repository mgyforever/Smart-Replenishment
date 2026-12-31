package com.canting.common.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * SKU（F1 门面 DTO）：stdCost 为元/基本单位，成本口径全组一律取它（编码规范 §3.2）。
 */
public record SkuDto(
        Long skuId,
        String skuCode,
        String skuName,
        String categoryCode,
        String baseUnit,
        Integer shelfLifeDays,
        Long supplierId,
        String supplierName,
        String status,
        BigDecimal stdCost,
        List<UnitConversionDto> unitConversions) {
}
