package com.canting.module.f2.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BacktestServiceTest {

    @Test
    void wmaBeforeUsesLastFourWeeksWeights() {
        LocalDate target = LocalDate.of(2026, 12, 31);
        Map<LocalDate, Double> series = new HashMap<>();
        // 最近一周 10、再往前 20、30、40（每天同值）→ 0.4*10 + 0.3*20 + 0.2*30 + 0.1*40 = 20
        double[] weekVals = {40, 30, 20, 10};
        for (int w = 0; w < 4; w++) {
            for (int i = 0; i < 7; i++) {
                series.put(target.minusDays(7L * (3 - w) + i + 1), weekVals[w]);
            }
        }
        assertEquals(20.0, BacktestService.wmaBefore(series, target), 1e-9);
    }
}
