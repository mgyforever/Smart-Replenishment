package com.canting.module.f2.service;

import com.canting.common.api.MasterQueryApi;
import com.canting.common.dto.SkuDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.module.f2.dto.ParamResponse;
import com.canting.module.f2.dto.ParamUpdateRequest;
import com.canting.module.f2.entity.ReplenishmentParam;
import com.canting.common.security.CurrentUser;
import com.canting.module.f2.mapper.ReplenishmentParamMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParamServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Mock
    private ReplenishmentParamMapper paramMapper;
    @Mock
    private MasterQueryApi masterQueryApi;

    private ParamService service;

    @BeforeEach
    void setUp() {
        service = new ParamService(paramMapper, masterQueryApi);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new CurrentUser(3L, "PLANNER", java.util.List.of(1L, 2L), java.util.List.of("R01")), null, java.util.List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private ReplenishmentParam old() {
        ReplenishmentParam p = new ReplenishmentParam();
        p.setParamId(3001L);
        p.setStoreId(1L);
        p.setSkuId(101L);
        p.setLeadTimeDays(1);
        p.setServiceLevel(new BigDecimal("0.9500"));
        p.setMoq(new BigDecimal("10.000"));
        p.setCartonQty(new BigDecimal("2.000"));
        p.setAvgWindowDays(28);
        p.setEffectiveDate(LocalDate.of(2026, 12, 1));
        p.setIsActive(true);
        return p;
    }

    private ParamUpdateRequest req(String sl, int lead, String moq, String carton, int win, LocalDate eff) {
        return new ParamUpdateRequest(new BigDecimal(sl), lead, new BigDecimal(moq), new BigDecimal(carton), win, eff);
    }

    @Test
    void moqMustBeMultipleOfCarton() {
        when(paramMapper.selectById(3001L)).thenReturn(old());
        BizException ex = assertThrows(BizException.class, () ->
                service.update(3001L, req("0.95", 1, "11", "2", 28, LocalDate.now(ZONE).plusDays(1)), 3L));
        assertEquals(ErrorCode.BIZ_RULE, ex.getErrorCode());
        verify(paramMapper, never()).insert(any(ReplenishmentParam.class));
    }

    @Test
    void serviceLevelOutOfRange() {
        when(paramMapper.selectById(3001L)).thenReturn(old());
        BizException ex = assertThrows(BizException.class, () ->
                service.update(3001L, req("0.79", 1, "10", "2", 28, LocalDate.now(ZONE).plusDays(1)), 3L));
        assertEquals(ErrorCode.BIZ_RULE, ex.getErrorCode());
    }

    @Test
    void effectiveDateCannotBeBeforeToday() {
        when(paramMapper.selectById(3001L)).thenReturn(old());
        BizException ex = assertThrows(BizException.class, () ->
                service.update(3001L, req("0.95", 1, "10", "2", 28, LocalDate.now(ZONE).minusDays(1)), 3L));
        assertEquals(ErrorCode.BIZ_RULE, ex.getErrorCode());
    }

    @Test
    void updateCreatesNewVersionRow() {
        when(paramMapper.selectById(3001L)).thenReturn(old());
        when(paramMapper.selectOne(any())).thenReturn(null);
        when(masterQueryApi.sku(101L)).thenReturn(new SkuDto(101L, "SKU101", "西兰花", "VEG", "kg", 5, 1L, "供应商",
                "ENABLED", new BigDecimal("8.5"), java.util.List.of()));

        LocalDate eff = LocalDate.now(ZONE).plusDays(1);
        ParamResponse resp = service.update(3001L, req("0.96", 1, "10", "2", 28, eff), 3L);

        ArgumentCaptor<ReplenishmentParam> captor = ArgumentCaptor.forClass(ReplenishmentParam.class);
        verify(paramMapper).insert(captor.capture());
        ReplenishmentParam inserted = captor.getValue();
        assertEquals(1L, inserted.getStoreId());
        assertEquals(101L, inserted.getSkuId());
        assertEquals(0, new BigDecimal("0.96").compareTo(inserted.getServiceLevel()));
        assertEquals(eff, inserted.getEffectiveDate());
        assertEquals(3L, inserted.getUpdatedBy());
        assertEquals(3001L, resp.versionOf());
        assertEquals("西兰花", resp.skuName());
        verify(paramMapper, never()).updateById(any(ReplenishmentParam.class));
    }
}
