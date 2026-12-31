package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 促销/团餐/节假日日历（md_promo_calendar）。
 */
@Data
@TableName("md_promo_calendar")
public class PromoCalendar {

    @TableId(value = "calendar_id", type = IdType.AUTO)
    private Long calendarId;

    /** 门店 ID */
    private Long storeId;

    /** 事件日期 */
    private LocalDate eventDate;

    /** 事件类型 */
    private String eventType;

    /** 事件名称 */
    private String eventName;

    /** 销量提升系数 */
    private BigDecimal upliftFactor;

    /** 备注 */
    private String note;

    /** 创建人 ID */
    private Long createdBy;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
