package et.edu.aau.hotel.auth.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        String secret,
        long expirationMs,
        String issuer
) {
    public JwtProperties {
        if (expirationMs <= 0) {
            expirationMs = 3_600_000L;
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "auth-user-service";
        }
    }
}
