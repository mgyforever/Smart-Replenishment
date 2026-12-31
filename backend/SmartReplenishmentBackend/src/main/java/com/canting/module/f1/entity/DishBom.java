package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 菜品配方/BOM 明细（md_dish_bom）。
 */
@Data
@TableName("md_dish_bom")
public class DishBom {

    @TableId(value = "bom_id", type = IdType.AUTO)
    private Long bomId;

    /** 菜品 ID */
    private Long dishId;

    /** 原料 SKU ID */
    private Long skuId;

    /** 每份用量（基本单位） */
    private BigDecimal qtyPerDish;

    /** 用量单位 */
    private String unit;

    /** 损耗率（0–1） */
    private BigDecimal lossRate;

    /** 是否可选项 */
    private Boolean isOptional;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
