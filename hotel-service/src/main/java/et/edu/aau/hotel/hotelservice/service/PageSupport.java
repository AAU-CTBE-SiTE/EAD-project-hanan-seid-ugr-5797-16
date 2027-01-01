package et.edu.aau.hotel.hotelservice.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.Set;

public final class PageSupport {

    public static final int MAX_PAGE_SIZE = 100;

    private PageSupport() {
    }

    public static Pageable validateAndCap(Pageable pageable, Set<String> allowedSortFields, Sort defaultSort) {
        if (pageable.getPageNumber() < 0) {
            throw new IllegalArgumentException("page must be greater than or equal to 0");
        }
        if (pageable.getPageSize() < 1) {
            throw new IllegalArgumentException("size must be greater than or equal to 1");
        }
        int cappedSize = Math.min(pageable.getPageSize(), MAX_PAGE_SIZE);

        Sort sort = pageable.getSort();
        if (sort.isUnsorted()) {
            sort = defaultSort;
        } else {
            for (Sort.Order order : sort) {
                if (!allowedSortFields.contains(order.getProperty())) {
                    throw new IllegalArgumentException(
                            "Unsupported sort field '" + order.getProperty() + "'. Allowed: " + allowedSortFields);
                }
            }
        }
        return PageRequest.of(pageable.getPageNumber(), cappedSize, sort);
    }

    public static void validateRangeFilters(Integer minCapacity, BigDecimal minPrice, BigDecimal maxPrice) {
        if (minCapacity != null && minCapacity < 1) {
            throw new IllegalArgumentException("minCapacity must be at least 1");
        }
        if (minPrice != null && minPrice.signum() < 0) {
            throw new IllegalArgumentException("minPrice must not be negative");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new IllegalArgumentException("maxPrice must not be negative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("minPrice must be less than or equal to maxPrice");
        }
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
