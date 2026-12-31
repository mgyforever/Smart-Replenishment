package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 补货参数（F2 门面 DTO）：某门店某 SKU 当前生效的版本。
 */
public record ParamDto(
        Long paramId,
        Long storeId,
        Long skuId,
        Integer leadTimeDays,
        BigDecimal serviceLevel,
        BigDecimal moq,
        BigDecimal cartonQty,
        Integer avgWindowDays,
        LocalDate effectiveDate,
        Boolean isActive) {
}
