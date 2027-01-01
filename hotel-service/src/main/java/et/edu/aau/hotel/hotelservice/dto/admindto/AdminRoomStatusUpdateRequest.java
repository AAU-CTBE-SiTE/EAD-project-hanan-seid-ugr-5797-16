package et.edu.aau.hotel.hotelservice.dto.admindto;

import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Ordinary admin status update request.
 * Only AVAILABLE, MAINTENANCE, and OUT_OF_SERVICE are permitted;
 * OCCUPIED is rejected in the service layer because it is owned by
 * the reservation-service check-in/check-out workflow.
 */
public record AdminRoomStatusUpdateRequest(
        @NotNull(message = "status is required")
        RoomStatus status
) {
}
