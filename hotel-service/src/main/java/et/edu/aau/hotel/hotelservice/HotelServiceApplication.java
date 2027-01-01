package et.edu.aau.hotel.hotelservice;

import et.edu.aau.hotel.hotelservice.security.InternalServiceProperties;
import et.edu.aau.hotel.hotelservice.security.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication(exclude = {
    org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class
})
@EnableConfigurationProperties({JwtProperties.class, InternalServiceProperties.class})
public class HotelServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(HotelServiceApplication.class, args);
    }
}
