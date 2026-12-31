package com.canting.module.f1.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门店主数据（md_store）。
 */
@Data
@TableName("md_store")
public class Store {

    @TableId(value = "store_id", type = IdType.AUTO)
    private Long storeId;

    /** 门店编码 */
    private String storeCode;

    /** 门店名称 */
    private String storeName;

    /** 店型 */
    private String storeType;

    /** 城市 */
    private String city;

    /** 所属区域编码 */
    private String regionId;

    /** 开业日期 */
    private LocalDate openDate;

    /** 状态 */
    private String status;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
