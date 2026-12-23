package edu.sst.volunteershifthub.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.function.Function;

final class PaginationSupport {

    private PaginationSupport() {
    }

    static <T> Page<T> fetchPage(
            Pageable pageable,
            Function<Pageable, Page<T>> query) {

        if (pageable.getOffset() <= Integer.MAX_VALUE) {
            return query.apply(pageable);
        }

        Pageable countPage = PageRequest.of(
                0, 1, pageable.getSort()
        );

        long totalElements = query.apply(countPage)
                .getTotalElements();

        if (pageable.getOffset() >= totalElements) {
            return new PageImpl<>(
                    List.of(),
                    pageable,
                    totalElements
            );
        }

        throw new IllegalStateException(
                "Requested offset exceeds the supported JPA range"
        );
    }
}
