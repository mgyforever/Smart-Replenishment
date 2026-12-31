package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户可访问门店（md_user_store）。
 */
@Data
@TableName("md_user_store")
public class UserStore {

    @TableId(value = "user_store_id", type = IdType.AUTO)
    private Long userStoreId;

    /** 用户 ID */
    private Long userId;

    /** 门店 ID */
    private Long storeId;

    /** 是否默认门店 */
    private Boolean isDefault;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
