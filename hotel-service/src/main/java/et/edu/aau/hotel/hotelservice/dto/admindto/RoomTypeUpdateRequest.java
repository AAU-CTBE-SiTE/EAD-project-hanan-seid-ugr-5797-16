package et.edu.aau.hotel.hotelservice.dto.admindto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RoomTypeUpdateRequest(
        @NotBlank(message = "Room type name is required")
        @Size(max = 100, message = "Room type name must not exceed 100 characters")
        String name,

        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        Integer capacity,

        @NotNull(message = "Base price per night is required")
        @DecimalMin(value = "0.01", message = "Base price per night must be greater than 0")
        @Digits(integer = 8, fraction = 2, message = "Base price must have at most 8 integer digits and 2 decimal places")
        BigDecimal basePricePerNight,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO-4217 code")
        String currency,

        @Size(max = 1000, message = "Amenities must not exceed 1000 characters")
        String amenities
) {
}
