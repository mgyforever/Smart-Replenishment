package com.canting.module.f1.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** 门店在售清单整体替换请求。 */
public record AssortmentSaveRequest(
        @NotNull Long storeId,
        @NotNull List<@Valid AssortmentItemRequest> items) {
}
