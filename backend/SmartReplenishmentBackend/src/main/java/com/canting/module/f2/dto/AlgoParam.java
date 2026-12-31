package com.canting.module.f2.dto;

import java.math.BigDecimal;

/**
 * 算法入参：参数（FastAPI ParamIn）。
 */
public record AlgoParam(
        Integer leadTimeDays,
        BigDecimal serviceLevel,
        BigDecimal moq,
        BigDecimal cartonQty,
        Integer avgWindowDays) {
}
