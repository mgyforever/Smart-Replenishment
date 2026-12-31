package com.canting.module.f2.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 补货建议头（rp_suggestion）：同一时刻仅一条 PUBLISHED。
 */
@Data
@TableName("rp_suggestion")
public class ReplenishmentSuggestion {

    @TableId(value = "sug_id", type = IdType.AUTO)
    private Long sugId;

    /** 门店 ID */
    private Long storeId;

    /** 建议日期 */
    private LocalDate sugDate;

    /** SCHEDULED / MANUAL */
    private String generateMode;

    /** 版本号 */
    private Integer versionNo;

    /** DRAFT / PUBLISHED / SUPERSEDED */
    private String status;

    /** 操作人（定时为 NULL） */
    private Long createdBy;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 发布时间 */
    private LocalDateTime publishedAt;
}
