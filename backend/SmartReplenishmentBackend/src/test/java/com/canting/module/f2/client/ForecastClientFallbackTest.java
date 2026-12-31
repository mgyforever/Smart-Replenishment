package com.canting.module.f2.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.canting.module.f2.dto.AlgoBatchInfo;
import com.canting.module.f2.dto.AlgoEvent;
import com.canting.module.f2.dto.AlgoHistoryPoint;
import com.canting.module.f2.dto.AlgoParam;
import com.canting.module.f2.dto.AlgoSkuInput;
import com.canting.module.f2.dto.AlgoSuggestItem;
import com.canting.module.f2.dto.AlgoSuggestRequest;
import com.canting.module.f2.dto.AlgoSuggestResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Java 降级算法（近 4 周 WMA + z=1.65）单元测试：不发起 HTTP 请求。
 */
class ForecastClientFallbackTest {

    private static final LocalDate SUG_DATE = LocalDate.of(2026, 12, 31);
    private static final LocalDate HIST_END = LocalDate.of(2026, 12, 30);

    private final ForecastClient client = new ForecastClient("http://localhost:8500", "dev-algo-token",
            new ObjectMapper().registerModule(new JavaTimeModule())
                    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));

    private static AlgoSkuInput sku(double qty, List<AlgoEvent> events) {
        List<AlgoHistoryPoint> history = new ArrayList<>();
        for (int i = 0; i < 28; i++) {
            history.add(new AlgoHistoryPoint(HIST_END.minusDays(27 - i), BigDecimal.valueOf(qty)));
        }
        AlgoParam param = new AlgoParam(1, new BigDecimal("0.95"), new BigDecimal("10"), new BigDecimal("2"), 28);
        return new AlgoSkuInput(101L, history, events, param, new BigDecimal("8"), new BigDecimal("10"),
                new AlgoBatchInfo(null, BigDecimal.ZERO), null);
    }

    @Test
    void fallbackWmaConstantSeries() {
        AlgoSuggestResponse resp = client.fallbackSuggest(
                new AlgoSuggestRequest(1L, SUG_DATE, List.of(sku(30.0, List.of()))));
        AlgoSuggestItem it = resp.items().get(0);
        assertEquals(0, new BigDecimal("30.000").compareTo(it.forecastQty()));
        assertEquals(0, new BigDecimal("0").compareTo(it.safetyStock()));
        assertEquals(0, new BigDecimal("30.000").compareTo(it.targetStock()));
        assertEquals(0, new BigDecimal("12.000").compareTo(it.netDemand()));
        assertEquals(0, new BigDecimal("12.000").compareTo(it.suggestQty()));
        assertEquals(0, new BigDecimal("10.000").compareTo(it.suggestMin()));
        assertEquals(0, new BigDecimal("20.000").compareTo(it.suggestMax()));
        assertEquals("中", it.confidence());
        assertEquals("WMA", it.forecastMethod());
        assertTrue(it.constraintNote().contains("已降级"));
    }

    @Test
    void fallbackAppliesEventFactor() {
        List<AlgoEvent> events = List.of(new AlgoEvent(SUG_DATE, "HOLIDAY", new BigDecimal("1.5")));
        AlgoSuggestItem it = client.fallbackSuggest(new AlgoSuggestRequest(1L, SUG_DATE, List.of(sku(30.0, events))))
                .items().get(0);
        assertEquals(0, new BigDecimal("45.000").compareTo(it.forecastQty()));
    }
}
