package com.canting.module.f1.dto;

/** POS 导入/重导结果（三计数，不增加 pending 字段）。 */
public record ImportResult(
        String batchNo,
        int received,
        int success,
        int exception,
        boolean idempotent) {
}
