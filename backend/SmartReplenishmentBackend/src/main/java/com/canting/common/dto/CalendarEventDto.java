package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 促销/团餐/节假日日历事件（F1 门面 DTO）：upliftFactor 例如 1.3500 表示销量预计上浮 35%。
 */
public record CalendarEventDto(
        Long calendarId,
        Long storeId,
        LocalDate eventDate,
        String eventType,
        String eventName,
        BigDecimal upliftFactor,
        String note) {
}
