package com.canting.common.api;

import com.canting.common.dto.ShortageFactDto;

import java.time.LocalDate;
import java.util.List;

/**
 * 预警只读门面（F5 提供，F6 调用；编码规范 §9.4，只增不改）。
 * 实现：com.canting.module.f5.api.AlertQueryApiImpl（F5 马晓俊毅）。
 */
public interface AlertQueryApi {

    /** 某门店某日的缺货事实（按门店×SKU 去重）：{storeId, skuId, isShortage, deficitQty}；无数据返回空列表。 */
    List<ShortageFactDto> shortageFacts(Long storeId, LocalDate date);
}
