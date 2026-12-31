package com.canting.module.f2.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * POST /algo/v1/replenishment/suggest 入参。
 */
public record AlgoSuggestRequest(
        Long storeId,
        LocalDate sugDate,
        List<AlgoSkuInput> skus) {
}
