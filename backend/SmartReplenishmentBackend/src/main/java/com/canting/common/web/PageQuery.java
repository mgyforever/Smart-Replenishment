package com.canting.common.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 通用分页查询参数：page 从 1 开始，size 默认 20、最大 100。
 */
@Data
public class PageQuery {

    @Min(value = 1, message = "page 最小为 1")
    private long page = 1;

    @Min(value = 1, message = "size 最小为 1")
    @Max(value = 100, message = "size 最大为 100")
    private long size = 20;

    public long offset() {
        return (page - 1) * size;
    }
}
