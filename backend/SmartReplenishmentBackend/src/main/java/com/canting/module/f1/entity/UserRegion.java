package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户负责区域（md_user_region）。
 */
@Data
@TableName("md_user_region")
public class UserRegion {

    @TableId(value = "user_region_id", type = IdType.AUTO)
    private Long userRegionId;

    /** 用户 ID */
    private Long userId;

    /** 区域编码 */
    private String regionId;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
