package com.canting.module.f1.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 菜品查询响应（F1）。 */
public record DishDto(
        Long dishId,
        String dishCode,
        String dishName,
        String dishCategory,
        BigDecimal salePrice,
        String status,
        LocalDate effectiveDate) {
}
