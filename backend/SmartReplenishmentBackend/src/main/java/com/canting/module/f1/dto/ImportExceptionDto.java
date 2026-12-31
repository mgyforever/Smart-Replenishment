package com.canting.module.f1.dto;

/** POS 导入异常行响应。 */
public record ImportExceptionDto(
        Long exceptionId,
        String batchNo,
        Integer sourceRowNo,
        String errorCode,
        String errorMsg,
        String rawPayload,
        String correctedPayload,
        String rowStatus) {
}
