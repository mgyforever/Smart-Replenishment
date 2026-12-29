package com.chainfresh.replenish.suggestion;

import com.chainfresh.replenish.common.ApiResponse;
import com.chainfresh.replenish.common.PageResult;
import com.chainfresh.replenish.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/replenishment")
public class ReplenishmentController {

    private final ReplenishmentService replenishmentService;

    public ReplenishmentController(ReplenishmentService replenishmentService) {
        this.replenishmentService = replenishmentService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<ReplenishmentDtos.DashboardResponse> dashboard() {
        return ApiResponse.ok(replenishmentService.dashboard(CurrentUser.require()));
    }

    @GetMapping("/suggestions")
    public ApiResponse<PageResult<ReplenishmentDtos.SuggestionView>> suggestions(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(replenishmentService.listSuggestions(
                new ReplenishmentDtos.SuggestionQuery(date, storeId, keyword, status, page, size),
                CurrentUser.require()));
    }

    @GetMapping("/suggestions/{id}")
    public ApiResponse<ReplenishmentDtos.SuggestionDetail> suggestion(@PathVariable Long id) {
        return ApiResponse.ok(replenishmentService.getSuggestion(id, CurrentUser.require()));
    }

    @PostMapping("/suggestions/generate")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ReplenishmentDtos.GenerationResult> generate(
            @RequestBody(required = false) ReplenishmentDtos.GenerateRequest request) {
        return ApiResponse.ok(replenishmentService.generate(request));
    }

    @PostMapping("/suggestions/{id}/adjustments")
    @PreAuthorize("hasRole('MANAGER')")
    public ApiResponse<ReplenishmentDtos.SuggestionDetail> adjust(
            @PathVariable Long id, @Valid @RequestBody ReplenishmentDtos.AdjustRequest request) {
        return ApiResponse.ok(replenishmentService.adjust(id, request, CurrentUser.require()));
    }

    @GetMapping("/adjustments")
    public ApiResponse<PageResult<ReplenishmentDtos.AdjustmentView>> adjustments(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(replenishmentService.listAdjustments(status, page, size, CurrentUser.require()));
    }

    @PostMapping("/adjustments/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ApiResponse<ReplenishmentDtos.SuggestionDetail> review(
            @PathVariable Long id, @Valid @RequestBody ReplenishmentDtos.ReviewRequest request) {
        return ApiResponse.ok(replenishmentService.review(id, request, CurrentUser.require()));
    }
}
