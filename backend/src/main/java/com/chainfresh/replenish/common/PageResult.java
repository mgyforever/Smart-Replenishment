package com.chainfresh.replenish.common;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/**
 * 与具体持久层实现解耦的分页结果。
 */
public record PageResult<T>(List<T> records, long total, long page, long size, long pages) {

    public static <T> PageResult<T> of(IPage<?> page, List<T> records) {
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize(), page.getPages());
    }
}
