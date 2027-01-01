package et.edu.aau.hotel.hotelservice;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminHotelResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomTypeResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.HotelCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomTypeCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.internaldto.InternalRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.internaldto.ReservationRoomActionRequest;
import et.edu.aau.hotel.hotelservice.entity.RoomOperationType;
import et.edu.aau.hotel.hotelservice.entity.RoomReservationOperation;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import et.edu.aau.hotel.hotelservice.exception.InvalidRoomStatusTransitionException;
import et.edu.aau.hotel.hotelservice.exception.ResourceConflictException;
import et.edu.aau.hotel.hotelservice.repository.HotelRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomReservationOperationRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomTypeRepository;
import et.edu.aau.hotel.hotelservice.service.HotelService;
import et.edu.aau.hotel.hotelservice.service.RoomService;
import et.edu.aau.hotel.hotelservice.service.RoomTypeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.config.fail-fast=false",
        "spring.cloud.config.import-check.enabled=false",
        "spring.config.import=",
        "eureka.client.enabled=false"
})
@ActiveProfiles("test")
class HotelServiceIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("hotel_db_test")
            .withUsername("test_user")
            .withPassword("test_pass");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private HotelService hotelService;
    @Autowired
    private RoomTypeService roomTypeService;
    @Autowired
    private RoomService roomService;
    @Autowired
    private HotelRepository hotelRepository;
    @Autowired
    private RoomTypeRepository roomTypeRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private RoomReservationOperationRepository operationRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AdminHotelResponse activeHotel;
    private AdminHotelResponse inactiveHotel;
    private AdminRoomTypeResponse deluxe;
    private AdminRoomResponse room101;

    @BeforeEach
    void setUp() {
        operationRepository.deleteAll();
        roomRepository.deleteAll();
        roomTypeRepository.deleteAll();
        hotelRepository.deleteAll();

        activeHotel = hotelService.createHotel(new HotelCreateRequest(
                "Skylight Hotel", "Addis Ababa", "Ethiopia", "Bole Road",
                "Flagship hotel", 5, "info@skylight.test", "+251116000000"));
        inactiveHotel = hotelService.createHotel(new HotelCreateRequest(
                "Closed Inn", "Hawassa", "Ethiopia", "Lake Road",
                "Closed for renovation", 3, null, null));
        hotelService.setHotelActive(inactiveHotel.id(), false);

        deluxe = roomTypeService.createRoomType(activeHotel.id(), new RoomTypeCreateRequest(
                "Deluxe Suite", "City view", 2, new BigDecimal("220.00"), "usd", "WiFi,AC,Breakfast"));
        room101 = roomService.createRoom(activeHotel.id(), new RoomCreateRequest(
                deluxe.id(), "101", 1, RoomStatus.AVAILABLE, "Near elevator"));
    }

    @Test
    void fullCompensationReCheckInCheckOutAndDelayedReplaySequence() {
        UUID r1 = UUID.randomUUID();

        // 1. CHECK_IN(R1, K1)
        InternalRoomResponse ci1 = roomService.checkIn(room101.id(), new ReservationRoomActionRequest(r1, "K1"));
        assertThat(ci1.status()).isEqualTo(RoomStatus.OCCUPIED);
        assertThat(ci1.currentReservationId()).isEqualTo(r1);

        // 2. release-check-in(R1, K1) -> compensates without creating CHECK_OUT
        InternalRoomResponse rel1 = roomService.releaseCheckIn(room101.id(), new ReservationRoomActionRequest(r1, "K1"));
        assertThat(rel1.status()).isEqualTo(RoomStatus.AVAILABLE);
        assertThat(rel1.currentReservationId()).isNull();
        assertThat(operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                room101.id(), r1, RoomOperationType.CHECK_OUT)).isFalse();

        // Delayed replay of aborted CHECK_IN(R1, K1) must be rejected
        assertThatThrownBy(() -> roomService.checkIn(room101.id(), new ReservationRoomActionRequest(r1, "K1")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class);

        // 3. Legitimate re-check-in CHECK_IN(R1, K2) succeeds!
        InternalRoomResponse ci2 = roomService.checkIn(room101.id(), new ReservationRoomActionRequest(r1, "K2"));
        assertThat(ci2.status()).isEqualTo(RoomStatus.OCCUPIED);
        assertThat(ci2.currentReservationId()).isEqualTo(r1);

        // 4. Genuine CHECK_OUT(R1, K3)
        InternalRoomResponse co = roomService.checkOut(room101.id(), new ReservationRoomActionRequest(r1, "K3"));
        assertThat(co.status()).isEqualTo(RoomStatus.AVAILABLE);
        assertThat(co.currentReservationId()).isNull();

        // 5. Delayed repeated release-check-in(R1, K1) MUST return 200 OK without state change
        long opCountBefore = operationRepository.count();
        InternalRoomResponse delayedComp = roomService.releaseCheckIn(
                room101.id(), new ReservationRoomActionRequest(r1, "K1"));
        assertThat(delayedComp.status()).isEqualTo(RoomStatus.AVAILABLE);
        assertThat(operationRepository.count()).isEqualTo(opCountBefore);

        // Uncompensated attempt K2 cannot be compensated after genuine CHECK_OUT
        assertThatThrownBy(() -> roomService.releaseCheckIn(room101.id(), new ReservationRoomActionRequest(r1, "K2")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class);

        // Stale check-in after genuine CHECK_OUT must be rejected
        assertThatThrownBy(() -> roomService.checkIn(room101.id(), new ReservationRoomActionRequest(r1, "K4")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class);

        // Unknown reservation check-out on AVAILABLE room must be rejected
        assertThatThrownBy(() -> roomService.checkOut(room101.id(),
                new ReservationRoomActionRequest(UUID.randomUUID(), "K9")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class);
    }

    @Test
    void checkOut_rejectsOccupiedRoomWithoutMatchingCheckInHistory() {
        UUID r1 = UUID.randomUUID();
        // Force OCCUPIED state directly in DB with NO CHECK_IN row to simulate inconsistency
        jdbcTemplate.update(
                "UPDATE rooms SET status = 'OCCUPIED', current_reservation_id = ? WHERE id = ?",
                r1, room101.id());

        assertThatThrownBy(() -> roomService.checkOut(room101.id(), new ReservationRoomActionRequest(r1, "K3")))
                .isInstanceOf(InvalidRoomStatusTransitionException.class)
                .hasMessageContaining("check-in history is missing");

        InternalRoomResponse unchanged = roomService.getInternalRoom(room101.id());
        assertThat(unchanged.status()).isEqualTo(RoomStatus.OCCUPIED);
        assertThat(unchanged.currentReservationId()).isEqualTo(r1);
    }

    @Test
    void databaseConstraints_enforceCompositeFkAndSingleCheckOutAndPublicFilters() {
        // Composite FK blocks inserting a room pointing to another hotel's room type
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO rooms (id, hotel_id, room_type_id, room_number, status) VALUES (?, ?, ?, '999', 'AVAILABLE')",
                UUID.randomUUID(), inactiveHotel.id(), deluxe.id()))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Partial unique index blocks duplicate genuine CHECK_OUT rows for same (room, reservation)
        UUID r1 = UUID.randomUUID();
        var roomEntity = roomRepository.findById(room101.id()).orElseThrow();
        operationRepository.saveAndFlush(new RoomReservationOperation(
                roomEntity, r1, RoomOperationType.CHECK_OUT, "CK-1"));
        assertThatThrownBy(() -> operationRepository.saveAndFlush(new RoomReservationOperation(
                roomEntity, r1, RoomOperationType.CHECK_OUT, "CK-2")))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Public hotel listing excludes inactive hotel
        assertThat(hotelService.listPublicHotels(null, null, null, null, PageRequest.of(0, 10)).getContent())
                .hasSize(1)
                .allMatch(h -> h.id().equals(activeHotel.id()));

        // Admin hotelActive filter
        Page<AdminRoomResponse> activeRooms = roomService.listAdminRooms(
                null, null, null, null, null, null, null, null, true, PageRequest.of(0, 10));
        Page<AdminRoomResponse> inactiveRooms = roomService.listAdminRooms(
                null, null, null, null, null, null, null, null, false, PageRequest.of(0, 10));
        assertThat(activeRooms.getTotalElements()).isEqualTo(1);
        assertThat(inactiveRooms.getTotalElements()).isEqualTo(0);

        // Deleting hotel with room types/rooms is blocked
        assertThatThrownBy(() -> hotelService.deleteHotel(activeHotel.id()))
                .isInstanceOf(ResourceConflictException.class);
    }

    @Test
    void concurrentMaintenanceAndCheckIn_onlyOneSucceedsWithOptimisticLocking() throws Exception {
        UUID r1 = UUID.randomUUID();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<?> adminTask = pool.submit(() -> {
                ready.countDown();
                await(start);
                try {
                    roomService.updateOperationalStatus(room101.id(), RoomStatus.MAINTENANCE);
                    successes.incrementAndGet();
                } catch (ObjectOptimisticLockingFailureException | InvalidRoomStatusTransitionException ex) {
                    conflicts.incrementAndGet();
                }
            });

            Future<?> checkInTask = pool.submit(() -> {
                ready.countDown();
                await(start);
                try {
                    roomService.checkIn(room101.id(), new ReservationRoomActionRequest(r1, "K-RACE"));
                    successes.incrementAndGet();
                } catch (ObjectOptimisticLockingFailureException | InvalidRoomStatusTransitionException ex) {
                    conflicts.incrementAndGet();
                }
            });

            ready.await();
            start.countDown();
            adminTask.get();
            checkInTask.get();
        }

        assertThat(successes.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(1);

        InternalRoomResponse finalState = roomService.getInternalRoom(room101.id());
        List<RoomReservationOperation> ops = operationRepository.findAll();
        if (finalState.status() == RoomStatus.OCCUPIED) {
            assertThat(finalState.currentReservationId()).isEqualTo(r1);
            assertThat(ops).hasSize(1);
        } else {
            assertThat(finalState.status()).isEqualTo(RoomStatus.MAINTENANCE);
            assertThat(finalState.currentReservationId()).isNull();
            assertThat(ops).isEmpty();
        }
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(ex);
        }
    }
}
