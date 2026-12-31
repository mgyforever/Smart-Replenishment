package com.canting.module.f2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 算法入参：日历事件（FastAPI EventIn）。
 */
public record AlgoEvent(
        LocalDate date,
        String eventType,
        BigDecimal upliftFactor) {
}
