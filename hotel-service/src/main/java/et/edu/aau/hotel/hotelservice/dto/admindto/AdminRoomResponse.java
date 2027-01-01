package et.edu.aau.hotel.hotelservice.dto.admindto;

import et.edu.aau.hotel.hotelservice.entity.Room;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AdminRoomResponse(
        UUID id,
        UUID hotelId,
        String hotelName,
        String hotelCity,
        boolean hotelActive,
        UUID roomTypeId,
        String roomTypeName,
        String roomNumber,
        Integer floor,
        int capacity,
        BigDecimal basePricePerNight,
        String currency,
        String amenities,
        RoomStatus status,
        UUID currentReservationId,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminRoomResponse from(Room room) {
        return new AdminRoomResponse(
                room.getId(),
                room.getHotel().getId(),
                room.getHotel().getName(),
                room.getHotel().getCity(),
                room.getHotel().isActive(),
                room.getRoomType().getId(),
                room.getRoomType().getName(),
                room.getRoomNumber(),
                room.getFloor(),
                room.getRoomType().getCapacity(),
                room.getRoomType().getBasePricePerNight(),
                room.getRoomType().getCurrency(),
                room.getRoomType().getAmenities(),
                room.getStatus(),
                room.getCurrentReservationId(),
                room.getNotes(),
                room.getCreatedAt(),
                room.getUpdatedAt()
        );
    }
}
