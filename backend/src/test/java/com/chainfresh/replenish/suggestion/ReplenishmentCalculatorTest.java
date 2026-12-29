package com.chainfresh.replenish.suggestion;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReplenishmentCalculatorTest {

    private final ReplenishmentCalculator calculator = new ReplenishmentCalculator();

    @Test
    void shouldWeightRecentSalesMoreAndRoundEveryTierToBoxes() {
        List<BigDecimal> sales = List.of(decimal("10"), decimal("20"), decimal("30"), decimal("40"),
                decimal("50"), decimal("60"), decimal("70"));
        ReplenishmentCalculator.CalculationResult result = calculator.calculate(input("40", "30", "20",
                "6.25", 1, 2, sales));

        assertEquals(new BigDecimal("50.0000"), result.averageDailyQty());
        assertEquals(new BigDecimal("150.0000"), result.forecastQty());
        assertEquals(new BigDecimal("170.0000"), result.targetQty());
        assertEquals(new BigDecimal("100.0000"), result.netRequirement());
        assertEquals(new BigDecimal("75.00"), result.lowerQty());
        assertEquals(new BigDecimal("100.00"), result.recommendedQty());
        assertEquals(new BigDecimal("125.00"), result.upperQty());
        assertEquals(7, result.dataDays());
        assertEquals(SuggestionStatuses.CONFIDENCE_HIGH, result.confidence());
    }

    @Test
    void shouldApplyMoqFloorToPositiveTiersAndKeepZeroWhenCovered() {
        List<BigDecimal> sales = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            sales.add(new BigDecimal("2"));
        }
        ReplenishmentCalculator.CalculationResult result = calculator.calculate(input("0", "0", "4",
                "10", 2, 0, sales));
        assertEquals(new BigDecimal("20.00"), result.lowerQty());
        assertEquals(new BigDecimal("20.00"), result.recommendedQty());
        assertEquals(new BigDecimal("20.00"), result.upperQty());

        ReplenishmentCalculator.CalculationResult covered = calculator.calculate(input("50", "0", "4",
                "10", 2, 0, sales));
        assertEquals(new BigDecimal("0.00"), covered.lowerQty());
        assertEquals(new BigDecimal("0.00"), covered.recommendedQty());
        assertEquals(new BigDecimal("0.00"), covered.upperQty());
    }

    @Test
    void shouldKeepMissingDaysInWeightAndReportLowConfidence() {
        List<BigDecimal> sales = Arrays.asList(null, decimal("10"), null, decimal("20"), null, null, null);
        ReplenishmentCalculator.CalculationResult result = calculator.calculate(input("0", "0", "2",
                "1.5", 1, 0, sales));

        assertEquals(new BigDecimal("3.5714"), result.averageDailyQty());
        assertEquals(new BigDecimal("3.5714"), result.forecastQty());
        assertEquals(new BigDecimal("5.5714"), result.targetQty());
        assertEquals(new BigDecimal("4.50"), result.lowerQty());
        assertEquals(new BigDecimal("6.00"), result.recommendedQty());
        assertEquals(new BigDecimal("7.50"), result.upperQty());
        assertEquals(2, result.dataDays());
        assertEquals(SuggestionStatuses.CONFIDENCE_LOW, result.confidence());
    }

    @Test
    void shouldConsiderFourDaysAsMediumConfidence() {
        List<BigDecimal> sales = Arrays.asList(decimal("1"), null, decimal("1"), null, decimal("1"), null, decimal("1"));
        ReplenishmentCalculator.CalculationResult result = calculator.calculate(input("0", "0", "0",
                "1", 1, 0, sales));
        assertEquals(4, result.dataDays());
        assertEquals(SuggestionStatuses.CONFIDENCE_MEDIUM, result.confidence());
    }

    @Test
    void shouldRejectInvalidInputs() {
        List<BigDecimal> sales = List.of(decimal("1"), decimal("1"), decimal("1"), decimal("1"),
                decimal("1"), decimal("1"), decimal("1"));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(
                input("0", "0", "0", "0", 1, 0, sales)));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(
                input("-1", "0", "0", "1", 1, 0, sales)));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(
                input("0", "0", "0", "1", 1, 0, sales.subList(0, 6))));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(
                input("0", "0", "0", "1", 0, 0, sales)));
    }

    private static ReplenishmentCalculator.CalculationInput input(String onHand, String inTransit,
                                                                   String safety, String boxSpec, int moq,
                                                                   int leadTimeDays, List<BigDecimal> sales) {
        return new ReplenishmentCalculator.CalculationInput(decimal(onHand), decimal(inTransit), decimal(safety),
                decimal(boxSpec), moq, leadTimeDays, sales);
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
