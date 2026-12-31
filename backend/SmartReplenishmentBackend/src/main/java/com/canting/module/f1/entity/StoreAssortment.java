package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门店在售 SKU 清单（md_store_assortment）。
 */
@Data
@TableName("md_store_assortment")
public class StoreAssortment {

    @TableId(value = "assortment_id", type = IdType.AUTO)
    private Long assortmentId;

    /** 门店 ID */
    private Long storeId;

    /** SKU ID */
    private Long skuId;

    /** 是否在售 */
    private Boolean isOnSale;

    /** 生效起日 */
    private LocalDate effectiveFrom;

    /** 生效止日（NULL=长期） */
    private LocalDate effectiveTo;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
