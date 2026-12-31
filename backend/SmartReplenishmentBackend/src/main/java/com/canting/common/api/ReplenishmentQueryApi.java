package com.canting.common.api;

import com.canting.common.dto.AdoptionFactDto;
import com.canting.common.dto.ParamDto;
import com.canting.common.dto.SuggestionDto;

import java.time.LocalDate;
import java.util.List;

/**
 * 补货建议只读门面（F2 提供，F3、F6 调用；编码规范 §9.4，只增不改）。
 * 实现：com.canting.module.f2.api.ReplenishmentQueryApiImpl。
 * 口径：只返回 PUBLISHED 版本；无建议返回 null（不抛 404）；列表无数据返回空列表。
 */
public interface ReplenishmentQueryApi {

    /**
     * 某门店某日的已发布补货建议（含明细）。
     *
     * @return 无 PUBLISHED 版本返回 null
     */
    SuggestionDto suggestion(Long storeId, LocalDate sugDate);

    /**
     * 某门店某 SKU 当前生效的补货参数（effectiveDate &lt;= 今天 的最新一条）；无则返回 null。
     */
    ParamDto params(Long storeId, Long skuId);

    /**
     * 采纳/误差事实（F6 算建议采纳率与预测误差 MAPE 用）：区间内每天的已发布建议明细 + 当日实际销量。
     * actualQty 为 null 表示当日还没有有效销售快照（调用方按无数据处理）。
     */
    List<AdoptionFactDto> adoptionFacts(Long storeId, LocalDate from, LocalDate to);
}
