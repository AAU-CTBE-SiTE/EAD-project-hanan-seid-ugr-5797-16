package et.edu.aau.hotel.hotelservice.controller;

import et.edu.aau.hotel.hotelservice.dto.publicdto.PublicHotelResponse;
import et.edu.aau.hotel.hotelservice.service.HotelService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/hotels")
public class PublicHotelController {

    private final HotelService hotelService;

    public PublicHotelController(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @GetMapping
    public ResponseEntity<Page<PublicHotelResponse>> listHotels(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Integer minStarRating,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(
                hotelService.listPublicHotels(name, city, country, minStarRating, pageable));
    }

    @GetMapping("/{hotelId}")
    public ResponseEntity<PublicHotelResponse> getHotel(@PathVariable UUID hotelId) {
        return ResponseEntity.ok(hotelService.getPublicHotel(hotelId));
    }
}
