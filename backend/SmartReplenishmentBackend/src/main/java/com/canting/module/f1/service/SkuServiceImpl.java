package com.canting.module.f1.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.dto.BomLineDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.UnitConversionDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.module.f1.dto.BomLineRequest;
import com.canting.module.f1.dto.DishDto;
import com.canting.module.f1.dto.DishSaveRequest;
import com.canting.module.f1.dto.SkuSaveRequest;
import com.canting.module.f1.dto.SupplierResponse;
import com.canting.module.f1.dto.SupplierSaveRequest;
import com.canting.module.f1.dto.UnitConversionRequest;
import com.canting.module.f1.entity.Dish;
import com.canting.module.f1.entity.DishBom;
import com.canting.module.f1.entity.Sku;
import com.canting.module.f1.entity.Supplier;
import com.canting.module.f1.entity.UnitConversion;
import com.canting.module.f1.mapper.DishBomMapper;
import com.canting.module.f1.mapper.DishMapper;
import com.canting.module.f1.mapper.SkuMapper;
import com.canting.module.f1.mapper.SupplierMapper;
import com.canting.module.f1.mapper.UnitConversionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** SKU/菜品/BOM/供应商维护实现。 */
@Service
@RequiredArgsConstructor
public class SkuServiceImpl implements SkuService {

    private static final Set<String> STATUS = Set.of("ENABLED", "DISABLED");

    private final SkuMapper skuMapper;
    private final SupplierMapper supplierMapper;
    private final UnitConversionMapper unitConversionMapper;
    private final DishMapper dishMapper;
    private final DishBomMapper dishBomMapper;
    private final MasterService masterService;

    // ------------------------------------------------------------ SKU
    @Override
    @Transactional
    public SkuDto createSku(SkuSaveRequest request) {
        DataScope.requireMasterWrite();
        checkSkuCode(request.skuCode(), null);
        requireSupplier(request.supplierId());
        Sku sku = new Sku();
        applySku(sku, request);
        sku.setStatus(normalizeStatus(request.status()));
        skuMapper.insert(sku);
        UnitConversion base = new UnitConversion();
        base.setSkuId(sku.getSkuId());
        base.setFromUnit(sku.getBaseUnit());
        base.setToUnit(sku.getBaseUnit());
        base.setFactor(BigDecimal.ONE);
        base.setIsBase(true);
        unitConversionMapper.insert(base);
        return masterService.sku(sku.getSkuId());
    }

    @Override
    @Transactional
    public SkuDto updateSku(Long skuId, SkuSaveRequest request) {
        DataScope.requireMasterWrite();
        Sku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "SKU 不存在");
        }
        checkSkuCode(request.skuCode(), skuId);
        requireSupplier(request.supplierId());
        if (!sku.getBaseUnit().equals(request.baseUnit())) {
            Long conversions = unitConversionMapper.selectCount(new LambdaQueryWrapper<UnitConversion>()
                    .eq(UnitConversion::getSkuId, skuId));
            if (conversions > 0) {
                throw new BizException(ErrorCode.BIZ_RULE, "SKU 已存在单位换算，不能修改基础单位");
            }
        }
        applySku(sku, request);
        if (request.status() != null && !request.status().isBlank()) {
            sku.setStatus(normalizeStatus(request.status()));
        }
        skuMapper.updateById(sku);
        return masterService.sku(skuId);
    }

    @Override
    @Transactional
    public void disableSku(Long skuId) {
        DataScope.requireMasterWrite();
        Sku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "SKU 不存在");
        }
        sku.setStatus("DISABLED");
        skuMapper.updateById(sku);
    }

    @Override
    @Transactional
    public List<UnitConversionDto> saveUnitConversions(Long skuId, List<UnitConversionRequest> requests) {
        DataScope.requireMasterWrite();
        Sku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "SKU 不存在");
        }
        Set<String> fromUnits = new HashSet<>();
        int baseCount = 0;
        for (UnitConversionRequest item : requests) {
            if (!fromUnits.add(item.fromUnit())) {
                throw new BizException(ErrorCode.BIZ_RULE, "同一 SKU 的来源单位不能重复：" + item.fromUnit());
            }
            if (item.factor() == null || item.factor().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.BIZ_RULE, "换算系数必须大于 0");
            }
            boolean base = Boolean.TRUE.equals(item.isBase());
            if (base) {
                baseCount++;
                if (!sku.getBaseUnit().equals(item.fromUnit()) || !sku.getBaseUnit().equals(item.toUnit())
                        || item.factor().compareTo(BigDecimal.ONE) != 0) {
                    throw new BizException(ErrorCode.BIZ_RULE, "基本单位行必须为 from=to=baseUnit 且 factor=1");
                }
            } else if (!sku.getBaseUnit().equals(item.toUnit())) {
                throw new BizException(ErrorCode.BIZ_RULE, "换算行目标单位必须等于 SKU 基本单位");
            }
        }
        if (baseCount != 1) {
            throw new BizException(ErrorCode.BIZ_RULE, "每个 SKU 必须且只能有一条基本单位行");
        }
        unitConversionMapper.delete(new LambdaQueryWrapper<UnitConversion>().eq(UnitConversion::getSkuId, skuId));
        List<UnitConversionDto> out = new ArrayList<>();
        for (UnitConversionRequest item : requests) {
            UnitConversion row = new UnitConversion();
            row.setSkuId(skuId);
            row.setFromUnit(item.fromUnit());
            row.setToUnit(item.toUnit());
            row.setFactor(item.factor());
            row.setIsBase(item.isBase());
            unitConversionMapper.insert(row);
            out.add(new UnitConversionDto(row.getFromUnit(), row.getToUnit(), row.getFactor(), row.getIsBase()));
        }
        return out;
    }

    // ------------------------------------------------------------ 菜品/BOM
    @Override
    public List<DishDto> dishes(String status) {
        return masterService.dishes(status);
    }

    @Override
    @Transactional
    public DishDto createDish(DishSaveRequest request) {
        DataScope.requireMasterWrite();
        checkDishCode(request.dishCode(), null);
        Dish dish = new Dish();
        applyDish(dish, request);
        dish.setStatus(normalizeStatus(request.status()));
        dishMapper.insert(dish);
        return toDishDto(dish);
    }

    @Override
    @Transactional
    public DishDto updateDish(Long dishId, DishSaveRequest request) {
        DataScope.requireMasterWrite();
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "菜品不存在");
        }
        checkDishCode(request.dishCode(), dishId);
        applyDish(dish, request);
        if (request.status() != null && !request.status().isBlank()) {
            dish.setStatus(normalizeStatus(request.status()));
        }
        dishMapper.updateById(dish);
        return toDishDto(dish);
    }

    @Override
    @Transactional
    public List<BomLineDto> saveBom(Long dishId, List<BomLineRequest> requests) {
        DataScope.requireMasterWrite();
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "菜品不存在");
        }
        if (!"ENABLED".equals(dish.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE, "菜品已停用，不能维护 BOM");
        }
        Set<Long> skuIds = new HashSet<>();
        for (BomLineRequest line : requests) {
            if (!skuIds.add(line.skuId())) {
                throw new BizException(ErrorCode.BIZ_RULE, "同一菜品不能重复使用 SKU：" + line.skuId());
            }
            Sku sku = skuMapper.selectById(line.skuId());
            if (sku == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "SKU 不存在：" + line.skuId());
            }
            if (!"ENABLED".equals(sku.getStatus())) {
                throw new BizException(ErrorCode.BIZ_RULE, "SKU 已停用：" + sku.getSkuCode());
            }
            if (line.qtyPerDish() == null || line.qtyPerDish().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.BIZ_RULE, "每份用量必须大于 0");
            }
            if (line.lossRate() == null || line.lossRate().compareTo(BigDecimal.ZERO) < 0
                    || line.lossRate().compareTo(BigDecimal.ONE) > 0) {
                throw new BizException(ErrorCode.BIZ_RULE, "损耗率必须在 0 到 1 之间");
            }
            UnitConversion conversion = unitConversionMapper.selectOne(new LambdaQueryWrapper<UnitConversion>()
                    .eq(UnitConversion::getSkuId, line.skuId())
                    .eq(UnitConversion::getFromUnit, line.unit()));
            if (conversion == null && !sku.getBaseUnit().equals(line.unit())) {
                throw new BizException(ErrorCode.BIZ_RULE, "BOM 单位不存在：" + line.unit());
            }
        }
        dishBomMapper.delete(new LambdaQueryWrapper<DishBom>().eq(DishBom::getDishId, dishId));
        Map<Long, String> skuNames = new HashMap<>();
        List<BomLineDto> out = new ArrayList<>();
        for (BomLineRequest line : requests) {
            Sku sku = skuMapper.selectById(line.skuId());
            skuNames.put(line.skuId(), sku == null ? null : sku.getSkuName());
            DishBom row = new DishBom();
            row.setDishId(dishId);
            row.setSkuId(line.skuId());
            row.setQtyPerDish(line.qtyPerDish());
            row.setUnit(line.unit());
            row.setLossRate(line.lossRate());
            row.setIsOptional(line.isOptional());
            dishBomMapper.insert(row);
            out.add(new BomLineDto(row.getBomId(), row.getSkuId(), skuNames.get(row.getSkuId()),
                    row.getQtyPerDish(), row.getUnit(), row.getLossRate(), row.getIsOptional()));
        }
        return out;
    }

    // ------------------------------------------------------------ 供应商
    @Override
    @Transactional
    public SupplierResponse createSupplier(SupplierSaveRequest request) {
        DataScope.requireMasterWrite();
        checkSupplierCode(request.supplierCode(), null);
        Supplier supplier = new Supplier();
        applySupplier(supplier, request);
        supplier.setStatus(normalizeStatus(request.status()));
        supplierMapper.insert(supplier);
        return toSupplierDto(supplier);
    }

    @Override
    @Transactional
    public SupplierResponse updateSupplier(Long supplierId, SupplierSaveRequest request) {
        DataScope.requireMasterWrite();
        Supplier supplier = supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "供应商不存在");
        }
        checkSupplierCode(request.supplierCode(), supplierId);
        applySupplier(supplier, request);
        if (request.status() != null && !request.status().isBlank()) {
            supplier.setStatus(normalizeStatus(request.status()));
        }
        supplierMapper.updateById(supplier);
        return toSupplierDto(supplier);
    }

    // ------------------------------------------------------------ 内部工具
    private void requireSupplier(Long supplierId) {
        Supplier supplier = supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "供应商不存在");
        }
        if (!"ENABLED".equals(supplier.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE, "供应商已停用");
        }
    }

    private void checkSkuCode(String code, Long excludeId) {
        LambdaQueryWrapper<Sku> qw = new LambdaQueryWrapper<Sku>().eq(Sku::getSkuCode, code);
        if (excludeId != null) {
            qw.ne(Sku::getSkuId, excludeId);
        }
        if (skuMapper.selectCount(qw) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "SKU 编码已存在：" + code);
        }
    }

    private void checkDishCode(String code, Long excludeId) {
        LambdaQueryWrapper<Dish> qw = new LambdaQueryWrapper<Dish>().eq(Dish::getDishCode, code);
        if (excludeId != null) {
            qw.ne(Dish::getDishId, excludeId);
        }
        if (dishMapper.selectCount(qw) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "菜品编码已存在：" + code);
        }
    }

    private void checkSupplierCode(String code, Long excludeId) {
        LambdaQueryWrapper<Supplier> qw = new LambdaQueryWrapper<Supplier>().eq(Supplier::getSupplierCode, code);
        if (excludeId != null) {
            qw.ne(Supplier::getSupplierId, excludeId);
        }
        if (supplierMapper.selectCount(qw) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "供应商编码已存在：" + code);
        }
    }

    private static void applySku(Sku sku, SkuSaveRequest request) {
        sku.setSkuCode(request.skuCode().trim());
        sku.setSkuName(request.skuName().trim());
        sku.setCategoryCode(request.categoryCode());
        sku.setBaseUnit(request.baseUnit());
        sku.setShelfLifeDays(request.shelfLifeDays());
        sku.setSupplierId(request.supplierId());
        sku.setStdCost(request.stdCost());
    }

    private static void applyDish(Dish dish, DishSaveRequest request) {
        dish.setDishCode(request.dishCode().trim());
        dish.setDishName(request.dishName().trim());
        dish.setDishCategory(request.dishCategory());
        dish.setSalePrice(request.salePrice());
        dish.setEffectiveDate(request.effectiveDate());
    }

    private static void applySupplier(Supplier supplier, SupplierSaveRequest request) {
        supplier.setSupplierCode(request.supplierCode().trim());
        supplier.setSupplierName(request.supplierName().trim());
        supplier.setContactName(request.contactName());
        supplier.setContactPhone(request.contactPhone());
        supplier.setLeadTimeDays(request.leadTimeDays());
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "ENABLED";
        }
        if (!STATUS.contains(status)) {
            throw new BizException(ErrorCode.BIZ_RULE, "状态只能是 ENABLED/DISABLED");
        }
        return status;
    }

    private static DishDto toDishDto(Dish d) {
        return new DishDto(d.getDishId(), d.getDishCode(), d.getDishName(), d.getDishCategory(), d.getSalePrice(),
                d.getStatus(), d.getEffectiveDate());
    }

    private static SupplierResponse toSupplierDto(Supplier s) {
        return new SupplierResponse(s.getSupplierId(), s.getSupplierCode(), s.getSupplierName(), s.getContactName(),
                s.getContactPhone(), s.getLeadTimeDays(), s.getStatus());
    }
}
