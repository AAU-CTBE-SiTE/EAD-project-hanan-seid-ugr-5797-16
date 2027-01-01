package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminHotelResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.HotelActiveUpdateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.HotelCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.HotelUpdateRequest;
import et.edu.aau.hotel.hotelservice.service.HotelService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/hotels")
@PreAuthorize("hasRole('ADMIN')")
public class AdminHotelController {

    private final HotelService hotelService;

    public AdminHotelController(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @GetMapping
    public ResponseEntity<Page<AdminHotelResponse>> listHotels(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Integer minStarRating,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(
                hotelService.listAdminHotels(name, city, country, minStarRating, active, pageable));
    }

    @GetMapping("/{hotelId}")
    public ResponseEntity<AdminHotelResponse> getHotel(@PathVariable UUID hotelId) {
        return ResponseEntity.ok(hotelService.getAdminHotel(hotelId));
    }

    @PostMapping
    public ResponseEntity<AdminHotelResponse> createHotel(@Valid @RequestBody HotelCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hotelService.createHotel(request));
    }

    @PutMapping("/{hotelId}")
    public ResponseEntity<AdminHotelResponse> updateHotel(
            @PathVariable UUID hotelId,
            @Valid @RequestBody HotelUpdateRequest request) {
        return ResponseEntity.ok(hotelService.updateHotel(hotelId, request));
    }

    @PatchMapping("/{hotelId}/active")
    public ResponseEntity<AdminHotelResponse> setHotelActive(
            @PathVariable UUID hotelId,
            @Valid @RequestBody HotelActiveUpdateRequest request) {
        return ResponseEntity.ok(hotelService.setHotelActive(hotelId, request.active()));
    }

    @DeleteMapping("/{hotelId}")
    public ResponseEntity<Void> deleteHotel(@PathVariable UUID hotelId) {
        hotelService.deleteHotel(hotelId);
        return ResponseEntity.noContent().build();
    }
}
