package et.edu.aau.hotel.hotelservice.service;

import et.edu.aau.hotel.hotelservice.dto.admindto.AdminHotelResponse;
import et.edu.aau.hotel.hotelservice.dto.admindto.HotelCreateRequest;
import et.edu.aau.hotel.hotelservice.dto.admindto.HotelUpdateRequest;
import et.edu.aau.hotel.hotelservice.dto.publicdto.PublicHotelResponse;
import et.edu.aau.hotel.hotelservice.entity.Hotel;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import et.edu.aau.hotel.hotelservice.exception.DuplicateResourceException;
import et.edu.aau.hotel.hotelservice.exception.ResourceConflictException;
import et.edu.aau.hotel.hotelservice.exception.ResourceNotFoundException;
import et.edu.aau.hotel.hotelservice.repository.HotelRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomRepository;
import et.edu.aau.hotel.hotelservice.repository.RoomTypeRepository;
import et.edu.aau.hotel.hotelservice.repository.spec.HotelSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class HotelService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("name", "city", "country", "starRating", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "name");

    private final HotelRepository hotelRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;

    public HotelService(HotelRepository hotelRepository,
                        RoomTypeRepository roomTypeRepository,
                        RoomRepository roomRepository) {
        this.hotelRepository = hotelRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public Page<PublicHotelResponse> listPublicHotels(String name, String city, String country,
                                                      Integer minStarRating, Pageable pageable) {
        validateStarFilter(minStarRating);
        Pageable safePage = PageSupport.validateAndCap(pageable, ALLOWED_SORT_FIELDS, DEFAULT_SORT);
        return hotelRepository
                .findAll(HotelSpecifications.filter(name, city, country, minStarRating, true), safePage)
                .map(PublicHotelResponse::from);
    }

    @Transactional(readOnly = true)
    public PublicHotelResponse getPublicHotel(UUID hotelId) {
        Hotel hotel = hotelRepository.findByIdAndActiveTrue(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
        return PublicHotelResponse.from(hotel);
    }

    @Transactional(readOnly = true)
    public Page<AdminHotelResponse> listAdminHotels(String name, String city, String country,
                                                    Integer minStarRating, Boolean active, Pageable pageable) {
        validateStarFilter(minStarRating);
        Pageable safePage = PageSupport.validateAndCap(pageable, ALLOWED_SORT_FIELDS, DEFAULT_SORT);
        return hotelRepository
                .findAll(HotelSpecifications.filter(name, city, country, minStarRating, active), safePage)
                .map(this::toAdminResponse);
    }

    @Transactional(readOnly = true)
    public AdminHotelResponse getAdminHotel(UUID hotelId) {
        return toAdminResponse(requireHotel(hotelId));
    }

    @Transactional
    public AdminHotelResponse createHotel(HotelCreateRequest request) {
        String name = request.name().trim();
        String city = request.city().trim();
        if (hotelRepository.existsByNameIgnoreCaseAndCityIgnoreCase(name, city)) {
            throw new DuplicateResourceException(
                    "A hotel named '" + name + "' already exists in '" + city + "'");
        }
        Hotel hotel = new Hotel(
                name,
                city,
                request.country().trim(),
                request.address().trim(),
                PageSupport.trimToNull(request.description()),
                request.starRating(),
                PageSupport.trimToNull(request.contactEmail()),
                PageSupport.trimToNull(request.contactPhone())
        );
        Hotel saved = hotelRepository.save(hotel);
        return toAdminResponse(saved);
    }

    @Transactional
    public AdminHotelResponse updateHotel(UUID hotelId, HotelUpdateRequest request) {
        Hotel hotel = requireHotel(hotelId);
        String name = request.name().trim();
        String city = request.city().trim();
        if (hotelRepository.existsByNameIgnoreCaseAndCityIgnoreCaseAndIdNot(name, city, hotelId)) {
            throw new DuplicateResourceException(
                    "A hotel named '" + name + "' already exists in '" + city + "'");
        }
        hotel.updateDetails(
                name,
                city,
                request.country().trim(),
                request.address().trim(),
                PageSupport.trimToNull(request.description()),
                request.starRating(),
                PageSupport.trimToNull(request.contactEmail()),
                PageSupport.trimToNull(request.contactPhone())
        );
        return toAdminResponse(hotelRepository.save(hotel));
    }

    @Transactional
    public AdminHotelResponse setHotelActive(UUID hotelId, boolean active) {
        Hotel hotel = requireHotel(hotelId);
        hotel.setActive(active);
        return toAdminResponse(hotelRepository.save(hotel));
    }

    @Transactional
    public void deleteHotel(UUID hotelId) {
        Hotel hotel = requireHotel(hotelId);
        if (roomTypeRepository.existsByHotelId(hotelId) || roomRepository.existsByHotelId(hotelId)) {
            throw new ResourceConflictException(
                    "Cannot delete hotel while room types or rooms still exist. Deactivate the hotel instead.");
        }
        hotelRepository.delete(hotel);
    }

    public Hotel requireHotel(UUID hotelId) {
        return hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
    }

    public Hotel requireActiveHotel(UUID hotelId) {
        return hotelRepository.findByIdAndActiveTrue(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
    }

    private void validateStarFilter(Integer minStarRating) {
        if (minStarRating != null && (minStarRating < 1 || minStarRating > 5)) {
            throw new IllegalArgumentException("minStarRating must be between 1 and 5");
        }
    }

    private AdminHotelResponse toAdminResponse(Hotel hotel) {
        UUID hotelId = hotel.getId();
        return AdminHotelResponse.from(
                hotel,
                roomTypeRepository.countByHotelId(hotelId),
                roomRepository.countByHotelId(hotelId),
                roomRepository.countByHotelIdAndStatus(hotelId, RoomStatus.AVAILABLE),
                roomRepository.countByHotelIdAndStatus(hotelId, RoomStatus.OCCUPIED),
                roomRepository.countByHotelIdAndStatus(hotelId, RoomStatus.MAINTENANCE),
                roomRepository.countByHotelIdAndStatus(hotelId, RoomStatus.OUT_OF_SERVICE)
        );
    }
}
