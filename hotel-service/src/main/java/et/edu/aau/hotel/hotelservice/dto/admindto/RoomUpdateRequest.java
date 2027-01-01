package et.edu.aau.hotel.hotelservice.dto.admindto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RoomUpdateRequest(
        @NotNull(message = "roomTypeId is required")
        UUID roomTypeId,

        @NotBlank(message = "Room number is required")
        @Size(max = 20, message = "Room number must not exceed 20 characters")
        String roomNumber,

        Integer floor,

        @Size(max = 1000, message = "Notes must not exceed 1000 characters")
        String notes
) {
}
