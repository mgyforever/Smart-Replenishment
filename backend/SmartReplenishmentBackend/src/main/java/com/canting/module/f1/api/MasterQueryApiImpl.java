package com.canting.module.f1.api;

import com.canting.common.api.MasterQueryApi;
import com.canting.common.dto.BomDto;
import com.canting.common.dto.CalendarEventDto;
import com.canting.common.dto.SalesDailyDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.StoreDto;
import com.canting.common.dto.UserDto;
import com.canting.module.f1.service.MasterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * MasterQueryApi 实现（F1 门面）：只读本模块表，不走 HTTP、不校验用户数据范围（由调用方负责）。
 */
@Service
@RequiredArgsConstructor
public class MasterQueryApiImpl implements MasterQueryApi {

    private final MasterService masterService;

    @Override
    public StoreDto store(Long storeId) {
        return masterService.store(storeId);
    }

    @Override
    public List<StoreDto> stores() {
        return masterService.stores();
    }

    @Override
    public SkuDto sku(Long skuId) {
        return masterService.sku(skuId);
    }

    @Override
    public List<SkuDto> skus(Long storeId, String status) {
        return masterService.skus(storeId, status);
    }

    @Override
    public BomDto bom(Long dishId) {
        return masterService.bom(dishId);
    }

    @Override
    public List<SalesDailyDto> salesDaily(Long storeId, Long skuId, LocalDate from, LocalDate to) {
        return masterService.salesDaily(storeId, skuId, from, to);
    }

    @Override
    public List<CalendarEventDto> calendar(Long storeId, LocalDate from, LocalDate to) {
        return masterService.calendar(storeId, from, to);
    }

    @Override
    public List<Long> assortment(Long storeId, LocalDate date) {
        return masterService.assortment(storeId, date);
    }

    @Override
    public UserDto user(Long userId) {
        return masterService.user(userId);
    }

    @Override
    public List<UserDto> users(String role, String status) {
        return masterService.users(role, status);
    }
}
