package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * SKU 单位换算（md_unit_conversion）：1 fromUnit = factor toUnit。
 */
@Data
@TableName("md_unit_conversion")
public class UnitConversion {

    @TableId(value = "conversion_id", type = IdType.AUTO)
    private Long conversionId;

    /** SKU ID */
    private Long skuId;

    /** 源单位 */
    private String fromUnit;

    /** 目标单位 */
    private String toUnit;

    /** 换算系数 */
    private BigDecimal factor;

    /** 是否基本单位行 */
    private Boolean isBase;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
