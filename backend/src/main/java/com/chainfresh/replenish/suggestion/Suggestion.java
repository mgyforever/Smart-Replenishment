package com.chainfresh.replenish.suggestion;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("suggestion")
public class Suggestion {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long storeId;
    private Long ingredientId;
    private LocalDate suggestionDate;
    private BigDecimal averageDailyQty;
    private BigDecimal forecastQty;
    private BigDecimal onHandQty;
    private BigDecimal inTransitQty;
    private BigDecimal safetyStockQty;
    private BigDecimal targetQty;
    private BigDecimal netRequirement;
    private BigDecimal lowerQty;
    private BigDecimal recommendedQty;
    private BigDecimal upperQty;
    private BigDecimal adjustedQty;
    private BigDecimal finalQty;
    private Integer dataDays;
    private Integer leadTimeDays;
    private BigDecimal boxSpec;
    private Integer moqBoxes;
    private BigDecimal unitPrice;
    private String confidence;
    private String status;
    private LocalDateTime generatedAt;
    private LocalDateTime updatedAt;
    @Version
    private Integer version;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public Long getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Long ingredientId) {
        this.ingredientId = ingredientId;
    }

    public LocalDate getSuggestionDate() {
        return suggestionDate;
    }

    public void setSuggestionDate(LocalDate suggestionDate) {
        this.suggestionDate = suggestionDate;
    }

    public BigDecimal getAverageDailyQty() {
        return averageDailyQty;
    }

    public void setAverageDailyQty(BigDecimal averageDailyQty) {
        this.averageDailyQty = averageDailyQty;
    }

    public BigDecimal getForecastQty() {
        return forecastQty;
    }

    public void setForecastQty(BigDecimal forecastQty) {
        this.forecastQty = forecastQty;
    }

    public BigDecimal getOnHandQty() {
        return onHandQty;
    }

    public void setOnHandQty(BigDecimal onHandQty) {
        this.onHandQty = onHandQty;
    }

    public BigDecimal getInTransitQty() {
        return inTransitQty;
    }

    public void setInTransitQty(BigDecimal inTransitQty) {
        this.inTransitQty = inTransitQty;
    }

    public BigDecimal getSafetyStockQty() {
        return safetyStockQty;
    }

    public void setSafetyStockQty(BigDecimal safetyStockQty) {
        this.safetyStockQty = safetyStockQty;
    }

    public BigDecimal getTargetQty() {
        return targetQty;
    }

    public void setTargetQty(BigDecimal targetQty) {
        this.targetQty = targetQty;
    }

    public BigDecimal getNetRequirement() {
        return netRequirement;
    }

    public void setNetRequirement(BigDecimal netRequirement) {
        this.netRequirement = netRequirement;
    }

    public BigDecimal getLowerQty() {
        return lowerQty;
    }

    public void setLowerQty(BigDecimal lowerQty) {
        this.lowerQty = lowerQty;
    }

    public BigDecimal getRecommendedQty() {
        return recommendedQty;
    }

    public void setRecommendedQty(BigDecimal recommendedQty) {
        this.recommendedQty = recommendedQty;
    }

    public BigDecimal getUpperQty() {
        return upperQty;
    }

    public void setUpperQty(BigDecimal upperQty) {
        this.upperQty = upperQty;
    }

    public BigDecimal getAdjustedQty() {
        return adjustedQty;
    }

    public void setAdjustedQty(BigDecimal adjustedQty) {
        this.adjustedQty = adjustedQty;
    }

    public BigDecimal getFinalQty() {
        return finalQty;
    }

    public void setFinalQty(BigDecimal finalQty) {
        this.finalQty = finalQty;
    }

    public Integer getDataDays() {
        return dataDays;
    }

    public void setDataDays(Integer dataDays) {
        this.dataDays = dataDays;
    }

    public Integer getLeadTimeDays() {
        return leadTimeDays;
    }

    public void setLeadTimeDays(Integer leadTimeDays) {
        this.leadTimeDays = leadTimeDays;
    }

    public BigDecimal getBoxSpec() {
        return boxSpec;
    }

    public void setBoxSpec(BigDecimal boxSpec) {
        this.boxSpec = boxSpec;
    }

    public Integer getMoqBoxes() {
        return moqBoxes;
    }

    public void setMoqBoxes(Integer moqBoxes) {
        this.moqBoxes = moqBoxes;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getConfidence() {
        return confidence;
    }

    public void setConfidence(String confidence) {
        this.confidence = confidence;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
