package com.canting.common.dto;

import java.time.LocalDate;

/**
 * 门店（F1 门面 DTO）。
 */
public record StoreDto(
        Long storeId,
        String storeCode,
        String storeName,
        String storeType,
        String city,
        String regionId,
        LocalDate openDate,
        String status) {
}
