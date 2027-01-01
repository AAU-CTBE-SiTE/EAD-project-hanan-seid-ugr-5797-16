package et.edu.aau.hotel.hotelservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        String secret,
        String issuer
) {
    public JwtProperties {
        if (issuer == null || issuer.isBlank()) {
            issuer = "auth-user-service";
        }
    }
}
