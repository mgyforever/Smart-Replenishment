package com.canting.common.dto;

import java.math.BigDecimal;

/**
 * 缺货事实（F5 门面 DTO，F6 缺货率用）：按门店×SKU 去重。
 */
public record ShortageFactDto(
        Long storeId,
        Long skuId,
        Boolean isShortage,
        BigDecimal deficitQty) {
}
