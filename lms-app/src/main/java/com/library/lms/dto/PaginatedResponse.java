package com.library.lms.dto;

import java.util.List;
import lombok.Builder;

@Builder
public record PaginatedResponse<T>(
        List<T> items,
        int pageNumber,
        int pageSize,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        boolean hasNext,
        boolean hasPrevious) {
}
