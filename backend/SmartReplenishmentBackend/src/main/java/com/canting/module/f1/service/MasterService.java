package com.canting.module.f1.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.dto.BomDto;
import com.canting.common.dto.BomLineDto;
import com.canting.common.dto.CalendarEventDto;
import com.canting.common.dto.SalesDailyDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.StoreDto;
import com.canting.common.dto.UnitConversionDto;
import com.canting.common.dto.UserDto;
import com.canting.module.f1.dto.DishDto;
import com.canting.module.f1.dto.SupplierResponse;
import com.canting.module.f1.entity.Dish;
import com.canting.module.f1.entity.DishBom;
import com.canting.module.f1.entity.PromoCalendar;
import com.canting.module.f1.entity.SalesDailySnapshot;
import com.canting.module.f1.entity.Sku;
import com.canting.module.f1.entity.Store;
import com.canting.module.f1.entity.StoreAssortment;
import com.canting.module.f1.entity.Supplier;
import com.canting.module.f1.entity.UnitConversion;
import com.canting.module.f1.entity.User;
import com.canting.module.f1.entity.UserRegion;
import com.canting.module.f1.entity.UserStore;
import com.canting.module.f1.mapper.DishBomMapper;
import com.canting.module.f1.mapper.DishMapper;
import com.canting.module.f1.mapper.PromoCalendarMapper;
import com.canting.module.f1.mapper.SalesDailySnapshotMapper;
import com.canting.module.f1.mapper.SkuMapper;
import com.canting.module.f1.mapper.StoreAssortmentMapper;
import com.canting.module.f1.mapper.StoreMapper;
import com.canting.module.f1.mapper.SupplierMapper;
import com.canting.module.f1.mapper.UnitConversionMapper;
import com.canting.module.f1.mapper.UserMapper;
import com.canting.module.f1.mapper.UserRegionMapper;
import com.canting.module.f1.mapper.UserStoreMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 主数据只读查询（F1）：REST 与 MasterQueryApi 共用，不做权限校验（由 Controller / 调用方负责数据范围）。
 */
@Service
@RequiredArgsConstructor
public class MasterService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final StoreMapper storeMapper;
    private final SkuMapper skuMapper;
    private final SupplierMapper supplierMapper;
    private final UnitConversionMapper unitConversionMapper;
    private final DishMapper dishMapper;
    private final DishBomMapper dishBomMapper;
    private final SalesDailySnapshotMapper salesDailySnapshotMapper;
    private final PromoCalendarMapper promoCalendarMapper;
    private final StoreAssortmentMapper storeAssortmentMapper;
    private final UserMapper userMapper;
    private final UserStoreMapper userStoreMapper;
    private final UserRegionMapper userRegionMapper;

    // ------------------------------------------------------------ 门店
    public StoreDto store(Long storeId) {
        if (storeId == null) {
            return null;
        }
        Store store = storeMapper.selectById(storeId);
        return store == null ? null : toStoreDto(store);
    }

    public List<StoreDto> stores() {
        return storeMapper.selectList(new LambdaQueryWrapper<Store>().orderByAsc(Store::getStoreId))
                .stream().map(this::toStoreDto).toList();
    }

    public List<StoreDto> stores(String regionId, String status) {
        LambdaQueryWrapper<Store> qw = new LambdaQueryWrapper<Store>().orderByAsc(Store::getStoreId);
        if (regionId != null && !regionId.isBlank()) {
            qw.eq(Store::getRegionId, regionId);
        }
        if (status != null && !status.isBlank()) {
            qw.eq(Store::getStatus, status);
        }
        return storeMapper.selectList(qw).stream().map(this::toStoreDto).toList();
    }

    // ------------------------------------------------------------ SKU
    public SkuDto sku(Long skuId) {
        if (skuId == null) {
            return null;
        }
        Sku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            return null;
        }
        Map<Long, List<UnitConversionDto>> conv = conversions(List.of(skuId));
        return toSkuDto(sku, supplierNames(List.of(sku.getSupplierId())).get(sku.getSupplierId()),
                conv.getOrDefault(skuId, List.of()));
    }

    /**
     * SKU 列表；storeId 非空时限定为该门店当日有效且在售的 SKU（md_store_assortment）。
     */
    public List<SkuDto> skus(Long storeId, String status) {
        List<Long> allowed = null;
        if (storeId != null) {
            allowed = assortment(storeId, LocalDate.now(ZONE));
            if (allowed.isEmpty()) {
                return List.of();
            }
        }
        LambdaQueryWrapper<Sku> qw = new LambdaQueryWrapper<Sku>().orderByAsc(Sku::getSkuId);
        if (status != null && !status.isBlank()) {
            qw.eq(Sku::getStatus, status);
        }
        if (allowed != null) {
            qw.in(Sku::getSkuId, allowed);
        }
        List<Sku> skus = skuMapper.selectList(qw);
        if (skus.isEmpty()) {
            return List.of();
        }
        Map<Long, List<UnitConversionDto>> conv = conversions(skus.stream().map(Sku::getSkuId).toList());
        Map<Long, String> supplierNames = supplierNames(skus.stream().map(Sku::getSupplierId).distinct().toList());
        return skus.stream()
                .map(s -> toSkuDto(s, supplierNames.get(s.getSupplierId()), conv.getOrDefault(s.getSkuId(), List.of())))
                .toList();
    }

    // ------------------------------------------------------------ 菜品 BOM / 供应商
    public BomDto bom(Long dishId) {
        if (dishId == null) {
            return null;
        }
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            return null;
        }
        List<DishBom> boms = dishBomMapper.selectList(new LambdaQueryWrapper<DishBom>()
                .eq(DishBom::getDishId, dishId).orderByAsc(DishBom::getBomId));
        Map<Long, String> skuNames = new HashMap<>();
        if (!boms.isEmpty()) {
            List<Long> skuIds = boms.stream().map(DishBom::getSkuId).distinct().toList();
            skuMapper.selectList(new LambdaQueryWrapper<Sku>().in(Sku::getSkuId, skuIds))
                    .forEach(s -> skuNames.put(s.getSkuId(), s.getSkuName()));
        }
        List<BomLineDto> items = boms.stream()
                .map(b -> new BomLineDto(b.getBomId(), b.getSkuId(), skuNames.get(b.getSkuId()),
                        b.getQtyPerDish(), b.getUnit(), b.getLossRate(), b.getIsOptional()))
                .toList();
        return new BomDto(dish.getDishId(), dish.getDishCode(), dish.getDishName(), items);
    }

    public List<SupplierResponse> suppliers(String status) {
        LambdaQueryWrapper<Supplier> qw = new LambdaQueryWrapper<Supplier>().orderByAsc(Supplier::getSupplierId);
        if (status != null && !status.isBlank()) {
            qw.eq(Supplier::getStatus, status);
        }
        return supplierMapper.selectList(qw)
                .stream()
                .map(s -> new SupplierResponse(s.getSupplierId(), s.getSupplierCode(), s.getSupplierName(),
                        s.getContactName(), s.getContactPhone(), s.getLeadTimeDays(), s.getStatus()))
                .toList();
    }

    public List<DishDto> dishes(String status) {
        LambdaQueryWrapper<Dish> qw = new LambdaQueryWrapper<Dish>().orderByAsc(Dish::getDishId);
        if (status != null && !status.isBlank()) {
            qw.eq(Dish::getStatus, status);
        }
        return dishMapper.selectList(qw).stream()
                .map(d -> new DishDto(d.getDishId(), d.getDishCode(), d.getDishName(), d.getDishCategory(),
                        d.getSalePrice(), d.getStatus(), d.getEffectiveDate()))
                .toList();
    }

    // ------------------------------------------------------------ 销售快照 / 日历 / 在售清单
    public List<SalesDailyDto> salesDaily(Long storeId, Long skuId, LocalDate from, LocalDate to) {
        if (storeId == null) {
            return List.of();
        }
        LambdaQueryWrapper<SalesDailySnapshot> qw = new LambdaQueryWrapper<SalesDailySnapshot>()
                .eq(SalesDailySnapshot::getStoreId, storeId)
                .eq(SalesDailySnapshot::getRowStatus, "SUCCESS");
        if (skuId != null) {
            qw.eq(SalesDailySnapshot::getSkuId, skuId);
        }
        if (from != null) {
            qw.ge(SalesDailySnapshot::getSaleDate, from);
        }
        if (to != null) {
            qw.le(SalesDailySnapshot::getSaleDate, to);
        }
        qw.orderByAsc(SalesDailySnapshot::getSaleDate).orderByAsc(SalesDailySnapshot::getSkuId);
        return salesDailySnapshotMapper.selectList(qw).stream()
                .map(s -> new SalesDailyDto(s.getStoreId(), s.getSkuId(), s.getSaleDate(), s.getQtySold(), s.getSalesAmount()))
                .toList();
    }

    public List<CalendarEventDto> calendar(Long storeId, LocalDate from, LocalDate to) {
        if (storeId == null) {
            return List.of();
        }
        LambdaQueryWrapper<PromoCalendar> qw = new LambdaQueryWrapper<PromoCalendar>()
                .eq(PromoCalendar::getStoreId, storeId);
        if (from != null) {
            qw.ge(PromoCalendar::getEventDate, from);
        }
        if (to != null) {
            qw.le(PromoCalendar::getEventDate, to);
        }
        qw.orderByAsc(PromoCalendar::getEventDate).orderByAsc(PromoCalendar::getCalendarId);
        return promoCalendarMapper.selectList(qw).stream()
                .map(c -> new CalendarEventDto(c.getCalendarId(), c.getStoreId(), c.getEventDate(), c.getEventType(),
                        c.getEventName(), c.getUpliftFactor(), c.getNote()))
                .toList();
    }

    public List<Long> assortment(Long storeId, LocalDate date) {
        if (storeId == null) {
            return List.of();
        }
        LocalDate d = date == null ? LocalDate.now(ZONE) : date;
        return storeAssortmentMapper.selectList(new LambdaQueryWrapper<StoreAssortment>()
                        .eq(StoreAssortment::getStoreId, storeId)
                        .eq(StoreAssortment::getIsOnSale, true)
                        .le(StoreAssortment::getEffectiveFrom, d)
                        .and(w -> w.isNull(StoreAssortment::getEffectiveTo).or().ge(StoreAssortment::getEffectiveTo, d))
                        .orderByAsc(StoreAssortment::getSkuId))
                .stream().map(StoreAssortment::getSkuId).toList();
    }

    // ------------------------------------------------------------ 用户
    public UserDto user(Long userId) {
        if (userId == null) {
            return null;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        List<Long> ids = List.of(userId);
        List<Long> explicit = storeIdsByUsers(ids).getOrDefault(userId, List.of());
        List<String> regions = regionIdsByUsers(ids).getOrDefault(userId, List.of());
        List<Long> effective = effectiveStoreIds(user.getRole(), explicit, regions);
        return new UserDto(user.getUserId(), user.getUsername(), user.getDisplayName(), user.getRole(),
                user.getStatus(), effective, regions);
    }

    public List<UserDto> users(String role, String status) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<User>().orderByAsc(User::getUserId);
        if (role != null && !role.isBlank()) {
            qw.eq(User::getRole, role);
        }
        if (status != null && !status.isBlank()) {
            qw.eq(User::getStatus, status);
        }
        List<User> users = userMapper.selectList(qw);
        if (users.isEmpty()) {
            return List.of();
        }
        List<Long> ids = users.stream().map(User::getUserId).toList();
        Map<Long, List<Long>> stores = storeIdsByUsers(ids);
        Map<Long, List<String>> regions = regionIdsByUsers(ids);
        List<Store> allStores = null;
        List<UserDto> out = new ArrayList<>();
        for (User u : users) {
            List<Long> explicit = stores.getOrDefault(u.getUserId(), List.of());
            List<String> regs = regions.getOrDefault(u.getUserId(), List.of());
            List<Long> effective;
            if (DataScope.isGlobal(u.getRole()) || (!regs.isEmpty() && (explicit.isEmpty() || "SUPERVISOR".equals(u.getRole())))) {
                if (allStores == null) {
                    allStores = storeMapper.selectList(new LambdaQueryWrapper<Store>().orderByAsc(Store::getStoreId));
                }
                effective = effectiveStoreIds(u.getRole(), explicit, regs, allStores);
            } else {
                effective = explicit;
            }
            out.add(new UserDto(u.getUserId(), u.getUsername(), u.getDisplayName(), u.getRole(), u.getStatus(),
                    effective, regs));
        }
        return out;
    }

    /** 用户的有效可访问门店：与登录签发 JWT 的 storeIds 口径一致（全局=全部；督导=区域门店；其余=授权门店）。 */
    private List<Long> effectiveStoreIds(String role, List<Long> explicit, List<String> regionIds) {
        if (DataScope.isGlobal(role) || (!regionIds.isEmpty() && (explicit.isEmpty() || "SUPERVISOR".equals(role)))) {
            List<Store> allStores = storeMapper.selectList(new LambdaQueryWrapper<Store>().orderByAsc(Store::getStoreId));
            return effectiveStoreIds(role, explicit, regionIds, allStores);
        }
        return explicit;
    }

    private List<Long> effectiveStoreIds(String role, List<Long> explicit, List<String> regionIds, List<Store> allStores) {
        if (DataScope.isGlobal(role)) {
            return allStores.stream().map(Store::getStoreId).toList();
        }
        if (!regionIds.isEmpty() && (explicit.isEmpty() || "SUPERVISOR".equals(role))) {
            return allStores.stream().filter(st -> regionIds.contains(st.getRegionId()))
                    .map(Store::getStoreId).toList();
        }
        return explicit;
    }

    // ------------------------------------------------------------ 内部工具
    private StoreDto toStoreDto(Store s) {
        return new StoreDto(s.getStoreId(), s.getStoreCode(), s.getStoreName(), s.getStoreType(), s.getCity(),
                s.getRegionId(), s.getOpenDate(), s.getStatus());
    }

    private SkuDto toSkuDto(Sku s, String supplierName, List<UnitConversionDto> unitConversions) {
        return new SkuDto(s.getSkuId(), s.getSkuCode(), s.getSkuName(), s.getCategoryCode(), s.getBaseUnit(),
                s.getShelfLifeDays(), s.getSupplierId(), supplierName, s.getStatus(), s.getStdCost(), unitConversions);
    }

    private Map<Long, List<UnitConversionDto>> conversions(Collection<Long> skuIds) {
        List<Long> ids = skuIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return unitConversionMapper.selectList(new LambdaQueryWrapper<UnitConversion>()
                        .in(UnitConversion::getSkuId, ids)
                        .orderByAsc(UnitConversion::getConversionId))
                .stream()
                .collect(Collectors.groupingBy(UnitConversion::getSkuId, Collectors.mapping(
                        u -> new UnitConversionDto(u.getFromUnit(), u.getToUnit(), u.getFactor(), u.getIsBase()),
                        Collectors.toList())));
    }

    private Map<Long, String> supplierNames(Collection<Long> supplierIds) {
        List<Long> ids = supplierIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return supplierMapper.selectList(new LambdaQueryWrapper<Supplier>().in(Supplier::getSupplierId, ids))
                .stream().collect(Collectors.toMap(Supplier::getSupplierId, Supplier::getSupplierName, (a, b) -> a));
    }

    private Map<Long, List<Long>> storeIdsByUsers(Collection<Long> userIds) {
        List<Long> ids = userIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userStoreMapper.selectList(new LambdaQueryWrapper<UserStore>()
                        .in(UserStore::getUserId, ids)
                        .orderByDesc(UserStore::getIsDefault)
                        .orderByAsc(UserStore::getUserStoreId))
                .stream()
                .collect(Collectors.groupingBy(UserStore::getUserId,
                        Collectors.mapping(UserStore::getStoreId, Collectors.toList())));
    }

    private Map<Long, List<String>> regionIdsByUsers(Collection<Long> userIds) {
        List<Long> ids = userIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userRegionMapper.selectList(new LambdaQueryWrapper<UserRegion>()
                        .in(UserRegion::getUserId, ids)
                        .orderByAsc(UserRegion::getUserRegionId))
                .stream()
                .collect(Collectors.groupingBy(UserRegion::getUserId,
                        Collectors.mapping(UserRegion::getRegionId, Collectors.toList())));
    }
}
