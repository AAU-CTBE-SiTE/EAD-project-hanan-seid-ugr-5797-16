package et.edu.aau.hotel.hotelservice.dto.internaldto;

import et.edu.aau.hotel.hotelservice.entity.Room;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Internal service-to-service room snapshot for reservation-service.
 * Not exposed through the API Gateway.
 */
public record InternalRoomResponse(
        UUID id,
        UUID hotelId,
        String hotelName,
        String hotelCity,
        boolean hotelActive,
        UUID roomTypeId,
        String roomTypeName,
        String roomNumber,
        int capacity,
        BigDecimal basePricePerNight,
        String currency,
        String amenities,
        RoomStatus status,
        UUID currentReservationId,
        boolean acceptsFutureBookings
) {
    public static InternalRoomResponse from(Room room) {
        boolean acceptsFutureBookings = room.getHotel().isActive()
                && (room.getStatus() == RoomStatus.AVAILABLE || room.getStatus() == RoomStatus.OCCUPIED);
        return new InternalRoomResponse(
                room.getId(),
                room.getHotel().getId(),
                room.getHotel().getName(),
                room.getHotel().getCity(),
                room.getHotel().isActive(),
                room.getRoomType().getId(),
                room.getRoomType().getName(),
                room.getRoomNumber(),
                room.getRoomType().getCapacity(),
                room.getRoomType().getBasePricePerNight(),
                room.getRoomType().getCurrency(),
                room.getRoomType().getAmenities(),
                room.getStatus(),
                room.getCurrentReservationId(),
                acceptsFutureBookings
        );
    }
}
