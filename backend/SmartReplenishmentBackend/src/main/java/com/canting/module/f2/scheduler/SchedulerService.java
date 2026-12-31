package com.canting.module.f2.scheduler;

import com.canting.common.api.MasterQueryApi;
import com.canting.common.dto.StoreDto;
import com.canting.module.f2.dto.RecalculateResponse;
import com.canting.module.f2.service.SuggestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 每日 22:00 生成次日补货建议（编码规范 §4.2，cron = 0 0 22 * * *，Asia/Shanghai）。
 * 遍历全部门店；单店失败只记日志，不影响其他门店。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulerService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final SuggestService suggestService;
    private final MasterQueryApi masterQueryApi;

    @Scheduled(cron = "0 0 22 * * *", zone = "Asia/Shanghai")
    public void generateDaily() {
        LocalDate sugDate = LocalDate.now(ZONE).plusDays(1);
        log.info("定时任务：生成 {} 的补货建议开始", sugDate);
        for (StoreDto store : masterQueryApi.stores()) {
            if (!"ENABLED".equals(store.status())) {
                continue;
            }
            try {
                RecalculateResponse r = suggestService.generate(store.storeId(), sugDate, SuggestService.MODE_SCHEDULED, null);
                log.info("定时生成补货建议成功 storeId={} sugDate={} version={} items={}",
                        store.storeId(), sugDate, r.versionNo(), r.itemCount());
            } catch (Exception e) {
                log.error("定时生成补货建议失败 storeId={} sugDate={}", store.storeId(), sugDate, e);
            }
        }
        log.info("定时任务：生成 {} 的补货建议结束", sugDate);
    }
}
