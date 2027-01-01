package et.edu.aau.hotel.hotelservice.dto.admindto;

import et.edu.aau.hotel.hotelservice.entity.Hotel;

import java.time.Instant;
import java.util.UUID;

public record AdminHotelResponse(
        UUID id,
        String name,
        String city,
        String country,
        String address,
        String description,
        int starRating,
        String contactEmail,
        String contactPhone,
        boolean active,
        long roomTypeCount,
        long roomCount,
        long availableRoomCount,
        long occupiedRoomCount,
        long maintenanceRoomCount,
        long outOfServiceRoomCount,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminHotelResponse from(Hotel hotel,
                                          long roomTypeCount,
                                          long roomCount,
                                          long availableRoomCount,
                                          long occupiedRoomCount,
                                          long maintenanceRoomCount,
                                          long outOfServiceRoomCount) {
        return new AdminHotelResponse(
                hotel.getId(),
                hotel.getName(),
                hotel.getCity(),
                hotel.getCountry(),
                hotel.getAddress(),
                hotel.getDescription(),
                hotel.getStarRating(),
                hotel.getContactEmail(),
                hotel.getContactPhone(),
                hotel.isActive(),
                roomTypeCount,
                roomCount,
                availableRoomCount,
                occupiedRoomCount,
                maintenanceRoomCount,
                outOfServiceRoomCount,
                hotel.getCreatedAt(),
                hotel.getUpdatedAt()
        );
    }
}
