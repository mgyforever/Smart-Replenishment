package com.canting.module.f1.service;

import com.canting.common.dto.CalendarEventDto;
import com.canting.module.f1.dto.CalendarSaveRequest;

/** 促销/团餐/节假日日历维护（F1 写接口）。 */
public interface CalendarService {

    CalendarEventDto create(CalendarSaveRequest request);

    CalendarEventDto update(Long calendarId, CalendarSaveRequest request);

    void delete(Long calendarId);
}
