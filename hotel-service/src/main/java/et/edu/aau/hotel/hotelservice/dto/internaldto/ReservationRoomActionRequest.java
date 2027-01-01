package et.edu.aau.hotel.hotelservice.dto.internaldto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ReservationRoomActionRequest(
        @NotNull(message = "reservationId is required")
        UUID reservationId,

        @NotBlank(message = "idempotencyKey is required")
        @Size(max = 100, message = "idempotencyKey must not exceed 100 characters")
        String idempotencyKey
) {
}
