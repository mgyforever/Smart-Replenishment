package com.canting.module.f1.controller;

import com.canting.common.dto.CalendarEventDto;
import com.canting.common.web.Result;
import com.canting.module.f1.dto.CalendarSaveRequest;
import com.canting.module.f1.service.CalendarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** F1 促销/团餐/节假日日历写接口。 */
@RestController
@RequestMapping("/api/v1/master")
@RequiredArgsConstructor
@Validated
@Tag(name = "F1 日历维护", description = "促销/团餐/节假日日历")
public class CalendarController {

    private final CalendarService calendarService;

    @PostMapping("/calendar")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "新增日历事件（ADMIN/PLANNER）")
    public Result<CalendarEventDto> create(@Valid @RequestBody CalendarSaveRequest request) {
        return Result.ok(calendarService.create(request));
    }

    @PutMapping("/calendar/{calendarId}")
    @Operation(summary = "修改日历事件（ADMIN/PLANNER）")
    public Result<CalendarEventDto> update(@PathVariable Long calendarId,
                                           @Valid @RequestBody CalendarSaveRequest request) {
        return Result.ok(calendarService.update(calendarId, request));
    }

    @DeleteMapping("/calendar/{calendarId}")
    @Operation(summary = "删除日历事件（ADMIN/PLANNER）")
    public Result<Void> delete(@PathVariable Long calendarId) {
        calendarService.delete(calendarId);
        return Result.ok();
    }
}
