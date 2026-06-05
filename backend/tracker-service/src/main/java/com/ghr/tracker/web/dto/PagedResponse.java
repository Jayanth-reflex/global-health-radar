package com.ghr.tracker.web.dto;

import java.util.List;

/** Generic pagination envelope for list endpoints. */
public record PagedResponse<T>(List<T> content, int page, int size,
                               long totalElements, int totalPages) {

    public static <T> PagedResponse<T> of(List<T> content, int page, int size,
                                          long totalElements, int totalPages) {
        return new PagedResponse<>(content, page, size, totalElements, totalPages);
    }
}
