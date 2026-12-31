package com.canting.common.dto;

import java.math.BigDecimal;

/**
 * 收货结果回写命令的单行：本次验收合格实收数量。
 */
public record ReceiptResultLineCmd(
        Long orderLineId,
        Long skuId,
        BigDecimal receivedQty) {
}
