package com.canting.module.f2.client;

import com.canting.module.f2.dto.AlgoBacktestRequest;
import com.canting.module.f2.dto.AlgoBacktestResponse;
import com.canting.module.f2.dto.AlgoBatchInfo;
import com.canting.module.f2.dto.AlgoEvent;
import com.canting.module.f2.dto.AlgoHistoryPoint;
import com.canting.module.f2.dto.AlgoParam;
import com.canting.module.f2.dto.AlgoSkuInput;
import com.canting.module.f2.dto.AlgoSuggestItem;
import com.canting.module.f2.dto.AlgoSuggestRequest;
import com.canting.module.f2.dto.AlgoSuggestResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * F2 调 FastAPI 算法的 RestClient 封装（编码规范 §4.5 / §5.5）：
 * - /suggest：连接 1s、读 8s，失败重试 1 次；仍失败由调用方改用 {@link #fallbackSuggest}（Java 降级）。
 * - /backtest：连接 1s、读 3s，失败重试 1 次；仍失败抛异常（回测返回 503）。
 * - 降级算法：近 4 周加权移动平均（0.4/0.3/0.2/0.1）+ 固定 z=1.65，algoDegraded=true，note 追加“算法服务不可用，已降级”。
 */
@Slf4j
@Component
public class ForecastClient {

    public static final String MODEL_VERSION = "v1.0";
    public static final String DEGRADED_NOTE = "算法服务不可用，已降级";
    private static final int WINDOW_DAYS = 56;
    private static final double Z_FALLBACK = 1.65;

    private final RestClient suggestClient;
    private final RestClient backtestClient;

    public ForecastClient(@Value("${app.algo.base-url}") String baseUrl,
                          @Value("${app.algo.token}") String token,
                          ObjectMapper objectMapper) {
        this.suggestClient = build(baseUrl, token, 8000, objectMapper);
        this.backtestClient = build(baseUrl, token, 3000, objectMapper);
    }

    /**
     * RestClient 用 Spring 的 ObjectMapper 序列化 JSON：LocalDate 写成 "2026-12-31" 字符串
     * （不能用 RestClient 默认 ObjectMapper，否则 LocalDate 会写成 [2026,12,31] 数组，FastAPI 422）。
     */
    private static RestClient build(String baseUrl, String token, int readTimeoutMs, ObjectMapper objectMapper) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(readTimeoutMs);
        MappingJackson2HttpMessageConverter json = new MappingJackson2HttpMessageConverter(objectMapper);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Algo-Token", token)
                .requestFactory(factory)
                .messageConverters(converters -> {
                    converters.clear();
                    converters.add(json);
                })
                .build();
    }

    /** 调 /algo/v1/replenishment/suggest（读 8s，重试 1 次）；两次都失败抛最后一次异常。 */
    public AlgoSuggestResponse suggest(AlgoSuggestRequest request) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                AlgoSuggestResponse resp = suggestClient.post()
                        .uri("/algo/v1/replenishment/suggest")
                        .body(request)
                        .retrieve()
                        .body(AlgoSuggestResponse.class);
                if (resp == null || resp.items() == null) {
                    throw new IllegalStateException("算法服务返回空结果");
                }
                return resp;
            } catch (RuntimeException e) {
                last = e;
                log.warn("调用补货算法失败（第 {} 次）：{}", attempt, e.getMessage());
            }
        }
        throw last == null ? new IllegalStateException("调用补货算法失败") : last;
    }

    /** 调 /algo/v1/replenishment/backtest（读 3s，重试 1 次）；两次都失败抛最后一次异常。 */
    public AlgoBacktestResponse backtest(AlgoBacktestRequest request) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                AlgoBacktestResponse resp = backtestClient.post()
                        .uri("/algo/v1/replenishment/backtest")
                        .body(request)
                        .retrieve()
                        .body(AlgoBacktestResponse.class);
                if (resp == null || resp.items() == null) {
                    throw new IllegalStateException("算法服务返回空结果");
                }
                return resp;
            } catch (RuntimeException e) {
                last = e;
                log.warn("调用回测算法失败（第 {} 次）：{}", attempt, e.getMessage());
            }
        }
        throw last == null ? new IllegalStateException("调用回测算法失败") : last;
    }

    // ================================================================== Java 降级算法
    /**
     * 降级计算（编码规范 §4.5）：近 4 周 WMA + z=1.65，按同一套 S/QD/Q/区间/效期封顶公式出结果。
     */
    public AlgoSuggestResponse fallbackSuggest(AlgoSuggestRequest request) {
        List<AlgoSuggestItem> items = new ArrayList<>();
        for (AlgoSkuInput sku : request.skus()) {
            items.add(fallbackItem(sku, request.sugDate()));
        }
        return new AlgoSuggestResponse(items);
    }

    /** 降级算法的单 SKU 计算（包内可见，便于单测）。 */
    AlgoSuggestItem fallbackItem(AlgoSkuInput sku, LocalDate sugDate) {
        AlgoParam p = sku.param();
        double[] series = buildSeries(sku.history(), sugDate);
        int validWeeks = validWeeks(series);
        double y = wma(series) * eventFactor(sku.events(), sugDate);
        double lo = 0.75 * y;
        double hi = 1.25 * y;
        double sigma = stdev(last28(series));
        double z = Z_FALLBACK;
        int L = p.leadTimeDays() == null ? 1 : p.leadTimeDays();
        double ss = L > 0 ? Math.ceil(z * sigma * Math.sqrt(L) - 1e-9) : 0.0;
        double available = nz(sku.availableQty());
        double inTransit = nz(sku.inTransitQty());
        double carton = nz(p.cartonQty()) <= 0 ? 1.0 : nz(p.cartonQty());
        double moq = nz(p.moq());

        double excess = 0.0;
        StringBuilder note = new StringBuilder(DEGRADED_NOTE);
        AlgoBatchInfo bi = sku.batchInfo();
        if (bi != null && bi.earliestExpiryDate() != null && nz(bi.earliestBatchQty()) > 0) {
            long r = Math.max(ChronoUnit.DAYS.between(sugDate, bi.earliestExpiryDate()), 0);
            excess = Math.max(0.0, nz(bi.earliestBatchQty()) - r * y);
            if (excess > 0) {
                note.append("；效期封顶扣减 ").append(fmt(excess));
            }
        }
        double[] out = pack(y, lo, hi, ss, L, available, inTransit, carton, moq, excess);
        if (out[3] <= 0) {
            note.append("；库存可覆盖到下次订货");
        }
        String confidence = validWeeks >= 8 ? "高" : (validWeeks >= 4 ? "中" : "低");
        return new AlgoSuggestItem(
                sku.skuId(), bd(y), bd(lo), bd(hi), "WMA", bd(ss), bd(out[0]), bd(out[3]), bd(out[4]),
                bd(out[5]), bd(out[6]), confidence, truncate(note.toString(), 200), bd(sigma), validWeeks);
    }

    private static double[] pack(double y, double lo, double hi, double ss, int lead, double available,
                                 double inTransit, double carton, double moq, double excess) {
        double target = Math.ceil(y * lead + ss - 1e-9);
        double net = Math.max(0.0, target - available - inTransit);
        double q = qtyOf(y, ss, lead, available, inTransit, carton, moq, excess);
        double qMin = qtyOf(lo, ss, lead, available, inTransit, carton, moq, excess);
        double qMax = qtyOf(hi, ss, lead, available, inTransit, carton, moq, excess);
        return new double[]{target, 0, 0, net, q, qMin, qMax};
    }

    private static double qtyOf(double v, double ss, int lead, double available, double inTransit,
                                double carton, double moq, double excess) {
        double target = Math.ceil(v * lead + ss - 1e-9);
        double net = Math.max(0.0, target - available - inTransit);
        if (net <= 0) {
            return 0.0;
        }
        double q = Math.ceil(net / carton - 1e-9) * carton;
        q = Math.max(q, moq);
        return Math.max(0.0, q - excess);
    }

    private static double[] buildSeries(List<AlgoHistoryPoint> history, LocalDate sugDate) {
        double[] series = new double[WINDOW_DAYS];
        if (history == null) {
            return series;
        }
        LocalDate start = sugDate.minusDays(WINDOW_DAYS);
        for (AlgoHistoryPoint h : history) {
            if (h == null || h.date() == null || h.qty() == null) {
                continue;
            }
            long idx = ChronoUnit.DAYS.between(start, h.date());
            if (idx >= 0 && idx < WINDOW_DAYS) {
                series[(int) idx] = Math.max(0.0, h.qty().doubleValue());
            }
        }
        return series;
    }

    private static int validWeeks(double[] series) {
        int count = 0;
        for (int w = 0; w < WINDOW_DAYS / 7; w++) {
            double sum = 0;
            for (int i = w * 7; i < w * 7 + 7; i++) {
                sum += series[i];
            }
            if (sum > 0) {
                count++;
            }
        }
        return count;
    }

    private static double wma(double[] series) {
        double[] weeks = new double[4];
        for (int k = 0; k < 4; k++) {
            int end = WINDOW_DAYS - 7 * k;
            double sum = 0;
            for (int i = end - 7; i < end; i++) {
                sum += series[i];
            }
            weeks[k] = sum / 7.0;
        }
        return 0.4 * weeks[0] + 0.3 * weeks[1] + 0.2 * weeks[2] + 0.1 * weeks[3];
    }

    private static List<Double> last28(double[] series) {
        List<Double> out = new ArrayList<>();
        for (int i = WINDOW_DAYS - 28; i < WINDOW_DAYS; i++) {
            out.add(series[i]);
        }
        return out;
    }

    private static double stdev(List<Double> values) {
        if (values == null || values.size() < 2) {
            return 0.0;
        }
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double sum = 0;
        for (double v : values) {
            sum += (v - mean) * (v - mean);
        }
        return Math.sqrt(sum / (values.size() - 1));
    }

    private static double eventFactor(List<AlgoEvent> events, LocalDate sugDate) {
        double ev = 1.0;
        if (events == null) {
            return ev;
        }
        for (AlgoEvent e : events) {
            if (e != null && sugDate.equals(e.date()) && e.upliftFactor() != null) {
                ev *= e.upliftFactor().doubleValue();
            }
        }
        return ev;
    }

    private static double nz(BigDecimal v) {
        return v == null ? 0.0 : v.doubleValue();
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(3, RoundingMode.HALF_UP);
    }

    private static String fmt(double v) {
        return BigDecimal.valueOf(v).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
