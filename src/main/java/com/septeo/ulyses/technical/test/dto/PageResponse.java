package com.septeo.ulyses.technical.test.dto;

import java.util.List;

/**
 * Generic paginated response wrapper.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int pageSize,
        long totalElements
) {

    /**
     * Build a paginated response.
     *
     * @param content       the page content
     * @param page          the 1-based page number
     * @param pageSize      the number of items per page
     * @param totalElements the total number of items across all pages
     * @return the page response
     */
    public static <T> PageResponse<T> of(List<T> content, int page, int pageSize, long totalElements) {
        return new PageResponse<>(content, page, pageSize, totalElements);
    }
}
