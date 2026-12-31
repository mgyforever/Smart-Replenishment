package com.canting.module.f2.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 补货建议明细（rp_suggestion_item）。
 */
@Data
@TableName("rp_suggestion_item")
public class SuggestionItem {

    @TableId(value = "item_id", type = IdType.AUTO)
    private Long itemId;

    /** 建议头 ID */
    private Long sugId;

    /** 需求预测 ID */
    private Long forecastId;

    /** SKU ID */
    private Long skuId;

    /** 预测量 y */
    private BigDecimal forecastQty;

    /** 安全库存 SS */
    private BigDecimal safetyStock;

    /** 目标库存 S */
    private BigDecimal targetStock;

    /** 可用库存 */
    private BigDecimal availableQty;

    /** 在途量 */
    private BigDecimal inTransitQty;

    /** 净需求 QD */
    private BigDecimal netDemand;

    /** 建议量 Q */
    private BigDecimal suggestQty;

    /** 建议区间下界 */
    private BigDecimal suggestMin;

    /** 建议区间上界 */
    private BigDecimal suggestMax;

    /** 置信度 高/中/低 */
    private String confidence;

    /** 约束说明 */
    private String constraintNote;

    /** 算法降级标记 */
    private Boolean algoDegraded;

    /** 预测方法快照 */
    private String forecastMethod;

    /** σ 快照 */
    private BigDecimal sigma;

    /** 服务水平快照 */
    private BigDecimal serviceLevel;

    /** 提前期快照 */
    private Integer leadTimeDays;

    /** MOQ 快照 */
    private BigDecimal moq;

    /** 箱规快照 */
    private BigDecimal cartonQty;

    /** 有效周数快照 */
    private Integer sampleWeeks;
}
