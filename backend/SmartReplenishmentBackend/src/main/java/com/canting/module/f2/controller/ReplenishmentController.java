package com.canting.module.f2.controller;

import com.canting.common.security.CurrentUser;
import com.canting.common.web.Result;
import com.canting.module.f2.dto.BacktestRequest;
import com.canting.module.f2.dto.BacktestResponse;
import com.canting.module.f2.dto.ParamResponse;
import com.canting.module.f2.dto.ParamUpdateRequest;
import com.canting.module.f2.dto.RecalculateRequest;
import com.canting.module.f2.dto.RecalculateResponse;
import com.canting.module.f2.dto.SuggestionResponse;
import com.canting.module.f2.service.AccessGuard;
import com.canting.module.f2.service.BacktestService;
import com.canting.module.f2.service.ParamService;
import com.canting.module.f2.service.SuggestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * F2 补货建议对外接口（编码规范 §9.5，前缀 /api/v1/replenishment，Result 信封）。
 */
@RestController
@RequestMapping("/api/v1/replenishment")
@RequiredArgsConstructor
@Validated
@Tag(name = "F2 补货建议", description = "补货建议、补货参数、回测")
public class ReplenishmentController {

    private final SuggestService suggestService;
    private final ParamService paramService;
    private final BacktestService backtestService;

    @GetMapping("/suggestions")
    @Operation(summary = "查看某门店某日的已发布补货建议", description = "只返回 PUBLISHED 版本；无建议 404")
    public Result<SuggestionResponse> suggestions(@RequestParam Long storeId, @RequestParam LocalDate sugDate) {
        AccessGuard.requireRole(AccessGuard.VIEW_SUGGESTION, "查看补货建议");
        AccessGuard.requireStore(storeId);
        return Result.ok(suggestService.getPublished(storeId, sugDate));
    }

    @PostMapping("/suggestions/recalculate")
    @Operation(summary = "手动重算补货建议（UC-23）", description = "同步计算并发布为新版本，旧 PUBLISHED 置 SUPERSEDED")
    public Result<RecalculateResponse> recalculate(@RequestBody @Valid RecalculateRequest req) {
        CurrentUser user = AccessGuard.requireRole(AccessGuard.RECALCULATE, "重算补货建议");
        AccessGuard.requireStore(req.storeId());
        return Result.ok(suggestService.recalculate(req.storeId(), req.sugDate(), user.userId()));
    }

    @GetMapping("/params")
    @Operation(summary = "补货参数版本列表", description = "按 skuId 升序、生效日期降序；skuId 可选")
    public Result<List<ParamResponse>> params(@RequestParam Long storeId, @RequestParam(required = false) Long skuId) {
        AccessGuard.requireRole(AccessGuard.VIEW_PARAM, "查看补货参数");
        AccessGuard.requireStore(storeId);
        return Result.ok(paramService.listVersions(storeId, skuId));
    }

    @PutMapping("/params/{paramId}")
    @Operation(summary = "修改补货参数（保存为新版本）", description = "校验失败 422；生效日期不得早于今天")
    public Result<ParamResponse> updateParam(@PathVariable Long paramId, @RequestBody @Valid ParamUpdateRequest req) {
        CurrentUser user = AccessGuard.requireRole(AccessGuard.EDIT_PARAM, "修改补货参数");
        return Result.ok(paramService.update(paramId, req, user.userId()));
    }

    @GetMapping("/backtests")
    @Operation(summary = "回测记录列表", description = "仅 ADMIN / PLANNER")
    public Result<List<BacktestResponse>> backtests(@RequestParam Long storeId,
                                                    @RequestParam(required = false) LocalDate from,
                                                    @RequestParam(required = false) LocalDate to) {
        AccessGuard.requireRole(AccessGuard.BACKTEST, "查看回测记录");
        AccessGuard.requireStore(storeId);
        return Result.ok(backtestService.list(storeId, from, to));
    }

    @PostMapping("/backtests")
    @Operation(summary = "发起回测（UC-25）", description = "滚动留出 4 周，调用算法服务计算 MAPE / Bias 并落库")
    public Result<BacktestResponse> createBacktest(@RequestBody @Valid BacktestRequest req) {
        AccessGuard.requireRole(AccessGuard.BACKTEST, "发起回测");
        AccessGuard.requireStore(req.storeId());
        return Result.ok(backtestService.run(req.storeId(), req.startDate(), req.endDate()));
    }
}
