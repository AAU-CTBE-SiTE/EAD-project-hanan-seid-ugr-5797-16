package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.dto.publicdto.PublicRoomTypeResponse;
import et.edu.aau.hotel.hotelservice.service.RoomTypeService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
public class PublicRoomTypeController {

    private final RoomTypeService roomTypeService;

    public PublicRoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    @GetMapping("/api/room-types")
    public ResponseEntity<Page<PublicRoomTypeResponse>> listRoomTypes(
            @RequestParam(required = false) UUID hotelId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(
                roomTypeService.listPublicRoomTypes(hotelId, city, minCapacity, minPrice, maxPrice, pageable));
    }

    @GetMapping("/api/hotels/{hotelId}/room-types")
    public ResponseEntity<Page<PublicRoomTypeResponse>> listHotelRoomTypes(
            @PathVariable UUID hotelId,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(
                roomTypeService.listPublicRoomTypes(hotelId, null, minCapacity, minPrice, maxPrice, pageable));
    }

    @GetMapping("/api/room-types/{roomTypeId}")
    public ResponseEntity<PublicRoomTypeResponse> getRoomType(@PathVariable UUID roomTypeId) {
        return ResponseEntity.ok(roomTypeService.getPublicRoomType(roomTypeId));
    }
}
