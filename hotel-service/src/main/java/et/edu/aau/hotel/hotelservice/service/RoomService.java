package et.edu.aau.hotel.hotelservice.service;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomUpdateRequest;
import et.edu.aau.hotel.hotelservice.dto.internaldto.InternalRoomResponse;
import et.edu.aau.hotel.hotelservice.dto.internaldto.ReservationRoomActionRequest;
import et.edu.aau.hotel.hotelservice.entity.Hotel;
import et.edu.aau.hotel.hotelservice.entity.Room;
import et.edu.aau.hotel.hotelservice.entity.RoomOperationType;
import et.edu.aau.hotel.hotelservice.entity.RoomReservationOperation;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import et.edu.aau.hotel.hotelservice.entity.RoomType;
import et.edu.aau.hotel.hotelservice.exception.DuplicateResourceException;
import et.edu.aau.hotel.hotelservice.exception.InvalidRoomStatusTransitionException;
import et.edu.aau.hotel.hotelservice.exception.ResourceConflictException;
import et.edu.aau.hotel.hotelservice.exception.ResourceNotFoundException;
import et.edu.aau.hotel.hotelservice.repository.RoomRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomReservationOperationRepository;
import et.edu.aau.hotel.hotelservice.repository.spec.RoomSpecifications;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class RoomService {

    private static final Logger log = LoggerFactory.getLogger(RoomService.class);

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "roomNumber", "floor", "status", "roomType.basePricePerNight", "roomType.capacity", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "roomNumber");

    private final RoomRepository roomRepository;
    private final RoomReservationOperationRepository operationRepository;
    private final HotelService hotelService;
    private final RoomTypeService roomTypeService;

    public RoomService(RoomRepository roomRepository,
                       RoomReservationOperationRepository operationRepository,
                       HotelService hotelService,
                       RoomTypeService roomTypeService) {
        this.roomRepository = roomRepository;
        this.operationRepository = operationRepository;
        this.hotelService = hotelService;
        this.roomTypeService = roomTypeService;
    }

    @Transactional(readOnly = true)
    public Page<AdminRoomResponse> listAdminRooms(UUID hotelId, UUID roomTypeId, String city,
                                                  RoomStatus status, Integer floor, Integer minCapacity,
                                                  BigDecimal minPrice, BigDecimal maxPrice,
                                                  Boolean hotelActive, Pageable pageable) {
        PageSupport.validateRangeFilters(minCapacity, minPrice, maxPrice);
        if (hotelId != null) {
            hotelService.requireHotel(hotelId);
        }
        Pageable safePage = PageSupport.validateAndCap(pageable, ALLOWED_SORT_FIELDS, DEFAULT_SORT);
        return roomRepository
                .findAll(RoomSpecifications.adminFilter(
                        hotelId, roomTypeId, city, status, floor, minCapacity, minPrice, maxPrice, hotelActive),
                        safePage)
                .map(AdminRoomResponse::from);
    }

    @Transactional(readOnly = true)
    public AdminRoomResponse getAdminRoom(UUID roomId) {
        return AdminRoomResponse.from(requireRoom(roomId));
    }

    @Transactional
    public AdminRoomResponse createRoom(UUID hotelId, RoomCreateRequest request) {
        Hotel hotel = hotelService.requireHotel(hotelId);
        RoomType roomType = requireMatchingRoomType(hotelId, request.roomTypeId());

        String roomNumber = request.roomNumber().trim();
        if (roomRepository.existsByHotelIdAndRoomNumberIgnoreCase(hotelId, roomNumber)) {
            throw new DuplicateResourceException(
                    "Room number '" + roomNumber + "' already exists in this hotel");
        }

        RoomStatus initialStatus = request.status() == null ? RoomStatus.AVAILABLE : request.status();
        if (initialStatus == RoomStatus.OCCUPIED) {
            throw new IllegalArgumentException(
                    "OCCUPIED status is managed exclusively by the reservation check-in workflow");
        }

        Room room = new Room(hotel, roomType, roomNumber, request.floor(), initialStatus,
                PageSupport.trimToNull(request.notes()));
        return AdminRoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public AdminRoomResponse updateRoom(UUID roomId, RoomUpdateRequest request) {
        Room room = requireRoom(roomId);
        UUID hotelId = room.getHotel().getId();
        RoomType roomType = requireMatchingRoomType(hotelId, request.roomTypeId());

        String roomNumber = request.roomNumber().trim();
        if (roomRepository.existsByHotelIdAndRoomNumberIgnoreCaseAndIdNot(hotelId, roomNumber, roomId)) {
            throw new DuplicateResourceException(
                    "Room number '" + roomNumber + "' already exists in this hotel");
        }

        room.updateDetails(roomType, roomNumber, request.floor(), PageSupport.trimToNull(request.notes()));
        return AdminRoomResponse.from(roomRepository.saveAndFlush(room));
    }

    @Transactional
    public AdminRoomResponse updateOperationalStatus(UUID roomId, RoomStatus targetStatus) {
        if (targetStatus == RoomStatus.OCCUPIED) {
            throw new IllegalArgumentException(
                    "OCCUPIED status is managed exclusively by the reservation check-in workflow");
        }

        Room room = requireRoom(roomId);
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new InvalidRoomStatusTransitionException(
                    "Cannot change status of an occupied room; check out the guest through the reservation workflow first");
        }
        if (room.getStatus() == targetStatus) {
            return AdminRoomResponse.from(room);
        }

        room.applyOperationalStatus(targetStatus);
        return AdminRoomResponse.from(roomRepository.saveAndFlush(room));
    }

    @Transactional
    public void deleteRoom(UUID roomId) {
        Room room = requireRoom(roomId);
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new ResourceConflictException(
                    "Cannot delete an occupied room; check out the guest first");
        }
        if (operationRepository.existsByRoomId(roomId)) {
            throw new ResourceConflictException(
                    "Cannot delete a room with reservation operation history. Set it to OUT_OF_SERVICE instead.");
        }
        roomRepository.delete(room);
    }

    // --- Internal service-to-service API (reservation-service) ---

    @Transactional(readOnly = true)
    public List<InternalRoomResponse> listInternalRooms(UUID hotelId, UUID roomTypeId, String city,
                                                        Integer minCapacity, BigDecimal minPrice,
                                                        BigDecimal maxPrice, boolean bookableForFutureDates) {
        PageSupport.validateRangeFilters(minCapacity, minPrice, maxPrice);
        return roomRepository
                .findAll(RoomSpecifications.internalFilter(
                        hotelId, roomTypeId, city, minCapacity, minPrice, maxPrice, bookableForFutureDates))
                .stream()
                .map(InternalRoomResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public InternalRoomResponse getInternalRoom(UUID roomId) {
        return InternalRoomResponse.from(requireRoom(roomId));
    }

    @Transactional
    public InternalRoomResponse checkIn(UUID roomId, ReservationRoomActionRequest request) {
        UUID reservationId = request.reservationId();
        String key = request.idempotencyKey().trim();
        Room room = requireRoom(roomId);

        if (operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, reservationId, RoomOperationType.CHECK_OUT)) {
            throw new InvalidRoomStatusTransitionException(
                    "Cannot check in: reservation has already checked out of this room");
        }
        if (operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, reservationId, RoomOperationType.CHECK_IN_COMPENSATED, key)) {
            throw new InvalidRoomStatusTransitionException(
                    "This check-in attempt was already compensated; start a new attempt with a new idempotencyKey");
        }
        if (operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, reservationId, RoomOperationType.CHECK_IN, key)) {
            if (room.getStatus() == RoomStatus.OCCUPIED
                    && Objects.equals(room.getCurrentReservationId(), reservationId)) {
                return InternalRoomResponse.from(room);
            }
            log.error("Inconsistent check-in state for reconciliation: roomId={}, reservationId={}, key={}, status={}, currentReservationId={}",
                    roomId, reservationId, key, room.getStatus(), room.getCurrentReservationId());
            throw new InvalidRoomStatusTransitionException(
                    "Check-in attempt already exists but room state is inconsistent; reconciliation required");
        }
        if (!room.getHotel().isActive()) {
            throw new InvalidRoomStatusTransitionException("Cannot check in to a room in an inactive hotel");
        }
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new InvalidRoomStatusTransitionException(
                    "Room cannot be checked in from status " + room.getStatus());
        }

        room.markOccupied(reservationId);
        Room saved = roomRepository.saveAndFlush(room);
        operationRepository.save(new RoomReservationOperation(
                saved, reservationId, RoomOperationType.CHECK_IN, key));
        return InternalRoomResponse.from(saved);
    }

    @Transactional
    public InternalRoomResponse releaseCheckIn(UUID roomId, ReservationRoomActionRequest request) {
        UUID reservationId = request.reservationId();
        String key = request.idempotencyKey().trim();
        Room room = requireRoom(roomId);

        // 1. Check exact compensation record FIRST so delayed retries remain idempotent
        //    even after a later legitimate re-check-in and genuine check-out.
        if (operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, reservationId, RoomOperationType.CHECK_IN_COMPENSATED, key)) {
            return InternalRoomResponse.from(room);
        }

        // 2. Only reject for an existing CHECK_OUT when this exact compensation did not already occur.
        if (operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, reservationId, RoomOperationType.CHECK_OUT)) {
            throw new InvalidRoomStatusTransitionException(
                    "Cannot compensate check-in: reservation has already genuinely checked out of this room");
        }

        // 3. Verify the exact CHECK_IN attempt exists.
        if (!operationRepository.existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
                roomId, reservationId, RoomOperationType.CHECK_IN, key)) {
            throw new InvalidRoomStatusTransitionException(
                    "Cannot compensate check-in: matching check-in attempt not found for this room and reservation");
        }

        // 4. Release only if this room is still occupied by this reservation.
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            if (!Objects.equals(room.getCurrentReservationId(), reservationId)) {
                throw new InvalidRoomStatusTransitionException(
                        "Cannot compensate check-in: room is currently occupied by a different reservation");
            }
            room.releaseToAvailable();
            Room saved = roomRepository.saveAndFlush(room);
            operationRepository.save(new RoomReservationOperation(
                    saved, reservationId, RoomOperationType.CHECK_IN_COMPENSATED, key));
            return InternalRoomResponse.from(saved);
        }

        // 6. Unexpected non-OCCUPIED status with uncompensated CHECK_IN.
        log.error("Inconsistent room state during release-check-in: roomId={}, reservationId={}, key={}, status={}",
                roomId, reservationId, key, room.getStatus());
        throw new InvalidRoomStatusTransitionException(
                "Room is not occupied; reconciliation required before compensating check-in");
    }

    @Transactional
    public InternalRoomResponse checkOut(UUID roomId, ReservationRoomActionRequest request) {
        UUID reservationId = request.reservationId();
        String key = request.idempotencyKey().trim();
        Room room = requireRoom(roomId);

        // 1. Verified idempotent replay for a completed genuine check-out.
        if (operationRepository.existsByRoomIdAndReservationIdAndOperationType(
                roomId, reservationId, RoomOperationType.CHECK_OUT)) {
            return InternalRoomResponse.from(room);
        }

        // 2 & 3. Occupied by this reservation: require a matching uncompensated CHECK_IN record.
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            if (!Objects.equals(room.getCurrentReservationId(), reservationId)) {
                throw new InvalidRoomStatusTransitionException(
                        "Cannot check out: room is currently occupied by a different reservation");
            }
            if (!operationRepository.existsUncompensatedCheckIn(roomId, reservationId)) {
                log.error("Inconsistent check-out attempt without matching uncompensated CHECK_IN: roomId={}, reservationId={}, idempotencyKey={}, status={}",
                        roomId, reservationId, key, room.getStatus());
                throw new InvalidRoomStatusTransitionException(
                        "Cannot check out: matching active check-in history is missing; reconciliation required");
            }
            room.releaseToAvailable();
            Room saved = roomRepository.saveAndFlush(room);
            operationRepository.save(new RoomReservationOperation(
                    saved, reservationId, RoomOperationType.CHECK_OUT, key));
            return InternalRoomResponse.from(saved);
        }

        // 4. AVAILABLE with no CHECK_OUT(roomId, reservationId): reject unknown/wrong reservation.
        if (room.getStatus() == RoomStatus.AVAILABLE) {
            throw new InvalidRoomStatusTransitionException(
                    "Cannot check out: no active or completed stay found for this reservation on this room");
        }

        // 6. MAINTENANCE / OUT_OF_SERVICE with no CHECK_OUT record.
        log.error("Inconsistent room state during check-out: roomId={}, reservationId={}, idempotencyKey={}, status={}",
                roomId, reservationId, key, room.getStatus());
        throw new InvalidRoomStatusTransitionException(
                "Cannot check out from room status " + room.getStatus() + "; reconciliation required");
    }

    private Room requireRoom(UUID roomId) {
        return roomRepository.findWithDetailsById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    }

    private RoomType requireMatchingRoomType(UUID hotelId, UUID roomTypeId) {
        RoomType roomType = roomTypeService.requireRoomType(roomTypeId);
        if (!roomType.getHotel().getId().equals(hotelId)) {
            throw new IllegalArgumentException("Room type does not belong to the specified hotel");
        }
        return roomType;
    }
}
