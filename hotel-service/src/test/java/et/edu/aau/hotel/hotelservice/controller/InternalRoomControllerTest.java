package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.config.WebConfig;
import et.edu.aau.hotel.hotelservice.dto.internaldto.InternalRoomResponse;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import et.edu.aau.hotel.hotelservice.exception.GlobalExceptionHandler;
import et.edu.aau.hotel.hotelservice.security.InternalServiceAuthFilter;
import et.edu.aau.hotel.hotelservice.security.JwtAuthenticationFilter;
import et.edu.aau.hotel.hotelservice.security.JwtService;
import et.edu.aau.hotel.hotelservice.security.ProblemDetailSecurityHandlers;
import et.edu.aau.hotel.hotelservice.security.SecurityConfig;
import et.edu.aau.hotel.hotelservice.service.RoomService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InternalRoomController.class)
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
class InternalRoomControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${security.internal.api-key}")
    private String internalKey;

    @MockitoBean
    private RoomService roomService;

    @Test
    void internalRooms_returns401WithoutInternalKey() throws Exception {
        mockMvc.perform(get("/api/internal/rooms"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void internalRooms_returns401WithWrongInternalKey() throws Exception {
        mockMvc.perform(get("/api/internal/rooms")
                        .header(InternalServiceAuthFilter.HEADER_NAME, "wrong-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void checkIn_succeedsWithValidInternalKey() throws Exception {
        UUID roomId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        InternalRoomResponse resp = new InternalRoomResponse(
                roomId, UUID.randomUUID(), "Skylight", "Addis", true,
                UUID.randomUUID(), "Deluxe", "101", 2, new BigDecimal("180.00"), "USD",
                "WiFi", RoomStatus.OCCUPIED, reservationId, true);
        when(roomService.checkIn(eq(roomId), any())).thenReturn(resp);

        mockMvc.perform(post("/api/internal/rooms/{roomId}/check-in", roomId)
                        .header(InternalServiceAuthFilter.HEADER_NAME, internalKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reservationId": "%s", "idempotencyKey": "K1"}
                                """.formatted(reservationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OCCUPIED"))
                .andExpect(jsonPath("$.currentReservationId").value(reservationId.toString()));
    }
}
