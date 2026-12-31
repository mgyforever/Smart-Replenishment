package com.canting.module.f1.controller;

import com.canting.common.dto.StoreDto;
import com.canting.common.web.Result;
import com.canting.module.f1.dto.AssortmentSaveRequest;
import com.canting.module.f1.dto.StoreSaveRequest;
import com.canting.module.f1.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** F1 门店与在售清单写接口。 */
@RestController
@RequestMapping("/api/v1/master")
@RequiredArgsConstructor
@Validated
@Tag(name = "F1 门店维护", description = "门店新增/修改、在售清单整体替换")
public class StoreController {

    private final StoreService storeService;

    @PostMapping("/stores")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "新增门店（ADMIN/PLANNER）")
    public Result<StoreDto> create(@Valid @RequestBody StoreSaveRequest request) {
        return Result.ok(storeService.create(request));
    }

    @PutMapping("/stores/{storeId}")
    @Operation(summary = "修改门店（ADMIN/PLANNER）")
    public Result<StoreDto> update(@PathVariable Long storeId, @Valid @RequestBody StoreSaveRequest request) {
        return Result.ok(storeService.update(storeId, request));
    }

    @PutMapping("/assortment")
    @Operation(summary = "整体替换门店在售清单（ADMIN/PLANNER）")
    public Result<Void> saveAssortment(@Valid @RequestBody AssortmentSaveRequest request) {
        storeService.saveAssortment(request);
        return Result.ok();
    }
}
