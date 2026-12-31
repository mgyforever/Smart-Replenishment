package com.canting.module.f2.dto;

import java.util.List;

/**
 * POST /algo/v1/replenishment/suggest 出参。
 */
public record AlgoSuggestResponse(
        List<AlgoSuggestItem> items) {
}
