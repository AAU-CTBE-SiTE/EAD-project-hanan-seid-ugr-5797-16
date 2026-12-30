package et.edu.aau.hotel.auth.dto;

import et.edu.aau.hotel.auth.entity.Role;
import et.edu.aau.hotel.auth.entity.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Public user representation. Never exposes passwordHash.
 */
public record UserResponse(
        UUID id,
        String fullName,
        String email,
        Role role,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
