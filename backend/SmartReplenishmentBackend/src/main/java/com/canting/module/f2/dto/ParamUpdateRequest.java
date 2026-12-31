package com.canting.module.f2.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 修改补货参数请求（PUT /params/{paramId}）：保存为新版本。
 */
public record ParamUpdateRequest(
        @NotNull(message = "服务水平不能为空")
        BigDecimal serviceLevel,
        @NotNull(message = "提前期不能为空")
        Integer leadTimeDays,
        @NotNull(message = "MOQ 不能为空")
        BigDecimal moq,
        @NotNull(message = "箱规不能为空")
        BigDecimal cartonQty,
        @NotNull(message = "预测窗口不能为空")
        Integer avgWindowDays,
        @NotNull(message = "生效日期不能为空")
        LocalDate effectiveDate) {
}
