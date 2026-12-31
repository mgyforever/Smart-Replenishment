package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 菜品主数据（md_dish）。
 */
@Data
@TableName("md_dish")
public class Dish {

    @TableId(value = "dish_id", type = IdType.AUTO)
    private Long dishId;

    /** 菜品编码 */
    private String dishCode;

    /** 菜品名称 */
    private String dishName;

    /** 菜品分类 */
    private String dishCategory;

    /** 售价（元） */
    private BigDecimal salePrice;

    /** 状态 */
    private String status;

    /** 生效日期 */
    private LocalDate effectiveDate;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
