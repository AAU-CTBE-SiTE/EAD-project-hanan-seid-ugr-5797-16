package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.config.WebConfig;
import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomResponse;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import et.edu.aau.hotel.hotelservice.exception.GlobalExceptionHandler;
import et.edu.aau.hotel.hotelservice.exception.InvalidRoomStatusTransitionException;
import et.edu.aau.hotel.hotelservice.security.InternalServiceAuthFilter;
import et.edu.aau.hotel.hotelservice.security.JwtAuthenticationFilter;
import et.edu.aau.hotel.hotelservice.security.JwtService;
import et.edu.aau.hotel.hotelservice.security.ProblemDetailSecurityHandlers;
import et.edu.aau.hotel.hotelservice.security.SecurityConfig;
import et.edu.aau.hotel.hotelservice.service.HotelService;
import et.edu.aau.hotel.hotelservice.service.RoomService;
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
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AdminHotelController.class, AdminRoomTypeController.class, AdminRoomController.class})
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
class AdminCatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${security.jwt.secret}")
    private String jwtSecret;

    @MockitoBean
    private HotelService hotelService;
    @MockitoBean
    private RoomTypeService roomTypeService;
    @MockitoBean
    private RoomService roomService;

    private String tokenFor(String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        UUID uid = UUID.randomUUID();
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer("auth-user-service")
                .subject(uid.toString())
                .claim("uid", uid.toString())
                .claim("email", role.toLowerCase() + "@example.com")
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void adminRooms_returns401WithoutToken() throws Exception {
        mockMvc.perform(get("/api/admin/rooms"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void adminRooms_returns403ForUserRole() throws Exception {
        mockMvc.perform(get("/api/admin/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor("USER")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void adminRooms_allowsAdminWithHotelActiveFilter() throws Exception {
        AdminRoomResponse room = new AdminRoomResponse(
                UUID.randomUUID(), UUID.randomUUID(), "Skylight", "Addis", false,
                UUID.randomUUID(), "Deluxe", "101", 1, 2, new BigDecimal("180.00"), "USD",
                "WiFi", RoomStatus.MAINTENANCE, null, "AC repair", Instant.now(), Instant.now());
        when(roomService.listAdminRooms(
                any(), any(), any(), any(), any(), any(), any(), any(), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(room)));

        mockMvc.perform(get("/api/admin/rooms")
                        .param("hotelActive", "false")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].roomNumber").value("101"))
                .andExpect(jsonPath("$.content[0].status").value("MAINTENANCE"))
                .andExpect(jsonPath("$.content[0].hotelActive").value(false));
    }

    @Test
    void updateRoomStatus_returns400WhenAdminRequestsOccupied() throws Exception {
        UUID roomId = UUID.randomUUID();
        when(roomService.updateOperationalStatus(roomId, RoomStatus.OCCUPIED))
                .thenThrow(new IllegalArgumentException(
                        "OCCUPIED status is managed exclusively by the reservation check-in workflow"));

        mockMvc.perform(patch("/api/admin/rooms/{roomId}/status", roomId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "OCCUPIED"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid request"));
    }

    @Test
    void updateRoomStatus_returns409WhenRoomIsOccupied() throws Exception {
        UUID roomId = UUID.randomUUID();
        when(roomService.updateOperationalStatus(roomId, RoomStatus.MAINTENANCE))
                .thenThrow(new InvalidRoomStatusTransitionException("Cannot change status of an occupied room"));

        mockMvc.perform(patch("/api/admin/rooms/{roomId}/status", roomId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "MAINTENANCE"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid room status transition"));
    }
}
