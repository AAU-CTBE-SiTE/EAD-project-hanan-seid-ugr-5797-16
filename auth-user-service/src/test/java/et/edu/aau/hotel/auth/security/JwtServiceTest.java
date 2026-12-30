package et.edu.aau.hotel.auth.security;

import et.edu.aau.hotel.auth.entity.Role;
import et.edu.aau.hotel.auth.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("unit-test-secret-key-at-least-32-bytes-long!".getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("another-completely-different-32-byte-secret!".getBytes());

    private JwtService createJwtService(String secret, long expirationMs) {
        return new JwtService(new JwtProperties(secret, expirationMs, "auth-user-service"));
    }

    private User createUser(UUID id, String email, Role role) {
        User user = new User("Test User", email, "$2a$10$dummyhash", role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void generateAndValidateToken_returnsExpectedClaims() {
        JwtService jwtService = createJwtService(TEST_SECRET, 3_600_000L);
        UUID userId = UUID.randomUUID();
        User user = createUser(userId, "guest@example.com", Role.USER);

        String token = jwtService.generateToken(user);
        Claims claims = jwtService.parseAndValidate(token);
        AuthenticatedUser parsed = jwtService.extractUser(claims);

        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.getIssuer()).isEqualTo("auth-user-service");
        assertThat(parsed.id()).isEqualTo(userId);
        assertThat(parsed.email()).isEqualTo("guest@example.com");
        assertThat(parsed.role()).isEqualTo(Role.USER);
    }

    @Test
    void parseAndValidate_rejectsExpiredToken() {
        JwtService shortLived = createJwtService(TEST_SECRET, 1L);
        User user = createUser(UUID.randomUUID(), "guest@example.com", Role.USER);
        String token = shortLived.generateToken(user);

        try {
            Thread.sleep(25L);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }

        assertThatThrownBy(() -> shortLived.parseAndValidate(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void parseAndValidate_rejectsTokenSignedWithDifferentKey() {
        JwtService issuer = createJwtService(TEST_SECRET, 3_600_000L);
        JwtService verifier = createJwtService(OTHER_SECRET, 3_600_000L);
        User user = createUser(UUID.randomUUID(), "guest@example.com", Role.USER);

        String token = issuer.generateToken(user);

        assertThatThrownBy(() -> verifier.parseAndValidate(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void parseAndValidate_rejectsTamperedToken() {
        JwtService jwtService = createJwtService(TEST_SECRET, 3_600_000L);
        User user = createUser(UUID.randomUUID(), "guest@example.com", Role.USER);
        String token = jwtService.generateToken(user);

        String[] parts = token.split("\\.");
        String tamperedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"fake\",\"role\":\"ADMIN\"}".getBytes());
        String tampered = parts[0] + "." + tamperedPayload + "." + parts[2];

        assertThatThrownBy(() -> jwtService.parseAndValidate(tampered))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void parseAndValidate_rejectsMalformedToken() {
        JwtService jwtService = createJwtService(TEST_SECRET, 3_600_000L);

        assertThatThrownBy(() -> jwtService.parseAndValidate("not-a-jwt-token"))
                .isInstanceOf(MalformedJwtException.class);
    }

    @Test
    void constructor_rejectsShortSecret() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes());

        assertThatThrownBy(() -> createJwtService(shortSecret, 3_600_000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }
}
