package com.canting.module.f2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 补货参数版本（列表与修改返回共用）。
 */
public record ParamResponse(
        Long paramId,
        Long storeId,
        Long skuId,
        String skuName,
        String baseUnit,
        Long versionOf,
        Integer leadTimeDays,
        BigDecimal serviceLevel,
        BigDecimal moq,
        BigDecimal cartonQty,
        Integer avgWindowDays,
        LocalDate effectiveDate,
        Boolean isActive,
        Long updatedBy) {
}
