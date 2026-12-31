package com.canting.module.f1.controller;

import com.canting.common.web.Result;
import com.canting.module.f1.dto.FixExceptionRequest;
import com.canting.module.f1.dto.ImportExceptionDto;
import com.canting.module.f1.dto.ImportResult;
import com.canting.module.f1.service.ImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

/** F1 POS 销售数据导入与异常处理接口。 */
@RestController
@RequestMapping("/api/v1/master")
@RequiredArgsConstructor
@Validated
@Tag(name = "F1 销售导入与异常", description = "UC-14 导入、UC-15 修正与重导")
public class ImportController {

    private final ImportService importService;

    @PostMapping("/sales-daily/import")
    @Operation(summary = "导入 POS CSV（ADMIN/PLANNER）")
    public Result<ImportResult> importSales(
            @RequestParam("file") MultipartFile file,
            @RequestParam String batchNo,
            @RequestParam Long storeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate saleDate) {
        return Result.ok(importService.importSales(file, batchNo, storeId, saleDate));
    }

    @PostMapping("/sales-daily/import/{batchNo}/reimport")
    @Operation(summary = "修正后重导（ADMIN/PLANNER）")
    public Result<ImportResult> reimport(@PathVariable String batchNo) {
        return Result.ok(importService.reimport(batchNo));
    }

    @GetMapping("/import-exceptions")
    @Operation(summary = "异常清单（ADMIN/PLANNER/MANAGER，店长仅本店）")
    public Result<List<ImportExceptionDto>> exceptions(
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String rowStatus) {
        return Result.ok(importService.exceptions(batchNo, rowStatus));
    }

    @PutMapping("/import-exceptions/{id}")
    @Operation(summary = "保存异常行修正（ADMIN/PLANNER/MANAGER，店长仅本店）")
    public Result<ImportExceptionDto> fixException(
            @PathVariable Long id,
            @Valid @RequestBody FixExceptionRequest request) {
        return Result.ok(importService.fixException(id, request.correctedPayload()));
    }

    @PutMapping("/import-exceptions/{id}/discard")
    @Operation(summary = "丢弃异常行（ADMIN/PLANNER/MANAGER，店长仅本店）")
    public Result<Void> discardException(@PathVariable Long id) {
        importService.discardException(id);
        return Result.ok();
    }
}
