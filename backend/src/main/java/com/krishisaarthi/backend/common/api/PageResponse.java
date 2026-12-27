package com.krishisaarthi.backend.common.api;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(

        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        boolean hasNext

) {

    public static <S, T> PageResponse<T> from(
            Page<S> source,
            Function<? super S, ? extends T> mapper
    ) {

        Page<T> mapped = source.map(mapper);

        return new PageResponse<>(
                mapped.getContent(),
                mapped.getNumber(),
                mapped.getSize(),
                mapped.getTotalElements(),
                mapped.getTotalPages(),
                mapped.isFirst(),
                mapped.isLast(),
                mapped.hasNext()
        );
    }
}