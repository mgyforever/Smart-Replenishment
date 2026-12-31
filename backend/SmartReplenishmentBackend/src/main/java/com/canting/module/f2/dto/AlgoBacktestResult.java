package com.canting.module.f2.dto;

import java.math.BigDecimal;

/**
 * 回测出参项（FastAPI BacktestResultItem）。
 */
public record AlgoBacktestResult(
        Long skuId,
        BigDecimal mape,
        BigDecimal bias,
        Integer sampleCount) {
}
