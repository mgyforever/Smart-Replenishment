package com.canting.module.f2.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 补货参数（rp_param，按 门店×SKU×生效日期 版本化）。
 */
@Data
@TableName("rp_param")
public class ReplenishmentParam {

    @TableId(value = "param_id", type = IdType.AUTO)
    private Long paramId;

    /** 门店 ID */
    private Long storeId;

    /** SKU ID */
    private Long skuId;

    /** 提前期（天） */
    private Integer leadTimeDays;

    /** 服务水平 */
    private BigDecimal serviceLevel;

    /** 最小订货量 */
    private BigDecimal moq;

    /** 箱规 */
    private BigDecimal cartonQty;

    /** 预测窗口（天） */
    private Integer avgWindowDays;

    /** 生效日期 */
    private LocalDate effectiveDate;

    /** 是否启用 */
    private Boolean isActive;

    /** 修改人 */
    private Long updatedBy;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
