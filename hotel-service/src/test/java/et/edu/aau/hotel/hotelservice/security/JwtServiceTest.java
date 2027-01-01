package et.edu.aau.hotel.hotelservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("unit-test-secret-key-at-least-32-bytes-long!".getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("another-completely-different-32-byte-secret!".getBytes());

    private String signToken(String secret, String issuer, UUID uid, String email, String role,
                             Instant issuedAt, Instant expiresAt) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        return Jwts.builder()
                .issuer(issuer)
                .subject(uid.toString())
                .claim("uid", uid.toString())
                .claim("email", email)
                .claim("role", role)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void parseAndValidate_acceptsValidTokenFromAuthUserService() {
        JwtService service = new JwtService(new JwtProperties(TEST_SECRET, "auth-user-service"));
        UUID uid = UUID.randomUUID();
        Instant now = Instant.now();
        String token = signToken(TEST_SECRET, "auth-user-service", uid, "admin@example.com", "ADMIN",
                now, now.plusSeconds(3600));

        Claims claims = service.parseAndValidate(token);
        AuthenticatedUser user = service.extractUser(claims);

        assertThat(user.id()).isEqualTo(uid);
        assertThat(user.email()).isEqualTo("admin@example.com");
        assertThat(user.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void parseAndValidate_rejectsExpiredToken() {
        JwtService service = new JwtService(new JwtProperties(TEST_SECRET, "auth-user-service"));
        Instant past = Instant.now().minusSeconds(60);
        String token = signToken(TEST_SECRET, "auth-user-service", UUID.randomUUID(), "u@example.com", "USER",
                past.minusSeconds(60), past);

        assertThatThrownBy(() -> service.parseAndValidate(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void parseAndValidate_rejectsWrongKeySignature() {
        JwtService service = new JwtService(new JwtProperties(TEST_SECRET, "auth-user-service"));
        Instant now = Instant.now();
        String token = signToken(OTHER_SECRET, "auth-user-service", UUID.randomUUID(), "u@example.com", "USER",
                now, now.plusSeconds(3600));

        assertThatThrownBy(() -> service.parseAndValidate(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void parseAndValidate_rejectsTamperedPayload() {
        JwtService service = new JwtService(new JwtProperties(TEST_SECRET, "auth-user-service"));
        Instant now = Instant.now();
        String token = signToken(TEST_SECRET, "auth-user-service", UUID.randomUUID(), "u@example.com", "USER",
                now, now.plusSeconds(3600));
        String[] parts = token.split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"role\":\"ADMIN\"}".getBytes());

        assertThatThrownBy(() -> service.parseAndValidate(parts[0] + "." + forgedPayload + "." + parts[2]))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void parseAndValidate_rejectsMalformedToken() {
        JwtService service = new JwtService(new JwtProperties(TEST_SECRET, "auth-user-service"));

        assertThatThrownBy(() -> service.parseAndValidate("not-a-jwt"))
                .isInstanceOf(MalformedJwtException.class);
    }

    @Test
    void constructor_rejectsShortSecret() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes());

        assertThatThrownBy(() -> new JwtService(new JwtProperties(shortSecret, "auth-user-service")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }
}
