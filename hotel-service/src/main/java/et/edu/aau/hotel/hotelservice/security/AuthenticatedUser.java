package et.edu.aau.hotel.hotelservice.security;

import java.util.UUID;

public record AuthenticatedUser(
        UUID id,
        String email,
        Role role
) {
}
