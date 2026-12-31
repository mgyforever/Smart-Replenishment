package com.canting.module.f1.dto;

import com.fasterxml.jackson.databind.JsonNode;

/** 保存异常行修正数据；correctedPayload 可为对象或 JSON 字符串。 */
public record FixExceptionRequest(JsonNode correctedPayload) {
}
