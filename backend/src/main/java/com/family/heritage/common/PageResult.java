package com.family.heritage.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

import java.util.List;
import java.util.function.Function;

/**
 * 通用分页结果
 */
@Data
public class PageResult<T> {

    private List<T> list;

    /** 分页元信息用 int（计数不是 id，序列化保持数字） */
    private int total;

    private int pageNo;

    private int pageSize;

    public static <T> PageResult<T> of(Page<T> page) {
        PageResult<T> result = new PageResult<>();
        result.setList(page.getRecords());
        result.setTotal((int) page.getTotal());
        result.setPageNo((int) page.getCurrent());
        result.setPageSize((int) page.getSize());
        return result;
    }

    public static <T> PageResult<T> of(List<T> list, long total, long pageNo, long pageSize) {
        PageResult<T> result = new PageResult<>();
        result.setList(list);
        result.setTotal((int) total);
        result.setPageNo((int) pageNo);
        result.setPageSize((int) pageSize);
        return result;
    }

    public <R> PageResult<R> map(Function<T, R> mapper) {
        return PageResult.of(list.stream().map(mapper).toList(), total, pageNo, pageSize);
    }
}
