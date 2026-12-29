package com.chainfresh.replenish.store;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chainfresh.replenish.common.BusinessException;
import com.chainfresh.replenish.security.AuthUser;
import com.chainfresh.replenish.security.CurrentUser;
import com.chainfresh.replenish.security.Role;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StoreService {

    private final StoreMapper storeMapper;

    public StoreService(StoreMapper storeMapper) {
        this.storeMapper = storeMapper;
    }

    public List<Store> list(AuthUser user) {
        var query = Wrappers.<Store>lambdaQuery().orderByAsc(Store::getId);
        if (CurrentUser.hasRole(user, Role.MANAGER)) {
            if (user.storeId() == null) {
                return List.of();
            }
            query.eq(Store::getId, user.storeId());
        }
        return storeMapper.selectList(query);
    }

    public Store create(StoreDtos.StoreRequest request) {
        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();
        ensureUnique(code, name, null);
        Store store = new Store();
        apply(store, request, code, name);
        store.setIsActive(request.isActive() == null ? Boolean.TRUE : request.isActive());
        storeMapper.insert(store);
        return store;
    }

    public Store update(Long id, StoreDtos.StoreRequest request) {
        Store store = requireStore(id);
        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();
        ensureUnique(code, name, id);
        apply(store, request, code, name);
        if (request.isActive() != null) {
            store.setIsActive(request.isActive());
        }
        storeMapper.updateById(store);
        return storeMapper.selectById(id);
    }

    public Store requireStore(Long id) {
        Store store = id == null ? null : storeMapper.selectById(id);
        if (store == null) {
            throw BusinessException.notFound("门店不存在");
        }
        return store;
    }

    private void ensureUnique(String code, String name, Long excludeId) {
        var codeQuery = Wrappers.<Store>lambdaQuery().eq(Store::getCode, code);
        var nameQuery = Wrappers.<Store>lambdaQuery().eq(Store::getName, name);
        if (excludeId != null) {
            codeQuery.ne(Store::getId, excludeId);
            nameQuery.ne(Store::getId, excludeId);
        }
        if (storeMapper.selectCount(codeQuery) > 0) {
            throw BusinessException.conflict("门店编码已存在");
        }
        if (storeMapper.selectCount(nameQuery) > 0) {
            throw BusinessException.conflict("门店名称已存在");
        }
    }

    private static void apply(Store store, StoreDtos.StoreRequest request, String code, String name) {
        store.setCode(code);
        store.setName(name);
        store.setRegion(request.region().trim());
        store.setAddress(request.address().trim());
        store.setManagerName(request.managerName().trim());
        store.setPhone(request.phone().trim());
    }
}
