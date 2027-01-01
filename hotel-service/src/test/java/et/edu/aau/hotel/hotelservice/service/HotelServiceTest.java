package et.edu.aau.hotel.hotelservice.service;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminHotelResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.HotelCreateRequest;
import et.edu.aau.hotel.hotelservice.entity.Hotel;
import et.edu.aau.hotel.hotelservice.exception.DuplicateResourceException;
import et.edu.aau.hotel.hotelservice.exception.ResourceConflictException;
import et.edu.aau.hotel.hotelservice.exception.ResourceNotFoundException;
import et.edu.aau.hotel.hotelservice.repository.HotelRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HotelServiceTest {

    @Mock
    private HotelRepository hotelRepository;
    @Mock
    private RoomTypeRepository roomTypeRepository;
    @Mock
    private RoomRepository roomRepository;

    private HotelService hotelService;

    @BeforeEach
    void setUp() {
        hotelService = new HotelService(hotelRepository, roomTypeRepository, roomRepository);
    }

    @Test
    void createHotel_savesActiveHotelAndReturnsCounts() {
        HotelCreateRequest req = new HotelCreateRequest(
                "Skylight Hotel", "Addis Ababa", "Ethiopia", "Bole Road",
                "Modern hotel", 5, "info@skylight.test", "+251116000000");
        when(hotelRepository.existsByNameIgnoreCaseAndCityIgnoreCase("Skylight Hotel", "Addis Ababa"))
                .thenReturn(false);
        when(hotelRepository.save(any(Hotel.class))).thenAnswer(inv -> {
            Hotel h = inv.getArgument(0);
            ReflectionTestUtils.setField(h, "id", UUID.randomUUID());
            return h;
        });

        AdminHotelResponse resp = hotelService.createHotel(req);

        assertThat(resp.name()).isEqualTo("Skylight Hotel");
        assertThat(resp.active()).isTrue();
        assertThat(resp.starRating()).isEqualTo(5);
    }

    @Test
    void createHotel_rejectsDuplicateNameAndCity() {
        HotelCreateRequest req = new HotelCreateRequest(
                "Skylight Hotel", "Addis Ababa", "Ethiopia", "Bole Road",
                null, 5, null, null);
        when(hotelRepository.existsByNameIgnoreCaseAndCityIgnoreCase("Skylight Hotel", "Addis Ababa"))
                .thenReturn(true);

        assertThatThrownBy(() -> hotelService.createHotel(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void getPublicHotel_throwsNotFoundWhenInactive() {
        UUID id = UUID.randomUUID();
        when(hotelRepository.findByIdAndActiveTrue(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> hotelService.getPublicHotel(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteHotel_throwsConflictWhenRoomTypesExist() {
        UUID id = UUID.randomUUID();
        Hotel hotel = new Hotel("Skylight", "Addis", "Ethiopia", "Bole", null, 5, null, null);
        ReflectionTestUtils.setField(hotel, "id", id);
        when(hotelRepository.findById(id)).thenReturn(Optional.of(hotel));
        when(roomTypeRepository.existsByHotelId(id)).thenReturn(true);

        assertThatThrownBy(() -> hotelService.deleteHotel(id))
                .isInstanceOf(ResourceConflictException.class);
    }

    @Test
    void deleteHotel_deletesWhenNoChildren() {
        UUID id = UUID.randomUUID();
        Hotel hotel = new Hotel("Skylight", "Addis", "Ethiopia", "Bole", null, 5, null, null);
        ReflectionTestUtils.setField(hotel, "id", id);
        when(hotelRepository.findById(id)).thenReturn(Optional.of(hotel));
        when(roomTypeRepository.existsByHotelId(id)).thenReturn(false);
        when(roomRepository.existsByHotelId(id)).thenReturn(false);

        hotelService.deleteHotel(id);

        verify(hotelRepository).delete(hotel);
    }

    @Test
    void listPublicHotels_rejectsInvalidSortField() {
        PageRequest page = PageRequest.of(0, 10, Sort.by("unknownField"));

        assertThatThrownBy(() -> hotelService.listPublicHotels(null, null, null, null, page))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported sort field");
    }
}
