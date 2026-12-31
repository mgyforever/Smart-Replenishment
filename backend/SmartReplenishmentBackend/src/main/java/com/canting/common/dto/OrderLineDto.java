package com.canting.common.dto;

import java.math.BigDecimal;

/**
 * 订货单明细行（F3 门面 DTO）：四个数量 suggestedQty / orderQty / approvedQty / receivedQty + 标准成本 unitCost。
 */
public record OrderLineDto(
        Long orderLineId,
        Long orderId,
        String orderNo,
        Long skuId,
        BigDecimal suggestedQty,
        BigDecimal orderQty,
        BigDecimal approvedQty,
        BigDecimal receivedQty,
        BigDecimal unitCost) {
}
