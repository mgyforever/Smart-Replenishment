package com.canting.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 调 FastAPI 的 RestClient（统一带 X-Algo-Token；默认连接 1s / 读 3s，F2 可在调用处调整）。
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient algoRestClient(@Value("${app.algo.base-url}") String baseUrl,
                                     @Value("${app.algo.token}") String token) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(3000);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Algo-Token", token)
                .requestFactory(factory)
                .build();
    }
}
