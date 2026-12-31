package com.canting.module.f1.service;

import com.canting.common.dto.BomLineDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.UnitConversionDto;
import com.canting.module.f1.dto.BomLineRequest;
import com.canting.module.f1.dto.DishDto;
import com.canting.module.f1.dto.DishSaveRequest;
import com.canting.module.f1.dto.SkuSaveRequest;
import com.canting.module.f1.dto.SupplierResponse;
import com.canting.module.f1.dto.SupplierSaveRequest;
import com.canting.module.f1.dto.UnitConversionRequest;

import java.util.List;

/** SKU、单位换算、菜品/BOM、供应商维护（F1 写接口）。 */
public interface SkuService {

    SkuDto createSku(SkuSaveRequest request);

    SkuDto updateSku(Long skuId, SkuSaveRequest request);

    /** 逻辑停用，不物理删除。 */
    void disableSku(Long skuId);

    List<UnitConversionDto> saveUnitConversions(Long skuId, List<UnitConversionRequest> requests);

    List<DishDto> dishes(String status);

    DishDto createDish(DishSaveRequest request);

    DishDto updateDish(Long dishId, DishSaveRequest request);

    List<BomLineDto> saveBom(Long dishId, List<BomLineRequest> requests);

    SupplierResponse createSupplier(SupplierSaveRequest request);

    SupplierResponse updateSupplier(Long supplierId, SupplierSaveRequest request);
}
