package com.canting.common.api;

import com.canting.common.dto.BatchDto;
import com.canting.common.dto.DailyUsageDto;
import com.canting.common.dto.LossCostDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 库存只读门面（F4 提供，F2、F5、F6 调用；编码规范 §9.4，只增不改）。
 * 实现：com.canting.module.f4.api.InventoryQueryApiImpl（F4 罗肖辉）。
 */
public interface InventoryQueryApi {

    /** 某门店某 SKU 的可用库存（已扣预留/冻结；可覆盖 F2 的 availableQty）。无数据返回 0。 */
    BigDecimal availability(Long storeId, Long skuId);

    /** 每日用量（领用出库，按业务日汇总）；无数据返回空列表。 */
    List<DailyUsageDto> usage(Long storeId, Long skuId, LocalDate from, LocalDate to);

    /**
     * 批次列表（按 expiryDate 升序、firstReceivedAt 升序、batchId 升序）。
     *
     * @param availableOnly true 时只返回可用量 &gt; 0 且未过期的批次（F2 取最早到期批次用）
     */
    List<BatchDto> batches(Long storeId, Long skuId, boolean availableOnly);

    /** 某日损耗成本口径（损失金额 / 原料成本 / 库存成本 / 当日销货成本）；无数据各字段返回 0。 */
    LossCostDto lossCost(Long storeId, LocalDate date);
}
