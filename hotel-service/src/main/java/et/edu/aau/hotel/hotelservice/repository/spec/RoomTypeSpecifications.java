package et.edu.aau.hotel.hotelservice.repository.spec;

import et.edu.aau.hotel.hotelservice.entity.RoomType;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.UUID;

public final class RoomTypeSpecifications {

    private RoomTypeSpecifications() {
    }

    public static Specification<RoomType> filter(UUID hotelId, String city, Integer minCapacity,
                                                 BigDecimal minPrice, BigDecimal maxPrice,
                                                 boolean activeHotelsOnly) {
        return Specification.allOf(
                withHotelFetch(),
                hasHotelId(hotelId),
                hasCity(city),
                hasMinCapacity(minCapacity),
                hasMinPrice(minPrice),
                hasMaxPrice(maxPrice),
                activeHotelsOnly ? hotelIsActive() : null
        );
    }

    private static Specification<RoomType> withHotelFetch() {
        return (root, query, cb) -> {
            if (query != null && !Long.class.equals(query.getResultType())
                    && !long.class.equals(query.getResultType())) {
                root.fetch("hotel", JoinType.INNER);
            }
            return cb.conjunction();
        };
    }

    private static Specification<RoomType> hasHotelId(UUID hotelId) {
        if (hotelId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("hotel").get("id"), hotelId);
    }

    private static Specification<RoomType> hasCity(String city) {
        if (city == null || city.isBlank()) {
            return null;
        }
        String normalized = city.trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("hotel").get("city")), normalized);
    }

    private static Specification<RoomType> hasMinCapacity(Integer minCapacity) {
        if (minCapacity == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("capacity"), minCapacity);
    }

    private static Specification<RoomType> hasMinPrice(BigDecimal minPrice) {
        if (minPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("basePricePerNight"), minPrice);
    }

    private static Specification<RoomType> hasMaxPrice(BigDecimal maxPrice) {
        if (maxPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("basePricePerNight"), maxPrice);
    }

    private static Specification<RoomType> hotelIsActive() {
        return (root, query, cb) -> cb.isTrue(root.get("hotel").get("active"));
    }
}
