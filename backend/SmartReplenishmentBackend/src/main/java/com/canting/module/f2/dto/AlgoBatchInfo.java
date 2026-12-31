package com.canting.module.f2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 算法入参：最早到期批次信息（FastAPI BatchInfo）。
 */
public record AlgoBatchInfo(
        LocalDate earliestExpiryDate,
        BigDecimal earliestBatchQty) {
}
