package com.canting.module.f2.dto;

import java.util.List;

/**
 * POST /algo/v1/replenishment/backtest 入参。
 */
public record AlgoBacktestRequest(
        List<AlgoBacktestItem> items) {
}
