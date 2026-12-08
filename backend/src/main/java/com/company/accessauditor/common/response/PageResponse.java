package com.company.accessauditor.common.response;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Stable JSON representation of a page, independent of Spring Data's internal page serialization.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
