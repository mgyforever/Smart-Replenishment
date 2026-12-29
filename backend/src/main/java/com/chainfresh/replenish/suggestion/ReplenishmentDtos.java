package com.chainfresh.replenish.suggestion;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ReplenishmentDtos {

    private ReplenishmentDtos() {
    }

    public record SuggestionQuery(LocalDate date, Long storeId, String keyword, String status,
                                  long page, long size) {
    }

    public record GenerateRequest(LocalDate date, Long storeId) {
    }

    public record GenerationResult(LocalDate suggestionDate, int stores, int generated,
                                   int skippedExisting, int skippedMissingData) {
    }

    public record AdjustRequest(
            @NotNull(message = "请输入调整后的订货量")
            @DecimalMin(value = "0.00", message = "调整后数量不能为负数")
            @Digits(integer = 8, fraction = 2, message = "调整后数量最多8位整数、2位小数")
            BigDecimal qty,
            @NotBlank(message = "请填写调整原因") @Size(max = 200, message = "调整原因最多200个字符")
            String reason) {
    }

    public record ReviewRequest(
            @NotBlank(message = "请选择审批决定")
            @Pattern(regexp = "(?i)^(APPROVE|REJECT)$", message = "审批决定只能为 APPROVE 或 REJECT")
            String decision,
            @Size(max = 200, message = "审批意见最多200个字符") String comment) {
    }

    public record SuggestionView(
            Long id, Long storeId, String storeName, String storeCode,
            Long ingredientId, String ingredientName, String ingredientSku, String category, String unit,
            String storageType, String supplierName, LocalDate suggestionDate,
            BigDecimal averageDailyQty, BigDecimal forecastQty, BigDecimal onHandQty, BigDecimal inTransitQty,
            BigDecimal safetyStockQty, BigDecimal targetQty, BigDecimal netRequirement,
            BigDecimal lowerQty, BigDecimal recommendedQty, BigDecimal upperQty,
            BigDecimal adjustedQty, BigDecimal finalQty, Integer dataDays, Integer leadTimeDays,
            BigDecimal boxSpec, Integer moqBoxes, BigDecimal unitPrice, String confidence, String status,
            LocalDateTime generatedAt, LocalDateTime updatedAt, Integer version) {
    }

    public record AdjustmentView(
            Long id, Long suggestionId, Long storeId, String storeName,
            Long ingredientId, String ingredientName, String unit, BigDecimal recommendedQty,
            BigDecimal beforeQty, BigDecimal afterQty, BigDecimal finalQty, String suggestionStatus,
            String reason, String status, Long requestedBy, String requestedByName,
            Long reviewedBy, String reviewedByName, String reviewComment,
            LocalDateTime createdAt, LocalDateTime reviewedAt) {
    }

    public record SuggestionDetail(SuggestionView suggestion, List<AdjustmentView> history) {
    }

    public record Summary(int storeCount, int activeIngredientCount, int suggestionCount, int openCount,
                          int pendingApprovalCount, int approvedCount, int lowStockCount,
                          BigDecimal finalValue, BigDecimal approvedValue) {
    }

    public record StoreOverview(Long storeId, String storeName, String region, int suggestionCount,
                                int openCount, int pendingApprovalCount, int approvedCount, int rejectedCount,
                                int lowStockCount, BigDecimal finalValue, BigDecimal approvedValue) {
    }

    public record CategoryOverview(String category, int suggestionCount, int approvedCount,
                                   BigDecimal finalValue, BigDecimal approvedValue) {
    }

    public record DashboardResponse(LocalDate suggestionDate, Summary summary,
                                    List<StoreOverview> stores, List<CategoryOverview> categories) {
    }
}
