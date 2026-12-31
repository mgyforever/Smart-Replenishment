package com.canting.module.f1.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** 门店在售清单的一行。 */
public record AssortmentItemRequest(
        @NotNull Long skuId,
        @NotNull Boolean isOnSale,
        @NotNull LocalDate effectiveFrom,
        LocalDate effectiveTo) {
}
