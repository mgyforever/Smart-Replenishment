package com.canting.module.f1.controller;

import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.common.dto.BomDto;
import com.canting.common.dto.CalendarEventDto;
import com.canting.common.dto.SalesDailyDto;
import com.canting.common.dto.SkuDto;
import com.canting.common.dto.StoreDto;
import com.canting.common.dto.UserDto;
import com.canting.common.security.CurrentUser;
import com.canting.common.security.CurrentUserHolder;
import com.canting.common.web.Result;
import com.canting.module.f1.dto.SupplierResponse;
import com.canting.module.f1.service.DataScope;
import com.canting.module.f1.service.MasterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * 主数据只读接口（F1）：门店 / SKU / BOM / 供应商 / 销售快照 / 日历 / 在售清单 / 用户。
 * 数据范围：全局角色可看全部门店；其他角色仅授权门店，越权 403 + 40300。
 */
@RestController
@RequestMapping("/api/v1/master")
@RequiredArgsConstructor
@Validated
@Tag(name = "F1 主数据与账号", description = "主数据只读查询")
public class MasterController {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final MasterService masterService;

    @GetMapping("/stores")
    @Operation(summary = "门店列表（按当前用户数据范围过滤）")
    public Result<List<StoreDto>> stores(@RequestParam(required = false) String regionId,
                                         @RequestParam(required = false) String status) {
        CurrentUser user = CurrentUserHolder.get();
        List<StoreDto> all = masterService.stores(regionId, status);
        if (DataScope.isGlobal(user.role())) {
            return Result.ok(all);
        }
        List<StoreDto> mine = all.stream()
                .filter(s -> user.storeIds().contains(s.storeId()))
                .toList();
        return Result.ok(mine);
    }

    @GetMapping("/stores/{storeId}")
    @Operation(summary = "门店详情")
    public Result<StoreDto> store(@PathVariable Long storeId) {
        DataScope.requireStore(storeId);
        StoreDto dto = masterService.store(storeId);
        if (dto == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在");
        }
        return Result.ok(dto);
    }

    @GetMapping("/skus")
    @Operation(summary = "SKU 列表", description = "storeId 非空时只返回该门店在售 SKU；status 可过滤 ENABLED/DISABLED")
    public Result<List<SkuDto>> skus(@RequestParam(required = false) Long storeId,
                                     @RequestParam(required = false) String status) {
        if (storeId != null) {
            DataScope.requireStore(storeId);
        }
        return Result.ok(masterService.skus(storeId, status));
    }

    @GetMapping("/skus/{skuId}")
    @Operation(summary = "SKU 详情（含单位换算、标准成本）")
    public Result<SkuDto> sku(@PathVariable Long skuId) {
        SkuDto dto = masterService.sku(skuId);
        if (dto == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "SKU 不存在");
        }
        return Result.ok(dto);
    }

    @GetMapping("/boms")
    @Operation(summary = "菜品 BOM")
    public Result<BomDto> boms(@RequestParam Long dishId) {
        BomDto dto = masterService.bom(dishId);
        if (dto == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "菜品不存在");
        }
        return Result.ok(dto);
    }

    @GetMapping("/suppliers")
    @Operation(summary = "供应商列表")
    public Result<List<SupplierResponse>> suppliers(@RequestParam(required = false) String status) {
        return Result.ok(masterService.suppliers(status));
    }

    @GetMapping("/sales-daily")
    @Operation(summary = "POS 日销售快照", description = "按门店+日期区间查询有效快照；skuId 可选")
    public Result<List<SalesDailyDto>> salesDaily(@RequestParam Long storeId,
                                                  @RequestParam(required = false) Long skuId,
                                                  @RequestParam LocalDate from,
                                                  @RequestParam LocalDate to) {
        DataScope.requireStore(storeId);
        checkRange(from, to);
        return Result.ok(masterService.salesDaily(storeId, skuId, from, to));
    }

    @GetMapping("/calendar")
    @Operation(summary = "促销/团餐/节假日日历", description = "from/to 可选")
    public Result<List<CalendarEventDto>> calendar(@RequestParam Long storeId,
                                                   @RequestParam(required = false) LocalDate from,
                                                   @RequestParam(required = false) LocalDate to) {
        DataScope.requireStore(storeId);
        checkRange(from, to);
        return Result.ok(masterService.calendar(storeId, from, to));
    }

    @GetMapping("/assortment")
    @Operation(summary = "当日应售 SKU ID 列表", description = "date 可选，默认今天（Asia/Shanghai）")
    public Result<List<Long>> assortment(@RequestParam Long storeId,
                                         @RequestParam(required = false) LocalDate date) {
        DataScope.requireStore(storeId);
        return Result.ok(masterService.assortment(storeId, date == null ? LocalDate.now(ZONE) : date));
    }

    @GetMapping("/users")
    @Operation(summary = "用户列表（仅 ADMIN）", description = "role/status 可选过滤")
    public Result<List<UserDto>> users(@RequestParam(required = false) String role,
                                       @RequestParam(required = false) String status) {
        DataScope.requireAdmin();
        return Result.ok(masterService.users(role, status));
    }

    private static void checkRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "from 不能晚于 to");
        }
    }
}
