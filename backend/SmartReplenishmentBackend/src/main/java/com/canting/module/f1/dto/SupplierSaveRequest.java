package com.canting.module.f1.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 供应商新增/修改请求。 */
public record SupplierSaveRequest(
        @NotBlank @Size(max = 32) String supplierCode,
        @NotBlank @Size(max = 100) String supplierName,
        @Size(max = 50) String contactName,
        @Size(max = 20) String contactPhone,
        @NotNull @Min(0) Integer leadTimeDays,
        String status) {
}
