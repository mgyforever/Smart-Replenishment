package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 门店×SKU×营业日的有效销售快照（缺日不补 0，调用方自行补 0）。
 */
public record SalesDailyDto(
        Long storeId,
        Long skuId,
        LocalDate saleDate,
        BigDecimal qtySold,
        BigDecimal salesAmount) {
}
