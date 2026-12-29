package com.chainfresh.replenish.ingredient;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class IngredientDtos {

    private IngredientDtos() {
    }

    public record IngredientRequest(
            @NotBlank(message = "食材编码不能为空")
            @Pattern(regexp = "^[A-Za-z0-9_-]{2,24}$", message = "食材编码须为2-24位字母、数字、下划线或短横线")
            String skuCode,
            @NotBlank(message = "食材名称不能为空") @Size(min = 1, max = 60, message = "食材名称最多60个字符")
            String name,
            @NotBlank(message = "食材分类不能为空") @Size(max = 30, message = "食材分类最多30个字符")
            String category,
            @NotBlank(message = "计量单位不能为空") @Size(max = 10, message = "计量单位最多10个字符")
            String unit,
            @NotNull(message = "保质期不能为空") @Min(value = 1, message = "保质期至少1天")
            @Max(value = 3650, message = "保质期不能超过3650天")
            Integer shelfLifeDays,
            @NotBlank(message = "存储方式不能为空")
            @Pattern(regexp = "^(AMBIENT|CHILLED|FROZEN)$", message = "存储方式须为常温、冷藏或冷冻")
            String storageType,
            @Size(max = 200, message = "食材说明最多200个字符") String description,
            Boolean isActive,
            @NotNull(message = "供应商不能为空") Long supplierId,
            @NotNull(message = "箱规不能为空")
            @DecimalMin(value = "0.01", message = "箱规必须大于0")
            @Digits(integer = 8, fraction = 2, message = "箱规最多8位整数、2位小数")
            BigDecimal boxSpec,
            @NotNull(message = "最小起订箱数不能为空") @Min(value = 1, message = "最小起订箱数至少为1")
            @Max(value = 10000, message = "最小起订箱数不能超过10000")
            Integer moqBoxes,
            @NotNull(message = "采购提前期不能为空") @Min(value = 0, message = "采购提前期不能为负数")
            @Max(value = 365, message = "采购提前期不能超过365天")
            Integer leadTimeDays,
            @NotNull(message = "采购单价不能为空") @DecimalMin(value = "0.00", message = "采购单价不能为负数")
            @Digits(integer = 8, fraction = 2, message = "采购单价最多8位整数、2位小数")
            BigDecimal unitPrice) {
    }

    public record IngredientView(Long id, String skuCode, String name, String category, String unit,
                                 Integer shelfLifeDays, String storageType, String description, Boolean isActive,
                                 Long supplyTermId, Long supplierId, String supplierName, BigDecimal boxSpec,
                                 Integer moqBoxes, Integer leadTimeDays, BigDecimal unitPrice,
                                 LocalDateTime updatedAt) {
    }
}
