package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomTypeResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomTypeCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomTypeUpdateRequest;
import et.edu.aau.hotel.hotelservice.service.RoomTypeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@PreAuthorize("hasRole('ADMIN')")
public class AdminRoomTypeController {

    private final RoomTypeService roomTypeService;

    public AdminRoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    @GetMapping("/api/admin/hotels/{hotelId}/room-types")
    public ResponseEntity<Page<AdminRoomTypeResponse>> listHotelRoomTypes(
            @PathVariable UUID hotelId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(roomTypeService.listAdminRoomTypes(hotelId, pageable));
    }

    @GetMapping("/api/admin/room-types/{roomTypeId}")
    public ResponseEntity<AdminRoomTypeResponse> getRoomType(@PathVariable UUID roomTypeId) {
        return ResponseEntity.ok(roomTypeService.getAdminRoomType(roomTypeId));
    }

    @PostMapping("/api/admin/hotels/{hotelId}/room-types")
    public ResponseEntity<AdminRoomTypeResponse> createRoomType(
            @PathVariable UUID hotelId,
            @Valid @RequestBody RoomTypeCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomTypeService.createRoomType(hotelId, request));
    }

    @PutMapping("/api/admin/room-types/{roomTypeId}")
    public ResponseEntity<AdminRoomTypeResponse> updateRoomType(
            @PathVariable UUID roomTypeId,
            @Valid @RequestBody RoomTypeUpdateRequest request) {
        return ResponseEntity.ok(roomTypeService.updateRoomType(roomTypeId, request));
    }

    @DeleteMapping("/api/admin/room-types/{roomTypeId}")
    public ResponseEntity<Void> deleteRoomType(@PathVariable UUID roomTypeId) {
        roomTypeService.deleteRoomType(roomTypeId);
        return ResponseEntity.noContent().build();
    }
}
