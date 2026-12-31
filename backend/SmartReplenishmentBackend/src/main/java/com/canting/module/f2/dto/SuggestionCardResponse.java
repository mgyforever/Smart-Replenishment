package com.canting.module.f2.dto;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 一张已发布补货建议（头 + 明细）。
 */
public record SuggestionCardResponse(
        Long sugId,
        String generateMode,
        Integer versionNo,
        String status,
        LocalDateTime createdAt,
        OffsetDateTime publishedAt,
        Long createdBy,
        Integer itemCount,
        List<SuggestionItemResponse> items) {
}
