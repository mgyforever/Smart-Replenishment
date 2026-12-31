package com.canting.common.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 损耗/成本口径（F4 门面 DTO，F6 指标用）：lossAmount 报损金额、rawCostAmount 原料成本、
 * inventoryCostValue 日末库存成本、cogs 当日销货成本。
 */
public record LossCostDto(
        Long storeId,
        LocalDate bizDate,
        BigDecimal lossAmount,
        BigDecimal rawCostAmount,
        BigDecimal inventoryCostValue,
        BigDecimal cogs) {
}
