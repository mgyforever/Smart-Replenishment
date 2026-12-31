package com.canting.module.f1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** 门店新增/修改请求（F1）。 */
public record StoreSaveRequest(
        @NotBlank @Size(max = 32) String storeCode,
        @NotBlank @Size(max = 100) String storeName,
        @NotBlank String storeType,
        @NotBlank @Size(max = 50) String city,
        @NotBlank @Size(max = 16) String regionId,
        LocalDate openDate,
        String status) {
}
