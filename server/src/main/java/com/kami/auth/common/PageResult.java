package com.kami.auth.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

@Data
public class PageResult<T> implements Serializable {
    private long total;
    private long current;
    private long size;
    private List<T> records;

    public static <T> PageResult<T> from(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.setTotal(page.getTotal());
        r.setCurrent(page.getCurrent());
        r.setSize(page.getSize());
        r.setRecords(page.getRecords() == null ? Collections.emptyList() : page.getRecords());
        return r;
    }

    public static <T, R> PageResult<R> from(IPage<T> page, java.util.function.Function<T, R> mapper) {
        PageResult<R> r = new PageResult<>();
        r.setTotal(page.getTotal());
        r.setCurrent(page.getCurrent());
        r.setSize(page.getSize());
        r.setRecords(page.getRecords() == null ? Collections.emptyList() :
                page.getRecords().stream().map(mapper).toList());
        return r;
    }
}
