package com.canting.module.f2.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 需求预测（rp_forecast）。
 */
@Data
@TableName("rp_forecast")
public class DemandForecast {

    @TableId(value = "forecast_id", type = IdType.AUTO)
    private Long forecastId;

    /** 门店 ID */
    private Long storeId;

    /** SKU ID */
    private Long skuId;

    /** 预测目标日 */
    private LocalDate forecastDate;

    /** 预测量 */
    private BigDecimal predQty;

    /** 预测下限 */
    private BigDecimal lowerQty;

    /** 预测上限 */
    private BigDecimal upperQty;

    /** 模型版本 */
    private String modelVersion;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
