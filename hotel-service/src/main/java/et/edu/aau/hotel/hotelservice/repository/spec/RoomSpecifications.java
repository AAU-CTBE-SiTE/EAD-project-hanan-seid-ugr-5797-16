package et.edu.aau.hotel.hotelservice.repository.spec;

import et.edu.aau.hotel.hotelservice.entity.Room;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class RoomSpecifications {

    private RoomSpecifications() {
    }

    public static Specification<Room> adminFilter(UUID hotelId, UUID roomTypeId, String city,
                                                  RoomStatus status, Integer floor, Integer minCapacity,
                                                  BigDecimal minPrice, BigDecimal maxPrice, Boolean hotelActive) {
        return Specification.allOf(
                hasHotelId(hotelId),
                hasRoomTypeId(roomTypeId),
                hasCity(city),
                hasStatus(status),
                hasFloor(floor),
                hasMinCapacity(minCapacity),
                hasMinPrice(minPrice),
                hasMaxPrice(maxPrice),
                hasHotelActive(hotelActive)
        );
    }

    public static Specification<Room> internalFilter(UUID hotelId, UUID roomTypeId, String city,
                                                     Integer minCapacity, BigDecimal minPrice,
                                                     BigDecimal maxPrice, boolean bookableForFutureDates) {
        return Specification.allOf(
                hasHotelId(hotelId),
                hasRoomTypeId(roomTypeId),
                hasCity(city),
                hasMinCapacity(minCapacity),
                hasMinPrice(minPrice),
                hasMaxPrice(maxPrice),
                bookableForFutureDates ? hasHotelActive(true) : null,
                bookableForFutureDates ? statusIn(List.of(RoomStatus.AVAILABLE, RoomStatus.OCCUPIED)) : null
        );
    }

    private static Specification<Room> hasHotelId(UUID hotelId) {
        if (hotelId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("hotel").get("id"), hotelId);
    }

    private static Specification<Room> hasRoomTypeId(UUID roomTypeId) {
        if (roomTypeId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("roomType").get("id"), roomTypeId);
    }

    private static Specification<Room> hasCity(String city) {
        if (city == null || city.isBlank()) {
            return null;
        }
        String normalized = city.trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("hotel").get("city")), normalized);
    }

    private static Specification<Room> hasStatus(RoomStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    private static Specification<Room> statusIn(List<RoomStatus> statuses) {
        return (root, query, cb) -> root.get("status").in(statuses);
    }

    private static Specification<Room> hasFloor(Integer floor) {
        if (floor == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("floor"), floor);
    }

    private static Specification<Room> hasMinCapacity(Integer minCapacity) {
        if (minCapacity == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("roomType").get("capacity"), minCapacity);
    }

    private static Specification<Room> hasMinPrice(BigDecimal minPrice) {
        if (minPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("roomType").get("basePricePerNight"), minPrice);
    }

    private static Specification<Room> hasMaxPrice(BigDecimal maxPrice) {
        if (maxPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("roomType").get("basePricePerNight"), maxPrice);
    }

    private static Specification<Room> hasHotelActive(Boolean hotelActive) {
        if (hotelActive == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("hotel").get("active"), hotelActive);
    }
}
