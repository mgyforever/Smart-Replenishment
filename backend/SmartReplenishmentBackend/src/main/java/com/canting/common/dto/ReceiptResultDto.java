package com.canting.common.dto;

import java.time.OffsetDateTime;

/**
 * 收货结果回写结果（F3 → F4）：duplicate=true 表示撞到幂等，返回上次结果。
 */
public record ReceiptResultDto(
        String receiptNo,
        Long orderId,
        String orderStatus,
        Boolean duplicate,
        OffsetDateTime appliedAt) {
}
