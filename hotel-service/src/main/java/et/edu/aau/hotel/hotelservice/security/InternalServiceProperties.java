package et.edu.aau.hotel.hotelservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security.internal")
public record InternalServiceProperties(
        String apiKey
) {
}
