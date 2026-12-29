package com.example.boilerplate.common.persistence;

import com.example.boilerplate.exception.BadRequestException;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageRequests {

    private PageRequests() {
    }

    /** Rejects sorting on non-whitelisted properties and adds a stable tie-breaker. */
    public static Pageable sanitize(Pageable pageable, Set<String> allowedSortProperties) {
        for (Sort.Order order : pageable.getSort()) {
            if (!allowedSortProperties.contains(order.getProperty())) {
                throw new BadRequestException("INVALID_SORT",
                        "Unsupported sort property. Allowed: " + String.join(", ", allowedSortProperties.stream().sorted().toList()));
            }
        }
        Sort sort = pageable.getSort().getOrderFor("id") == null
                ? pageable.getSort().and(Sort.by("id"))
                : pageable.getSort();
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
