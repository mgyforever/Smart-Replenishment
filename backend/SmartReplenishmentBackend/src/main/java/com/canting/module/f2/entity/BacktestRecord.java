package com.canting.module.f2.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 回测记录（rp_backtest）：mape/bias 为比例。
 */
@Data
@TableName("rp_backtest")
public class BacktestRecord {

    @TableId(value = "bt_id", type = IdType.AUTO)
    private Long btId;

    /** 门店 ID */
    private Long storeId;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 分层 ALL/A/B/C */
    private String scope;

    /** MAPE（比例） */
    private BigDecimal mape;

    /** Bias（比例） */
    private BigDecimal bias;

    /** 样本数 */
    private Integer sampleCount;

    /** 模型版本 */
    private String modelVersion;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
