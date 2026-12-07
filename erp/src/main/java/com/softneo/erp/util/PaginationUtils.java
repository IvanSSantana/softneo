package com.softneo.erp.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PaginationUtils {

    private PaginationUtils() {
    }

    public static Pageable withStableSort(Pageable pageable) {
        if (pageable.isUnpaged()) {
            return pageable;
        }

        Sort sort = pageable.getSort();

        if (sort.isUnsorted()) {
            sort = Sort.by(Sort.Direction.ASC, "id");
        } else if (sort.getOrderFor("id") == null) {
            Sort.Direction direction = sort.iterator().next().getDirection();
            sort = sort.and(Sort.by(direction, "id"));
        }

        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                sort
        );
    }
}
