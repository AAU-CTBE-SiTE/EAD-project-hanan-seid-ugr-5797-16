package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomStatusUpdateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomUpdateRequest;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import et.edu.aau.hotel.hotelservice.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@PreAuthorize("hasRole('ADMIN')")
public class AdminRoomController {

    private final RoomService roomService;

    public AdminRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping("/api/admin/rooms")
    public ResponseEntity<Page<AdminRoomResponse>> listRooms(
            @RequestParam(required = false) UUID hotelId,
            @RequestParam(required = false) UUID roomTypeId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) RoomStatus status,
            @RequestParam(required = false) Integer floor,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean hotelActive,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(roomService.listAdminRooms(
                hotelId, roomTypeId, city, status, floor, minCapacity, minPrice, maxPrice, hotelActive, pageable));
    }

    @GetMapping("/api/admin/hotels/{hotelId}/rooms")
    public ResponseEntity<Page<AdminRoomResponse>> listHotelRooms(
            @PathVariable UUID hotelId,
            @RequestParam(required = false) UUID roomTypeId,
            @RequestParam(required = false) RoomStatus status,
            @RequestParam(required = false) Integer floor,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(roomService.listAdminRooms(
                hotelId, roomTypeId, null, status, floor, null, null, null, null, pageable));
    }

    @GetMapping("/api/admin/rooms/{roomId}")
    public ResponseEntity<AdminRoomResponse> getRoom(@PathVariable UUID roomId) {
        return ResponseEntity.ok(roomService.getAdminRoom(roomId));
    }

    @PostMapping("/api/admin/hotels/{hotelId}/rooms")
    public ResponseEntity<AdminRoomResponse> createRoom(
            @PathVariable UUID hotelId,
            @Valid @RequestBody RoomCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomService.createRoom(hotelId, request));
    }

    @PutMapping("/api/admin/rooms/{roomId}")
    public ResponseEntity<AdminRoomResponse> updateRoom(
            @PathVariable UUID roomId,
            @Valid @RequestBody RoomUpdateRequest request) {
        return ResponseEntity.ok(roomService.updateRoom(roomId, request));
    }

    @PatchMapping("/api/admin/rooms/{roomId}/status")
    public ResponseEntity<AdminRoomResponse> updateRoomStatus(
            @PathVariable UUID roomId,
            @Valid @RequestBody AdminRoomStatusUpdateRequest request) {
        return ResponseEntity.ok(roomService.updateOperationalStatus(roomId, request.status()));
    }

    @DeleteMapping("/api/admin/rooms/{roomId}")
    public ResponseEntity<Void> deleteRoom(@PathVariable UUID roomId) {
        roomService.deleteRoom(roomId);
        return ResponseEntity.noContent().build();
    }
}
