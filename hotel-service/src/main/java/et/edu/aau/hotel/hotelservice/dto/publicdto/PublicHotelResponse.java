package et.edu.aau.hotel.hotelservice.dto.publicdto;

import et.edu.aau.hotel.hotelservice.entity.Hotel;

import java.util.UUID;

/**
 * Customer-facing hotel response. Exposes active catalog details only.
 */
public record PublicHotelResponse(
        UUID id,
        String name,
        String city,
        String country,
        String address,
        String description,
        int starRating,
        String contactEmail,
        String contactPhone
) {
    public static PublicHotelResponse from(Hotel hotel) {
        return new PublicHotelResponse(
                hotel.getId(),
                hotel.getName(),
                hotel.getCity(),
                hotel.getCountry(),
                hotel.getAddress(),
                hotel.getDescription(),
                hotel.getStarRating(),
                hotel.getContactEmail(),
                hotel.getContactPhone()
        );
    }
}
