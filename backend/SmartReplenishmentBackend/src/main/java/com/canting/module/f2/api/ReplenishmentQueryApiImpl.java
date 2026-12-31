package com.canting.module.f2.api;

import com.canting.common.api.MasterQueryApi;
import com.canting.common.api.ReplenishmentQueryApi;
import com.canting.common.dto.AdoptionFactDto;
import com.canting.common.dto.ParamDto;
import com.canting.common.dto.SalesDailyDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.SuggestionDto;
import com.canting.common.dto.SuggestionItemDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.module.f2.entity.ReplenishmentSuggestion;
import com.canting.module.f2.entity.SuggestionItem;
import com.canting.module.f2.service.ParamService;
import com.canting.module.f2.service.SuggestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ReplenishmentQueryApi 实现（F2 门面）：只读本模块 rp_ 表 + F1 销量（补 actualQty），不校验用户数据范围。
 */
@Service
@RequiredArgsConstructor
public class ReplenishmentQueryApiImpl implements ReplenishmentQueryApi {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final SuggestService suggestService;
    private final ParamService paramService;
    private final MasterQueryApi masterQueryApi;

    @Override
    public SuggestionDto suggestion(Long storeId, LocalDate sugDate) {
        ReplenishmentSuggestion head = suggestService.findPublished(storeId, sugDate);
        if (head == null) {
            return null;
        }
        Map<Long, SkuDto> skuCache = new HashMap<>();
        List<SuggestionItemDto> items = new ArrayList<>();
        for (SuggestionItem it : suggestService.listItems(head.getSugId())) {
            SkuDto sku = skuCache.computeIfAbsent(it.getSkuId(), masterQueryApi::sku);
            items.add(new SuggestionItemDto(it.getItemId(), it.getSkuId(), sku == null ? null : sku.skuName(),
                    it.getSuggestQty(), it.getSuggestMin(), it.getSuggestMax(), it.getForecastQty(),
                    it.getSafetyStock(), it.getAvailableQty(), it.getInTransitQty(), it.getNetDemand(),
                    it.getConfidence(), it.getConstraintNote(), it.getAlgoDegraded()));
        }
        OffsetDateTime publishedAt = head.getPublishedAt() == null ? null : head.getPublishedAt().atZone(ZONE).toOffsetDateTime();
        return new SuggestionDto(head.getSugId(), head.getStoreId(), head.getSugDate(), head.getGenerateMode(),
                head.getVersionNo(), head.getStatus(), publishedAt, items);
    }

    @Override
    public ParamDto params(Long storeId, Long skuId) {
        return paramService.effectiveParam(storeId, skuId, LocalDate.now(ZONE));
    }

    @Override
    public List<AdoptionFactDto> adoptionFacts(Long storeId, LocalDate from, LocalDate to) {
        if (storeId == null || from == null || to == null || from.isAfter(to)) {
            return List.of();
        }
        if (ChronoUnit.DAYS.between(from, to) > 366) {
            throw new BizException(ErrorCode.BIZ_RULE, "adoptionFacts 日期区间不能超过 366 天");
        }
        List<AdoptionFactDto> out = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            ReplenishmentSuggestion head = suggestService.findPublished(storeId, d);
            if (head == null) {
                continue;
            }
            Map<Long, BigDecimal> actual = new HashMap<>();
            for (SalesDailyDto s : masterQueryApi.salesDaily(storeId, null, d, d)) {
                if (s.qtySold() != null) {
                    actual.merge(s.skuId(), s.qtySold(), BigDecimal::add);
                }
            }
            for (SuggestionItem it : suggestService.listItems(head.getSugId())) {
                out.add(new AdoptionFactDto(storeId, d, it.getSkuId(), it.getSuggestQty(), it.getForecastQty(),
                        actual.get(it.getSkuId())));
            }
        }
        return out;
    }
}
