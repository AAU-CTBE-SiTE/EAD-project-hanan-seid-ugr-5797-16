package et.edu.aau.hotel.auth.security;

import et.edu.aau.hotel.auth.entity.Role;
import et.edu.aau.hotel.auth.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;
    private final String issuer;

    public JwtService(JwtProperties properties) {
        if (properties.secret() == null || properties.secret().isBlank()) {
            throw new IllegalStateException(
                    "security.jwt.secret (JWT_SECRET env var) must be configured with a Base64-encoded 256-bit key");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(properties.secret());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("security.jwt.secret must be valid Base64", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "security.jwt.secret must decode to at least 32 bytes (256 bits) for HS256");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = properties.expirationMs();
        this.issuer = properties.issuer();
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(expirationMs);

        return Jwts.builder()
                .issuer(issuer)
                .subject(user.getId().toString())
                .claim("uid", user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public AuthenticatedUser extractUser(Claims claims) {
        String uid = claims.get("uid", String.class);
        String email = claims.get("email", String.class);
        String roleName = claims.get("role", String.class);

        if (uid == null || email == null || roleName == null) {
            throw new JwtException("Required JWT claims are missing");
        }
        try {
            return new AuthenticatedUser(UUID.fromString(uid), email, Role.valueOf(roleName));
        } catch (IllegalArgumentException ex) {
            throw new JwtException("JWT contains invalid claim values", ex);
        }
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000L;
    }
}
