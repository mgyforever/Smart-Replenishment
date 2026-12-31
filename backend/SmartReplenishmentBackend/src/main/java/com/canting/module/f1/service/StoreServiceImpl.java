package com.canting.module.f1.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.dto.StoreDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.module.f1.dto.AssortmentItemRequest;
import com.canting.module.f1.dto.AssortmentSaveRequest;
import com.canting.module.f1.dto.StoreSaveRequest;
import com.canting.module.f1.entity.Sku;
import com.canting.module.f1.entity.Store;
import com.canting.module.f1.entity.StoreAssortment;
import com.canting.module.f1.mapper.SkuMapper;
import com.canting.module.f1.mapper.StoreAssortmentMapper;
import com.canting.module.f1.mapper.StoreMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 门店及在售清单维护实现。 */
@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private static final Set<String> STATUS = Set.of("ENABLED", "DISABLED");

    private final StoreMapper storeMapper;
    private final SkuMapper skuMapper;
    private final StoreAssortmentMapper storeAssortmentMapper;

    @Override
    @Transactional
    public StoreDto create(StoreSaveRequest request) {
        DataScope.requireMasterWrite();
        checkUniqueCode(request.storeCode(), null);
        Store store = new Store();
        apply(store, request);
        store.setStatus(normalizeStatus(request.status()));
        storeMapper.insert(store);
        return toDto(store);
    }

    @Override
    @Transactional
    public StoreDto update(Long storeId, StoreSaveRequest request) {
        DataScope.requireMasterWrite();
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在");
        }
        checkUniqueCode(request.storeCode(), storeId);
        apply(store, request);
        if (request.status() != null && !request.status().isBlank()) {
            store.setStatus(normalizeStatus(request.status()));
        }
        storeMapper.updateById(store);
        return toDto(store);
    }

    @Override
    @Transactional
    public void saveAssortment(AssortmentSaveRequest request) {
        DataScope.requireMasterWrite();
        Store store = storeMapper.selectById(request.storeId());
        if (store == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在");
        }
        Set<Long> seen = new HashSet<>();
        for (AssortmentItemRequest item : request.items()) {
            if (!seen.add(item.skuId())) {
                throw new BizException(ErrorCode.BIZ_RULE, "同一门店在售清单不能重复 SKU：" + item.skuId());
            }
            Sku sku = skuMapper.selectById(item.skuId());
            if (sku == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "SKU 不存在：" + item.skuId());
            }
            if (item.effectiveFrom().isAfter(item.effectiveTo() == null ? item.effectiveFrom() : item.effectiveTo())) {
                throw new BizException(ErrorCode.BIZ_RULE, "生效起日不能晚于生效止日：" + item.skuId());
            }
        }
        storeAssortmentMapper.delete(new LambdaQueryWrapper<StoreAssortment>()
                .eq(StoreAssortment::getStoreId, request.storeId()));
        for (AssortmentItemRequest item : request.items()) {
            StoreAssortment row = new StoreAssortment();
            row.setStoreId(request.storeId());
            row.setSkuId(item.skuId());
            row.setIsOnSale(item.isOnSale());
            row.setEffectiveFrom(item.effectiveFrom());
            row.setEffectiveTo(item.effectiveTo());
            storeAssortmentMapper.insert(row);
        }
    }

    private void apply(Store store, StoreSaveRequest request) {
        store.setStoreCode(request.storeCode().trim());
        store.setStoreName(request.storeName().trim());
        store.setStoreType(request.storeType());
        store.setCity(request.city());
        store.setRegionId(request.regionId());
        store.setOpenDate(request.openDate());
    }

    private void checkUniqueCode(String code, Long excludeId) {
        LambdaQueryWrapper<Store> qw = new LambdaQueryWrapper<Store>().eq(Store::getStoreCode, code);
        if (excludeId != null) {
            qw.ne(Store::getStoreId, excludeId);
        }
        if (storeMapper.selectCount(qw) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "门店编码已存在：" + code);
        }
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "ENABLED";
        }
        if (!STATUS.contains(status)) {
            throw new BizException(ErrorCode.BIZ_RULE, "门店状态只能是 ENABLED/DISABLED");
        }
        return status;
    }

    private static StoreDto toDto(Store s) {
        return new StoreDto(s.getStoreId(), s.getStoreCode(), s.getStoreName(), s.getStoreType(), s.getCity(),
                s.getRegionId(), s.getOpenDate(), s.getStatus());
    }
}
