package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 采纳/误差事实（F2 门面 DTO，F6 用）：某门店某日某 SKU 的已发布建议量、预测量与当日实际销量。
 * actualQty 为 null 表示该日尚无有效销售快照。
 */
public record AdoptionFactDto(
        Long storeId,
        LocalDate sugDate,
        Long skuId,
        BigDecimal suggestQty,
        BigDecimal forecastQty,
        BigDecimal actualQty) {
}
