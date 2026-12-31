package com.canting.module.f1.service;

import com.canting.common.dto.CalendarEventDto;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.common.security.CurrentUser;
import com.canting.common.security.CurrentUserHolder;
import com.canting.module.f1.dto.CalendarSaveRequest;
import com.canting.module.f1.entity.PromoCalendar;
import com.canting.module.f1.entity.Store;
import com.canting.module.f1.mapper.PromoCalendarMapper;
import com.canting.module.f1.mapper.StoreMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

/** 日历维护实现。 */
@Service
@RequiredArgsConstructor
public class CalendarServiceImpl implements CalendarService {

    private static final Set<String> EVENT_TYPES = Set.of("PROMO", "GROUP_MEAL", "HOLIDAY");

    private final PromoCalendarMapper promoCalendarMapper;
    private final StoreMapper storeMapper;

    @Override
    @Transactional
    public CalendarEventDto create(CalendarSaveRequest request) {
        DataScope.requireMasterWrite();
        validate(request);
        PromoCalendar row = new PromoCalendar();
        apply(row, request);
        CurrentUser user = CurrentUserHolder.get();
        row.setCreatedBy(user.userId());
        promoCalendarMapper.insert(row);
        return toDto(row);
    }

    @Override
    @Transactional
    public CalendarEventDto update(Long calendarId, CalendarSaveRequest request) {
        DataScope.requireMasterWrite();
        PromoCalendar row = promoCalendarMapper.selectById(calendarId);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "日历事件不存在");
        }
        validate(request);
        apply(row, request);
        promoCalendarMapper.updateById(row);
        return toDto(row);
    }

    @Override
    @Transactional
    public void delete(Long calendarId) {
        DataScope.requireMasterWrite();
        PromoCalendar row = promoCalendarMapper.selectById(calendarId);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "日历事件不存在");
        }
        promoCalendarMapper.deleteById(calendarId);
    }

    private void validate(CalendarSaveRequest request) {
        Store store = storeMapper.selectById(request.storeId());
        if (store == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在");
        }
        if (!"ENABLED".equals(store.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE, "门店已停用，不能维护日历");
        }
        if (!EVENT_TYPES.contains(request.eventType())) {
            throw new BizException(ErrorCode.BIZ_RULE, "事件类型只能是 PROMO/GROUP_MEAL/HOLIDAY");
        }
        if (request.upliftFactor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.BIZ_RULE, "销量提升系数必须大于 0");
        }
    }

    private static void apply(PromoCalendar row, CalendarSaveRequest request) {
        row.setStoreId(request.storeId());
        row.setEventDate(request.eventDate());
        row.setEventType(request.eventType());
        row.setEventName(request.eventName());
        row.setUpliftFactor(request.upliftFactor());
        row.setNote(request.note());
    }

    private static CalendarEventDto toDto(PromoCalendar c) {
        return new CalendarEventDto(c.getCalendarId(), c.getStoreId(), c.getEventDate(), c.getEventType(),
                c.getEventName(), c.getUpliftFactor(), c.getNote());
    }
}
