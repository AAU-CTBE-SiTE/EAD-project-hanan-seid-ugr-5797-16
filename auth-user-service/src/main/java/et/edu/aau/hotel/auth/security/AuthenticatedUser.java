package et.edu.aau.hotel.auth.security;

import et.edu.aau.hotel.auth.entity.Role;

import java.util.UUID;

/**
 * Lightweight immutable principal stored in Spring Security's SecurityContext
 * after a Bearer JWT has been verified.
 */
public record AuthenticatedUser(
        UUID id,
        String email,
        Role role
) {
}
