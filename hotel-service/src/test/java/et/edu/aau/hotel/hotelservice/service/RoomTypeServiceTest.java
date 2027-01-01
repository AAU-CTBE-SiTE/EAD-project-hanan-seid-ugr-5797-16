package et.edu.aau.hotel.hotelservice.service;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomTypeResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomTypeCreateRequest;
import et.edu.aau.hotel.hotelservice.entity.Hotel;
import et.edu.aau.hotel.hotelservice.entity.RoomType;
import et.edu.aau.hotel.hotelservice.exception.DuplicateResourceException;
import et.edu.aau.hotel.hotelservice.exception.ResourceConflictException;
import et.edu.aau.hotel.hotelservice.repository.RoomRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomTypeServiceTest {

    @Mock
    private RoomTypeRepository roomTypeRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private HotelService hotelService;

    private RoomTypeService roomTypeService;

    @BeforeEach
    void setUp() {
        roomTypeService = new RoomTypeService(roomTypeRepository, roomRepository, hotelService);
    }

    @Test
    void createRoomType_normalizesCurrencyAndScale() {
        UUID hotelId = UUID.randomUUID();
        Hotel hotel = new Hotel("Skylight", "Addis", "Ethiopia", "Bole", null, 5, null, null);
        ReflectionTestUtils.setField(hotel, "id", hotelId);

        when(hotelService.requireHotel(hotelId)).thenReturn(hotel);
        when(roomTypeRepository.existsByHotelIdAndNameIgnoreCase(hotelId, "Deluxe")).thenReturn(false);
        when(roomTypeRepository.save(any(RoomType.class))).thenAnswer(inv -> {
            RoomType rt = inv.getArgument(0);
            ReflectionTestUtils.setField(rt, "id", UUID.randomUUID());
            return rt;
        });

        RoomTypeCreateRequest req = new RoomTypeCreateRequest(
                "Deluxe", "Spacious room", 2, new BigDecimal("150.5"), "usd", "WiFi,AC");
        AdminRoomTypeResponse resp = roomTypeService.createRoomType(hotelId, req);

        assertThat(resp.currency()).isEqualTo("USD");
        assertThat(resp.basePricePerNight()).isEqualByComparingTo("150.50");
        assertThat(resp.capacity()).isEqualTo(2);
    }

    @Test
    void createRoomType_rejectsDuplicateNameInHotel() {
        UUID hotelId = UUID.randomUUID();
        Hotel hotel = new Hotel("Skylight", "Addis", "Ethiopia", "Bole", null, 5, null, null);
        ReflectionTestUtils.setField(hotel, "id", hotelId);
        when(hotelService.requireHotel(hotelId)).thenReturn(hotel);
        when(roomTypeRepository.existsByHotelIdAndNameIgnoreCase(hotelId, "Deluxe")).thenReturn(true);

        RoomTypeCreateRequest req = new RoomTypeCreateRequest(
                "Deluxe", null, 2, new BigDecimal("150.00"), "USD", null);

        assertThatThrownBy(() -> roomTypeService.createRoomType(hotelId, req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void deleteRoomType_rejectsWhenRoomsExist() {
        UUID hotelId = UUID.randomUUID();
        UUID roomTypeId = UUID.randomUUID();
        Hotel hotel = new Hotel("Skylight", "Addis", "Ethiopia", "Bole", null, 5, null, null);
        ReflectionTestUtils.setField(hotel, "id", hotelId);
        RoomType roomType = new RoomType(hotel, "Deluxe", null, 2, new BigDecimal("150.00"), "USD", null);
        ReflectionTestUtils.setField(roomType, "id", roomTypeId);

        when(roomTypeRepository.findWithHotelById(roomTypeId)).thenReturn(Optional.of(roomType));
        when(roomRepository.existsByRoomTypeId(roomTypeId)).thenReturn(true);

        assertThatThrownBy(() -> roomTypeService.deleteRoomType(roomTypeId))
                .isInstanceOf(ResourceConflictException.class);
    }
}
