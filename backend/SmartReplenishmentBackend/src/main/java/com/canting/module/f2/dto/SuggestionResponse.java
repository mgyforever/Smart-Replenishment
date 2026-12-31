package com.canting.module.f2.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * GET /api/v1/replenishment/suggestions 的 data。
 */
public record SuggestionResponse(
        Long storeId,
        LocalDate sugDate,
        List<SuggestionCardResponse> suggestions) {
}
