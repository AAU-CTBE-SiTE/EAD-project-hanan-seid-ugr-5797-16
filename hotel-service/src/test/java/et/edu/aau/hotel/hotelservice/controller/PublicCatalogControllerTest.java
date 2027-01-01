package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.config.WebConfig;
import et.edu.aau.hotel.hotelservice.dto.publicdto.PublicHotelResponse;
import et.edu.aau.hotel.hotelservice.dto.publicdto.PublicRoomTypeResponse;
import et.edu.aau.hotel.hotelservice.exception.GlobalExceptionHandler;
import et.edu.aau.hotel.hotelservice.security.InternalServiceAuthFilter;
import et.edu.aau.hotel.hotelservice.security.JwtAuthenticationFilter;
import et.edu.aau.hotel.hotelservice.security.JwtService;
import et.edu.aau.hotel.hotelservice.security.ProblemDetailSecurityHandlers;
import et.edu.aau.hotel.hotelservice.security.SecurityConfig;
import et.edu.aau.hotel.hotelservice.service.HotelService;
import et.edu.aau.hotel.hotelservice.service.RoomTypeService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PublicHotelController.class, PublicRoomTypeController.class})
@Import({
        WebConfig.class,
        SecurityConfig.class,
        ProblemDetailSecurityHandlers.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        InternalServiceAuthFilter.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class PublicCatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${security.jwt.secret}")
    private String jwtSecret;

    @MockitoBean
    private HotelService hotelService;

    @MockitoBean
    private RoomTypeService roomTypeService;

    private String signToken(String role, Instant expiresAt) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        UUID uid = UUID.randomUUID();
        return Jwts.builder()
                .issuer("auth-user-service")
                .subject(uid.toString())
                .claim("uid", uid.toString())
                .claim("email", "user@example.com")
                .claim("role", role)
                .issuedAt(java.util.Date.from(Instant.now().minusSeconds(120)))
                .expiration(java.util.Date.from(expiresAt))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void listHotels_allowsPublicAccessWithoutToken() throws Exception {
        UUID hotelId = UUID.randomUUID();
        PublicHotelResponse hotel = new PublicHotelResponse(
                hotelId, "Skylight", "Addis Ababa", "Ethiopia", "Bole", "Great stay", 5, null, null);
        when(hotelService.listPublicHotels(any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(hotel)));

        mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Skylight"))
                .andExpect(jsonPath("$.content[0].active").doesNotExist());
    }

    @Test
    void listRoomTypes_hidesPhysicalRoomDetails() throws Exception {
        PublicRoomTypeResponse rt = new PublicRoomTypeResponse(
                UUID.randomUUID(), UUID.randomUUID(), "Skylight", "Addis Ababa",
                "Deluxe", "King bed", 2, new BigDecimal("180.00"), "USD", "WiFi,AC");
        when(roomTypeService.listPublicRoomTypes(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(rt)));

        mockMvc.perform(get("/api/room-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Deluxe"))
                .andExpect(jsonPath("$.content[0].roomNumber").doesNotExist())
                .andExpect(jsonPath("$.content[0].floor").doesNotExist())
                .andExpect(jsonPath("$.content[0].status").doesNotExist())
                .andExpect(jsonPath("$.content[0].notes").doesNotExist());
    }

    @Test
    void listHotels_rejectsExpiredBearerTokenEvenOnPublicGet() throws Exception {
        String expired = signToken("USER", Instant.now().minusSeconds(10));

        mockMvc.perform(get("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("JWT expired"));
    }

    @Test
    void listHotels_rejectsTamperedBearerTokenOnPublicGet() throws Exception {
        String valid = signToken("USER", Instant.now().plusSeconds(3600));
        String[] parts = valid.split("\\.");
        String tampered = parts[0] + "." + parts[1] + ".tampered";

        mockMvc.perform(get("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid JWT signature"));
    }

    @Test
    void optionsPreflight_isNeverBlockedByJwtAuth() throws Exception {
        mockMvc.perform(options("/api/hotels")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token"))
                .andExpect(status().isOk());
    }
}
