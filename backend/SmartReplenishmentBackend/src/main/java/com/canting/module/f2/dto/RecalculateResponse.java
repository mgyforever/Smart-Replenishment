package com.canting.module.f2.dto;

import java.time.LocalDate;

/**
 * 手动重算 / 生成结果。
 */
public record RecalculateResponse(
        Long sugId,
        Long storeId,
        LocalDate sugDate,
        String generateMode,
        Integer versionNo,
        String status,
        Long supersededSugId,
        Integer itemCount) {
}
