package com.canting.common.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 补货建议（F2 门面 DTO）：只代表当前 PUBLISHED 版本，items 按 skuId 升序。
 */
public record SuggestionDto(
        Long sugId,
        Long storeId,
        LocalDate sugDate,
        String generateMode,
        Integer versionNo,
        String status,
        OffsetDateTime publishedAt,
        List<SuggestionItemDto> items) {
}
