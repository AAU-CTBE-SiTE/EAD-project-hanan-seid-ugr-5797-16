package et.edu.aau.hotel.hotelservice.dto.admindto;

import jakarta.validation.constraints.NotNull;

public record HotelActiveUpdateRequest(
        @NotNull(message = "active is required")
        Boolean active
) {
}
