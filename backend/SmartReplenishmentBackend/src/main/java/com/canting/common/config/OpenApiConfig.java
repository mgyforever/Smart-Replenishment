package com.canting.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * springdoc 分组文档：http://localhost:8080/swagger-ui.html（每模块一组，编码规范 §9.5）。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cantingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Smart-Replenishment API")
                .version("v1")
                .description("连锁餐饮门店订货与库存智能补货系统 · 唯一对外 API（Vue 只调这里）"));
    }

    @Bean
    public GroupedOpenApi f1MasterApi() {
        return GroupedOpenApi.builder().group("f1-master").displayName("F1 主数据与账号")
                .pathsToMatch("/api/v1/auth/**", "/api/v1/master/**").build();
    }

    @Bean
    public GroupedOpenApi f2ReplenishmentApi() {
        return GroupedOpenApi.builder().group("f2-replenishment").displayName("F2 智能补货建议")
                .pathsToMatch("/api/v1/replenishment/**").build();
    }

    @Bean
    public GroupedOpenApi f3OrdersApi() {
        return GroupedOpenApi.builder().group("f3-orders").displayName("F3 订货单与例外审批")
                .pathsToMatch("/api/v1/orders/**").build();
    }

    @Bean
    public GroupedOpenApi f4InventoryApi() {
        return GroupedOpenApi.builder().group("f4-inventory").displayName("F4 收货验收与库存")
                .pathsToMatch("/api/v1/inventory/**").build();
    }

    @Bean
    public GroupedOpenApi f5AlertApi() {
        return GroupedOpenApi.builder().group("f5-alerts").displayName("F5 预警中心")
                .pathsToMatch("/api/v1/alerts/**").build();
    }

    @Bean
    public GroupedOpenApi f6DashboardApi() {
        return GroupedOpenApi.builder().group("f6-dashboard").displayName("F6 指标看板与报表")
                .pathsToMatch("/api/v1/dashboard/**").build();
    }
}
