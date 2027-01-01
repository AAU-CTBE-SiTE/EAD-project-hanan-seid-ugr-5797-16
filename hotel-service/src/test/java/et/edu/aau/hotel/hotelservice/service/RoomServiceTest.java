package et.edu.aau.hotel.hotelservice.service;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.internaldto.InternalRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.internaldto.ReservationRoomActionRequest;
import et.edu.aau.hotel.hotelservice.entity.Hotel;
import et.edu.aau.hotel.hotelservice.entity.Room;
import et.edu.aau.hotel.hotelservice.entity.RoomOperationType;
import et.edu.aau.hotel.hotelservice.entity.RoomReservationOperation;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import et.edu.aau.hotel.hotelservice.entity.RoomType;
import et.edu.aau.hotel.hotelservice.exception.InvalidRoomStatusTransitionException;
import et.edu.aau.hotel.hotelservice.exception.ResourceConflictException;
import et.edu.aau.hotel.hotelservice.repository.RoomRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomReservationOperationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;
    @Mock
    private RoomReservationOperationRepository operationRepository;
    @Mock
    private HotelService hotelService;
    @Mock
    private RoomTypeService roomTypeService;

    private RoomService roomService;

    private UUID hotelId;
    private UUID roomTypeId;
    private UUID roomId;
    private Hotel hotel;
    private RoomType roomType;

    @BeforeEach
    void setUp() {
        roomService = new RoomService(roomRepository, operationRepository, hotelService, roomTypeService);
        hotelId = UUID.randomUUID();
        roomTypeId = UUID.randomUUID();
        roomId = UUID.randomUUID();
        hotel = new Hotel("Skylight", "Addis Ababa", "Ethiopia", "Bole", null, 5, null, null);
        ReflectionTestUtils.setField(hotel, "id", hotelId);
        roomType = new RoomType(hotel, "Deluxe", null, 2, new BigDecimal("180.00"), "USD", "WiFi");
        ReflectionTestUtils.setField(roomType, "id", roomTypeId);
    }

    private Room roomWithStatus(RoomStatus status, UUID currentReservationId) {
        Room room = new Room(hotel, roomType, "101", 1, status, null);
        ReflectionTestUtils.setField(room, "id", roomId);
        if (currentReservationId != null) {
            room.markOccupied(currentReservationId);
        }
        return room;
    }

    @Test
    void createRoom_rejectsRoomTypeFromDifferentHotel() {
        UUID otherHotelId = UUID.randomUUID();
        Hotel otherHotel = new Hotel("Other", "Hawassa", "Ethiopia", "Main", null, 4, null, null);
        ReflectionTestUtils.setField(otherHotel, "id", otherHotelId);
        RoomType otherRoomType = new RoomType(otherHotel, "Standard", null, 2, new BigDecimal("90.00"), "USD", null);
        ReflectionTestUtils.setField(otherRoomType, "id", roomTypeId);

        when(hotelService.requireHotel(hotelId)).thenReturn(hotel);
        when(roomTypeService.requireRoomType(roomTypeId)).thenReturn(otherRoomType);

        RoomCreateRequest req = new RoomCreateRequest(roomTypeId, "101", 1, RoomStatus.AVAILABLE, null);

        assertThatThrownBy(() -> roomService.createRoom(hotelId, req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void updateOperationalStatus_rejectsOccupiedTargetFromAdmin() {
        assertThatThrownBy(() -> roomService.updateOperationalStatus(roomId, RoomStatus.OCCUPIED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("OCCUPIED");
    }

    @Test
    void updateOperationalStatus_rejectsChangingOccupiedRoomToMaintenance() {
        Room room = roomWithStatus(RoomStatus.OCCUPIED, UUID.randomUUID());
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomService.updateOperationalStatus(roomId, RoomStatus.MAINTENANCE))
                .isInstanceOf(InvalidRoomStatusTransitionException.class)
                .hasMessageContaining("occupied");
    }

    @Test
    void updateOperationalStatus_allowsAvailableToMaintenance() {
        Room room = roomWithStatus(RoomStatus.AVAILABLE, null);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        when(roomRepository.saveAndFlush(room)).thenReturn(room);

        AdminRoomResponse resp = roomService.updateOperationalStatus(roomId, RoomStatus.MAINTENANCE);

        assertThat(resp.status()).isEqualTo(RoomStatus.MAINTENANCE);
    }

    @Test
    void deleteRoom_rejectsOccupiedRoom() {
        Room room = roomWithStatus(RoomStatus.OCCUPIED, UUID.randomUUID());
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomService.deleteRoom(roomId))
                .isInstanceOf(ResourceConflictException.class);
    }

    @Test
    void checkIn_marksRoomOccupiedAndRecordsOperation() {
        UUID r1 = UUID.randomUUID();
        Room room = roomWithStatus(RoomStatus.AVAILABLE, null);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        when(roomRepository.saveAndFlush(room)).thenReturn(room);

        InternalRoomResponse resp = roomService.checkIn(roomId, new ReservationRoomActionRequest(r1, "K1"));

        assertThat(resp.status()).isEqualTo(RoomStatus.OCCUPIED);
        assertThat(resp.currentReservationId()).isEqualTo(r1);
        ArgumentCaptor<RoomReservationOperation> captor = ArgumentCaptor.forClass(RoomReservationOperation.class);
        verify(operationRepository).save(captor.capture());
        assertThat(captor.getValue().getOperationType()).isEqualTo(RoomOperationType.CHECK_IN);
        assertThat(captor.getValue().getIdempotencyKey()).isEqualTo("K1");
    }

    @Test
    void checkIn_rejectsAfterGenuineCheckOut() {
        UUID r1 = UUID.randomUUID();
        Room room = roomWithStatus(RoomStatus.AVAILABLE, null);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, r1, RoomOperationType.CHECK_OUT)).thenReturn(true);

        assertThatThrownBy(() -> roomService.checkIn(roomId, new ReservationRoomActionRequest(r1, "K2")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class)
                .hasMessageContaining("already checked out");
    }

    @Test
    void releaseCheckIn_returns200IdempotentlyEvenAfterLaterCheckOut() {
        UUID r1 = UUID.randomUUID();
        Room room = roomWithStatus(RoomStatus.AVAILABLE, null);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        // CHECK_IN_COMPENSATED(R1, K1) exists — checked FIRST before CHECK_OUT!
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, r1, RoomOperationType.CHECK_IN_COMPENSATED, "K1")).thenReturn(true);

        InternalRoomResponse resp = roomService.releaseCheckIn(roomId, new ReservationRoomActionRequest(r1, "K1"));

        assertThat(resp.status()).isEqualTo(RoomStatus.AVAILABLE);
        verify(operationRepository, never()).save(any());
        verify(roomRepository, never()).saveAndFlush(any());
    }

    @Test
    void releaseCheckIn_rejectsUncompensatedAttemptAfterGenuineCheckOut() {
        UUID r1 = UUID.randomUUID();
        Room room = roomWithStatus(RoomStatus.AVAILABLE, null);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, r1, RoomOperationType.CHECK_IN_COMPENSATED, "K2")).thenReturn(false);
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, r1, RoomOperationType.CHECK_OUT)).thenReturn(true);

        assertThatThrownBy(() -> roomService.releaseCheckIn(roomId, new ReservationRoomActionRequest(r1, "K2")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class)
                .hasMessageContaining("genuinely checked out");
    }

    @Test
    void releaseCheckIn_rejectsDifferentReservationOccupyingRoom() {
        UUID r1 = UUID.randomUUID();
        UUID r2 = UUID.randomUUID();
        Room room = roomWithStatus(RoomStatus.OCCUPIED, r2);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, r1, RoomOperationType.CHECK_IN_COMPENSATED, "K1")).thenReturn(false);
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, r1, RoomOperationType.CHECK_OUT)).thenReturn(false);
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, r1, RoomOperationType.CHECK_IN, "K1")).thenReturn(true);

        assertThatThrownBy(() -> roomService.releaseCheckIn(roomId, new ReservationRoomActionRequest(r1, "K1")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class)
                .hasMessageContaining("different reservation");
    }

    @Test
    void checkOut_rejectsWhenMatchingCheckInHistoryMissing() {
        UUID r1 = UUID.randomUUID();
        Room room = roomWithStatus(RoomStatus.OCCUPIED, r1);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, r1, RoomOperationType.CHECK_OUT)).thenReturn(false);
        when(operationRepository.existsUncompensatedCheckIn(roomId, r1)).thenReturn(false);

        assertThatThrownBy(() -> roomService.checkOut(roomId, new ReservationRoomActionRequest(r1, "K3")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class)
                .hasMessageContaining("check-in history is missing");

        assertThat(room.getStatus()).isEqualTo(RoomStatus.OCCUPIED);
        verify(roomRepository, never()).saveAndFlush(any());
        verify(operationRepository, never()).save(any());
    }

    @Test
    void checkOut_rejectsUnknownReservationOnAvailableRoom() {
        UUID rUnknown = UUID.randomUUID();
        Room room = roomWithStatus(RoomStatus.AVAILABLE, null);
        when(roomRepository.findWithDetailsById(roomId)).thenReturn(Optional.of(room));
        when(operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, rUnknown, RoomOperationType.CHECK_OUT)).thenReturn(false);

        assertThatThrownBy(() -> roomService.checkOut(roomId, new ReservationRoomActionRequest(rUnknown, "K9")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class)
                .hasMessageContaining("no active or completed stay");
    }
}
