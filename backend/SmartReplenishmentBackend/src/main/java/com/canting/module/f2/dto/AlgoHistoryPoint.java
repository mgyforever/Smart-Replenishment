package com.canting.module.f2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 算法入参：历史销量点（FastAPI HistoryPoint）。
 */
public record AlgoHistoryPoint(
        LocalDate date,
        BigDecimal qty) {
}
