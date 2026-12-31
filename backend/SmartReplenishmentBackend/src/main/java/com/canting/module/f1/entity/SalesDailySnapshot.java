package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * POS 日销售快照（md_sales_daily_snapshot）。
 */
@Data
@TableName("md_sales_daily_snapshot")
public class SalesDailySnapshot {

    @TableId(value = "snapshot_id", type = IdType.AUTO)
    private Long snapshotId;

    /** 门店 ID */
    private Long storeId;

    /** SKU ID */
    private Long skuId;

    /** 营业日期 */
    private LocalDate saleDate;

    /** 销售数量（基本单位） */
    private BigDecimal qtySold;

    /** 销售金额（元） */
    private BigDecimal salesAmount;

    /** 导入批次号 */
    private String batchNo;

    /** 行状态 */
    private String rowStatus;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
