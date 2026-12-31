package com.canting.module.f1.dto;

/**
 * 供应商列表项（GET /api/v1/master/suppliers 出参）。
 */
public record SupplierResponse(
        Long supplierId,
        String supplierCode,
        String supplierName,
        String contactName,
        String contactPhone,
        Integer leadTimeDays,
        String status) {
}
