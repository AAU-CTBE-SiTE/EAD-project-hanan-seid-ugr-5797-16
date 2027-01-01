package et.edu.aau.hotel.hotelservice.service;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminRoomTypeResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomTypeCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.RoomTypeUpdateRequest;
import et.edu.aau.hotel.hotelservice.dto.publicdto.PublicRoomTypeResponse;
import et.edu.aau.hotel.hotelservice.entity.Hotel;
import et.edu.aau.hotel.hotelservice.entity.RoomType;
import et.edu.aau.hotel.hotelservice.exception.DuplicateResourceException;
import et.edu.aau.hotel.hotelservice.exception.ResourceConflictException;
import et.edu.aau.hotel.hotelservice.exception.ResourceNotFoundException;
import et.edu.aau.hotel.hotelservice.repository.RoomRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomTypeRepository;
import et.edu.aau.hotel.hotelservice.repository.spec.RoomTypeSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RoomTypeService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("name", "capacity", "basePricePerNight", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "basePricePerNight");

    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final HotelService hotelService;

    public RoomTypeService(RoomTypeRepository roomTypeRepository,
                           RoomRepository roomRepository,
                           HotelService hotelService) {
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.hotelService = hotelService;
    }

    @Transactional(readOnly = true)
    public Page<PublicRoomTypeResponse> listPublicRoomTypes(UUID hotelId, String city, Integer minCapacity,
                                                            BigDecimal minPrice, BigDecimal maxPrice,
                                                            Pageable pageable) {
        PageSupport.validateRangeFilters(minCapacity, minPrice, maxPrice);
        if (hotelId != null) {
            hotelService.requireActiveHotel(hotelId);
        }
        Pageable safePage = PageSupport.validateAndCap(pageable, ALLOWED_SORT_FIELDS, DEFAULT_SORT);
        return roomTypeRepository
                .findAll(RoomTypeSpecifications.filter(hotelId, city, minCapacity, minPrice, maxPrice, true), safePage)
                .map(PublicRoomTypeResponse::from);
    }

    @Transactional(readOnly = true)
    public PublicRoomTypeResponse getPublicRoomType(UUID roomTypeId) {
        RoomType roomType = roomTypeRepository.findWithHotelByIdAndHotelActiveTrue(roomTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found"));
        return PublicRoomTypeResponse.from(roomType);
    }

    @Transactional(readOnly = true)
    public Page<AdminRoomTypeResponse> listAdminRoomTypes(UUID hotelId, Pageable pageable) {
        hotelService.requireHotel(hotelId);
        Pageable safePage = PageSupport.validateAndCap(pageable, ALLOWED_SORT_FIELDS, DEFAULT_SORT);
        return roomTypeRepository
                .findAll(RoomTypeSpecifications.filter(hotelId, null, null, null, null, false), safePage)
                .map(rt -> AdminRoomTypeResponse.from(rt, roomRepository.countByRoomTypeId(rt.getId())));
    }

    @Transactional(readOnly = true)
    public AdminRoomTypeResponse getAdminRoomType(UUID roomTypeId) {
        RoomType roomType = requireRoomType(roomTypeId);
        return AdminRoomTypeResponse.from(roomType, roomRepository.countByRoomTypeId(roomTypeId));
    }

    @Transactional
    public AdminRoomTypeResponse createRoomType(UUID hotelId, RoomTypeCreateRequest request) {
        Hotel hotel = hotelService.requireHotel(hotelId);
        String name = request.name().trim();
        if (roomTypeRepository.existsByHotelIdAndNameIgnoreCase(hotelId, name)) {
            throw new DuplicateResourceException(
                    "Room type '" + name + "' already exists for this hotel");
        }
        RoomType roomType = new RoomType(
                hotel,
                name,
                PageSupport.trimToNull(request.description()),
                request.capacity(),
                request.basePricePerNight().setScale(2, RoundingMode.HALF_UP),
                request.currency().trim().toUpperCase(Locale.ROOT),
                PageSupport.trimToNull(request.amenities())
        );
        RoomType saved = roomTypeRepository.save(roomType);
        return AdminRoomTypeResponse.from(saved, 0L);
    }

    @Transactional
    public AdminRoomTypeResponse updateRoomType(UUID roomTypeId, RoomTypeUpdateRequest request) {
        RoomType roomType = requireRoomType(roomTypeId);
        UUID hotelId = roomType.getHotel().getId();
        String name = request.name().trim();
        if (roomTypeRepository.existsByHotelIdAndNameIgnoreCaseAndIdNot(hotelId, name, roomTypeId)) {
            throw new DuplicateResourceException(
                    "Room type '" + name + "' already exists for this hotel");
        }
        roomType.updateDetails(
                name,
                PageSupport.trimToNull(request.description()),
                request.capacity(),
                request.basePricePerNight().setScale(2, RoundingMode.HALF_UP),
                request.currency().trim().toUpperCase(Locale.ROOT),
                PageSupport.trimToNull(request.amenities())
        );
        RoomType saved = roomTypeRepository.save(roomType);
        return AdminRoomTypeResponse.from(saved, roomRepository.countByRoomTypeId(roomTypeId));
    }

    @Transactional
    public void deleteRoomType(UUID roomTypeId) {
        RoomType roomType = requireRoomType(roomTypeId);
        if (roomRepository.existsByRoomTypeId(roomTypeId)) {
            throw new ResourceConflictException(
                    "Cannot delete room type while rooms still reference it");
        }
        roomTypeRepository.delete(roomType);
    }

    public RoomType requireRoomType(UUID roomTypeId) {
        return roomTypeRepository.findWithHotelById(roomTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found"));
    }
}
