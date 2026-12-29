package com.chainfresh.replenish.suggestion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 演示数据启动器：当天尚无建议时，按规则基线补一次，不覆盖已有调整。
 */
@Component
public class SuggestionInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuggestionInitializer.class);
    private final ReplenishmentService replenishmentService;
    private final boolean enabled;

    public SuggestionInitializer(ReplenishmentService replenishmentService,
                                 @Value("${app.demo.auto-generate-suggestions:true}") boolean enabled) {
        this.replenishmentService = replenishmentService;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        LocalDate today = LocalDate.now();
        try {
            ReplenishmentDtos.GenerationResult result = replenishmentService.generate(
                    new ReplenishmentDtos.GenerateRequest(today, null));
            log.info("补货建议自动生成检查完成：{}，新增 {} 条，已存在 {} 条，缺少基础数据 {} 条",
                    today, result.generated(), result.skippedExisting(), result.skippedMissingData());
        } catch (RuntimeException ex) {
            log.warn("自动生成补货建议失败（可能尚未初始化数据库）：{}", ex.getMessage());
        }
    }
}
