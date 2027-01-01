package et.edu.aau.hotel.hotelservice.dto.publicdto;

import et.edu.aau.hotel.hotelservice.entity.RoomType;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Customer-facing room-type response. Intentionally omits physical room numbers,
 * floors, internal operational statuses, and staff notes.
 */
public record PublicRoomTypeResponse(
        UUID id,
        UUID hotelId,
        String hotelName,
        String hotelCity,
        String name,
        String description,
        int capacity,
        BigDecimal basePricePerNight,
        String currency,
        String amenities
) {
    public static PublicRoomTypeResponse from(RoomType roomType) {
        return new PublicRoomTypeResponse(
                roomType.getId(),
                roomType.getHotel().getId(),
                roomType.getHotel().getName(),
                roomType.getHotel().getCity(),
                roomType.getName(),
                roomType.getDescription(),
                roomType.getCapacity(),
                roomType.getBasePricePerNight(),
                roomType.getCurrency(),
                roomType.getAmenities()
        );
    }
}
