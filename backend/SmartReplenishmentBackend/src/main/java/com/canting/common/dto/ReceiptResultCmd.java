package com.canting.common.dto;

import java.util.List;

/**
 * 收货结果回写命令（F4 → F3）：receiptNo 作为幂等键。
 */
public record ReceiptResultCmd(
        String receiptNo,
        Long orderId,
        Long storeId,
        List<ReceiptResultLineCmd> lines) {
}
