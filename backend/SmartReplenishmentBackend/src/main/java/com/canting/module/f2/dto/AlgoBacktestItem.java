package com.canting.module.f2.dto;

import java.util.List;

/**
 * 回测入参项（FastAPI BacktestItem）。
 */
public record AlgoBacktestItem(
        Long skuId,
        List<AlgoBacktestSample> samples) {
}
