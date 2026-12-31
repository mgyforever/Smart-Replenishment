package com.canting.common.dto;

import java.util.List;

/**
 * 菜品及其 BOM（F1 门面 DTO）。
 */
public record BomDto(
        Long dishId,
        String dishCode,
        String dishName,
        List<BomLineDto> items) {
}
