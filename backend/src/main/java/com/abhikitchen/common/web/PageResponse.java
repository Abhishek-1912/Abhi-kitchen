package com.abhikitchen.common.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public record PageResponse<T>(List<T> items, int page, int size, long total) {

    private static final int MAX_SIZE = 100;

    public static PageRequest request(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE), sort);
    }

    public static <E, T> PageResponse<T> of(Page<E> page, Function<List<E>, List<T>> map) {
        return new PageResponse<>(map.apply(page.getContent()), page.getNumber(), page.getSize(),
                page.getTotalElements());
    }
}
