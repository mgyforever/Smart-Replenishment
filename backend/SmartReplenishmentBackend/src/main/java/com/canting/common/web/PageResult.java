package com.canting.common.web;

import lombok.Data;

import java.util.List;

/**
 * 分页响应 data 结构：{ records, total, page, size, pages }，page 从 1 开始。
 */
@Data
public class PageResult<T> {

    private List<T> records;
    private long total;
    private long page;
    private long size;
    private long pages;

    public static <T> PageResult<T> of(List<T> records, long total, long page, long size) {
        PageResult<T> p = new PageResult<>();
        p.setRecords(records);
        p.setTotal(total);
        p.setPage(page);
        p.setSize(size);
        p.setPages(size <= 0 ? 0 : (total + size - 1) / size);
        return p;
    }
}
