package com.canting.module.f2.dto;

import java.util.List;

/**
 * POST /algo/v1/replenishment/backtest 出参。
 */
public record AlgoBacktestResponse(
        List<AlgoBacktestResult> items) {
}
