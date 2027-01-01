package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.dto.internaldto.InternalRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.internaldto.ReservationRoomActionRequest;
import et.edu.aau.hotel.hotelservice.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Service-to-service endpoints for reservation-service.
 * Intentionally NOT routed through the API Gateway and protected by
 * X-Internal-Service-Key (ROLE_INTERNAL_SERVICE).
 */
@RestController
@RequestMapping("/api/internal/rooms")
@PreAuthorize("hasRole('INTERNAL_SERVICE')")
public class InternalRoomController {

    private final RoomService roomService;

    public InternalRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public ResponseEntity<List<InternalRoomResponse>> listRooms(
            @RequestParam(required = false) UUID hotelId,
            @RequestParam(required = false) UUID roomTypeId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean bookableForFutureDates) {
        return ResponseEntity.ok(roomService.listInternalRooms(
                hotelId, roomTypeId, city, minCapacity, minPrice, maxPrice, bookableForFutureDates));
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<InternalRoomResponse> getRoom(@PathVariable UUID roomId) {
        return ResponseEntity.ok(roomService.getInternalRoom(roomId));
    }

    @PostMapping("/{roomId}/check-in")
    public ResponseEntity<InternalRoomResponse> checkIn(
            @PathVariable UUID roomId,
            @Valid @RequestBody ReservationRoomActionRequest request) {
        return ResponseEntity.ok(roomService.checkIn(roomId, request));
    }

    @PostMapping("/{roomId}/release-check-in")
    public ResponseEntity<InternalRoomResponse> releaseCheckIn(
            @PathVariable UUID roomId,
            @Valid @RequestBody ReservationRoomActionRequest request) {
        return ResponseEntity.ok(roomService.releaseCheckIn(roomId, request));
    }

    @PostMapping("/{roomId}/check-out")
    public ResponseEntity<InternalRoomResponse> checkOut(
            @PathVariable UUID roomId,
            @Valid @RequestBody ReservationRoomActionRequest request) {
        return ResponseEntity.ok(roomService.checkOut(roomId, request));
    }
}
