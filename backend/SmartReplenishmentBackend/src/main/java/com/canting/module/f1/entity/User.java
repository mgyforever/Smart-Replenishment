package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户账号（md_user）：passwordHash 为 BCrypt 哈希。
 */
@Data
@TableName("md_user")
public class User {

    @TableId(value = "user_id", type = IdType.AUTO)
    private Long userId;

    /** 登录名 */
    private String username;

    /** 密码哈希 */
    private String passwordHash;

    /** 姓名 */
    private String displayName;

    /** 角色代码 */
    private String role;

    /** 状态 */
    private String status;

    /** 最近登录时间 */
    private LocalDateTime lastLoginAt;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
