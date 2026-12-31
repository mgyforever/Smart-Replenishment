package com.canting.module.f1.controller;

import com.canting.common.dto.BomLineDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.UnitConversionDto;
import com.canting.common.web.Result;
import com.canting.module.f1.dto.BomLineRequest;
import com.canting.module.f1.dto.DishDto;
import com.canting.module.f1.dto.DishSaveRequest;
import com.canting.module.f1.dto.SkuSaveRequest;
import com.canting.module.f1.dto.SupplierResponse;
import com.canting.module.f1.dto.SupplierSaveRequest;
import com.canting.module.f1.dto.UnitConversionRequest;
import com.canting.module.f1.service.SkuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** F1 SKU、单位换算、菜品/BOM、供应商写接口。 */
@RestController
@RequestMapping("/api/v1/master")
@RequiredArgsConstructor
@Validated
@Tag(name = "F1 商品与配方维护", description = "SKU、单位换算、菜品 BOM、供应商")
public class SkuController {

    private final SkuService skuService;

    @PostMapping("/skus")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "新增 SKU（ADMIN/PLANNER）")
    public Result<SkuDto> createSku(@Valid @RequestBody SkuSaveRequest request) {
        return Result.ok(skuService.createSku(request));
    }

    @PutMapping("/skus/{skuId}")
    @Operation(summary = "修改 SKU（ADMIN/PLANNER）")
    public Result<SkuDto> updateSku(@PathVariable Long skuId, @Valid @RequestBody SkuSaveRequest request) {
        return Result.ok(skuService.updateSku(skuId, request));
    }

    @DeleteMapping("/skus/{skuId}")
    @Operation(summary = "逻辑停用 SKU（ADMIN/PLANNER）")
    public Result<Void> disableSku(@PathVariable Long skuId) {
        skuService.disableSku(skuId);
        return Result.ok();
    }

    @PutMapping("/skus/{skuId}/unit-conversions")
    @Operation(summary = "整体替换 SKU 单位换算（ADMIN/PLANNER）")
    public Result<List<UnitConversionDto>> saveUnitConversions(
            @PathVariable Long skuId,
            @Valid @RequestBody List<@Valid UnitConversionRequest> requests) {
        return Result.ok(skuService.saveUnitConversions(skuId, requests));
    }

    @GetMapping("/dishes")
    @Operation(summary = "菜品列表")
    public Result<List<DishDto>> dishes(@RequestParam(required = false) String status) {
        return Result.ok(skuService.dishes(status));
    }

    @PostMapping("/dishes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "新增菜品（ADMIN/PLANNER）")
    public Result<DishDto> createDish(@Valid @RequestBody DishSaveRequest request) {
        return Result.ok(skuService.createDish(request));
    }

    @PutMapping("/dishes/{dishId}")
    @Operation(summary = "修改菜品（ADMIN/PLANNER）")
    public Result<DishDto> updateDish(@PathVariable Long dishId, @Valid @RequestBody DishSaveRequest request) {
        return Result.ok(skuService.updateDish(dishId, request));
    }

    @PutMapping("/boms/{dishId}")
    @Operation(summary = "整体替换菜品 BOM（ADMIN/PLANNER）")
    public Result<List<BomLineDto>> saveBom(@PathVariable Long dishId,
                                            @Valid @RequestBody List<@Valid BomLineRequest> requests) {
        return Result.ok(skuService.saveBom(dishId, requests));
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "新增供应商（ADMIN/PLANNER）")
    public Result<SupplierResponse> createSupplier(@Valid @RequestBody SupplierSaveRequest request) {
        return Result.ok(skuService.createSupplier(request));
    }

    @PutMapping("/suppliers/{supplierId}")
    @Operation(summary = "修改供应商（ADMIN/PLANNER）")
    public Result<SupplierResponse> updateSupplier(@PathVariable Long supplierId,
                                                   @Valid @RequestBody SupplierSaveRequest request) {
        return Result.ok(skuService.updateSupplier(supplierId, request));
    }
}
