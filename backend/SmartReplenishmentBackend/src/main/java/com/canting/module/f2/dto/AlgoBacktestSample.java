package com.canting.module.f2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 回测样本（FastAPI BacktestSample）。
 */
public record AlgoBacktestSample(
        LocalDate date,
        BigDecimal actual,
        BigDecimal pred) {
}
