package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 商品/SKU 主数据（md_sku）：stdCost 为元/基本单位。
 */
@Data
@TableName("md_sku")
public class Sku {

    @TableId(value = "sku_id", type = IdType.AUTO)
    private Long skuId;

    /** SKU 编码 */
    private String skuCode;

    /** SKU 名称 */
    private String skuName;

    /** 品类编码 */
    private String categoryCode;

    /** 基本单位 */
    private String baseUnit;

    /** 保质期（天） */
    private Integer shelfLifeDays;

    /** 主供应商 ID */
    private Long supplierId;

    /** 标准成本（元/基本单位） */
    private BigDecimal stdCost;

    /** 状态 */
    private String status;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
