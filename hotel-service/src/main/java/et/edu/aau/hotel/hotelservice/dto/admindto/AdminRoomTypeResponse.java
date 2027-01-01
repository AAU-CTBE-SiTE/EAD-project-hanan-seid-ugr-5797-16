package et.edu.aau.hotel.hotelservice.dto.admindto;

import et.edu.aau.hotel.hotelservice.entity.RoomType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AdminRoomTypeResponse(
        UUID id,
        UUID hotelId,
        String hotelName,
        boolean hotelActive,
        String name,
        String description,
        int capacity,
        BigDecimal basePricePerNight,
        String currency,
        String amenities,
        long roomCount,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminRoomTypeResponse from(RoomType roomType, long roomCount) {
        return new AdminRoomTypeResponse(
                roomType.getId(),
                roomType.getHotel().getId(),
                roomType.getHotel().getName(),
                roomType.getHotel().isActive(),
                roomType.getName(),
                roomType.getDescription(),
                roomType.getCapacity(),
                roomType.getBasePricePerNight(),
                roomType.getCurrency(),
                roomType.getAmenities(),
                roomCount,
                roomType.getCreatedAt(),
                roomType.getUpdatedAt()
        );
    }
}
