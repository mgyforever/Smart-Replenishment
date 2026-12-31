package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * POS 导入异常行（md_import_exception）。
 */
@Data
@TableName("md_import_exception")
public class ImportException {

    @TableId(value = "exception_id", type = IdType.AUTO)
    private Long exceptionId;

    /** 导入批次号 */
    private String batchNo;

    /** 来源行号 */
    private Integer sourceRowNo;

    /** 异常编码 */
    private String errorCode;

    /** 异常说明 */
    private String errorMsg;

    /** 原始行内容 */
    private String rawPayload;

    /** 修正后的行内容（UC-15） */
    private String correctedPayload;

    /** 处理状态 */
    private String rowStatus;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
