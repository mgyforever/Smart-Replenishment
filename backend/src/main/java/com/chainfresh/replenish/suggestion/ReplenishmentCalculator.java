package com.chainfresh.replenish.suggestion;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 可解释的规则基线计算器（不是机器学习预测）。
 *
 * <p>权重假设：最近 7 个自然日依次按 1..7 加权，缺失日期按 0 计入但仍占权重；
 * 覆盖天数 = 采购提前期 + 1 个营业日。三档建议用于表达不确定性：
 * 保底档在预测需求与安全库存上分别乘 0.9 / 0.5；推荐档使用净需求；
 * 上限档分别乘 1.1 / 1.5。每档向上取整到整箱，并遵守最小起订箱数。</p>
 */
@Component
public class ReplenishmentCalculator {

    private static final BigDecimal TOTAL_WEIGHT = new BigDecimal("28");
    private static final BigDecimal LOWER_FORECAST_FACTOR = new BigDecimal("0.90");
    private static final BigDecimal LOWER_SAFETY_FACTOR = new BigDecimal("0.50");
    private static final BigDecimal UPPER_FORECAST_FACTOR = new BigDecimal("1.10");
    private static final BigDecimal UPPER_SAFETY_FACTOR = new BigDecimal("1.50");
    private static final BigDecimal ZERO_QTY = new BigDecimal("0.00");
    private static final int ANALYSIS_SCALE = 4;
    private static final int QTY_SCALE = 2;
    private static final int DAYS = 7;

    public CalculationResult calculate(CalculationInput input) {
        if (input.last7DailySales() == null || input.last7DailySales().size() != DAYS) {
            throw new IllegalArgumentException("近7日销量列表必须正好包含7个元素，缺失销售日用 null 表示");
        }
        requireNonNegative(input.onHandQty(), "现有库存");
        requireNonNegative(input.inTransitQty(), "在途数量");
        requireNonNegative(input.safetyStockQty(), "安全库存");
        if (input.leadTimeDays() < 0) {
            throw new IllegalArgumentException("采购提前期不能为负数");
        }
        if (input.boxSpec() == null || input.boxSpec().signum() <= 0) {
            throw new IllegalArgumentException("箱规必须大于0");
        }
        if (input.moqBoxes() <= 0) {
            throw new IllegalArgumentException("最小起订箱数必须大于0");
        }

        BigDecimal weightedSales = BigDecimal.ZERO;
        int dataDays = 0;
        for (int i = 0; i < DAYS; i++) {
            BigDecimal qty = input.last7DailySales().get(i);
            if (qty != null) {
                requireNonNegative(qty, "销量");
                weightedSales = weightedSales.add(qty.multiply(BigDecimal.valueOf(i + 1L)));
                dataDays++;
            }
        }

        BigDecimal averageDaily = weightedSales.divide(TOTAL_WEIGHT, ANALYSIS_SCALE, RoundingMode.HALF_UP);
        BigDecimal coverageDays = BigDecimal.valueOf(input.leadTimeDays() + 1L);
        BigDecimal forecast = averageDaily.multiply(coverageDays).setScale(ANALYSIS_SCALE, RoundingMode.HALF_UP);
        BigDecimal safety = input.safetyStockQty();
        BigDecimal stock = input.onHandQty().add(input.inTransitQty());
        BigDecimal target = forecast.add(safety).setScale(ANALYSIS_SCALE, RoundingMode.HALF_UP);
        BigDecimal net = target.subtract(stock).max(BigDecimal.ZERO).setScale(ANALYSIS_SCALE, RoundingMode.HALF_UP);

        BigDecimal lowerRaw = forecast.multiply(LOWER_FORECAST_FACTOR)
                .add(safety.multiply(LOWER_SAFETY_FACTOR)).subtract(stock);
        BigDecimal upperRaw = forecast.multiply(UPPER_FORECAST_FACTOR)
                .add(safety.multiply(UPPER_SAFETY_FACTOR)).subtract(stock);

        BigDecimal lowerQty = roundToBoxes(lowerRaw, input.boxSpec(), input.moqBoxes());
        BigDecimal recommendedQty = roundToBoxes(net, input.boxSpec(), input.moqBoxes());
        BigDecimal upperQty = roundToBoxes(upperRaw, input.boxSpec(), input.moqBoxes());

        return new CalculationResult(averageDaily, forecast, target, net,
                lowerQty, recommendedQty, upperQty, dataDays, confidenceOf(dataDays));
    }

    private static BigDecimal roundToBoxes(BigDecimal rawQty, BigDecimal boxSpec, int moqBoxes) {
        if (rawQty.signum() <= 0) {
            return ZERO_QTY;
        }
        BigDecimal requiredBoxes = rawQty.divide(boxSpec, 0, RoundingMode.CEILING);
        BigDecimal actualBoxes = requiredBoxes.max(BigDecimal.valueOf(moqBoxes));
        return actualBoxes.multiply(boxSpec).setScale(QTY_SCALE, RoundingMode.HALF_UP);
    }

    private static String confidenceOf(int dataDays) {
        if (dataDays >= 7) {
            return SuggestionStatuses.CONFIDENCE_HIGH;
        }
        if (dataDays >= 4) {
            return SuggestionStatuses.CONFIDENCE_MEDIUM;
        }
        return SuggestionStatuses.CONFIDENCE_LOW;
    }

    private static void requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(label + "不能为空或负数");
        }
    }

    public record CalculationInput(BigDecimal onHandQty,
                                   BigDecimal inTransitQty,
                                   BigDecimal safetyStockQty,
                                   BigDecimal boxSpec,
                                   int moqBoxes,
                                   int leadTimeDays,
                                   List<BigDecimal> last7DailySales) {
    }

    public record CalculationResult(BigDecimal averageDailyQty,
                                    BigDecimal forecastQty,
                                    BigDecimal targetQty,
                                    BigDecimal netRequirement,
                                    BigDecimal lowerQty,
                                    BigDecimal recommendedQty,
                                    BigDecimal upperQty,
                                    int dataDays,
                                    String confidence) {
    }
}
