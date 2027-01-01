package et.edu.aau.hotel.hotelservice.repository;

import et.edu.aau.hotel.hotelservice.entity.Room;
import et.edu.aau.hotel.hotelservice.entity.RoomStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoomRepository extends JpaRepository<Room, UUID>, JpaSpecificationExecutor<Room> {
    boolean existsByHotelIdAndRoomNumberIgnoreCase(UUID hotelId, String roomNumber);
    boolean existsByHotelIdAndRoomNumberIgnoreCaseAndIdNot(UUID hotelId, String roomNumber, UUID id);
    boolean existsByHotelId(UUID hotelId);
    boolean existsByRoomTypeId(UUID roomTypeId);
    long countByHotelId(UUID hotelId);
    long countByHotelIdAndStatus(UUID hotelId, RoomStatus status);
    long countByRoomTypeId(UUID roomTypeId);

    @EntityGraph(attributePaths = {"hotel", "roomType"})
    Optional<Room> findWithDetailsById(UUID id);

    @Override
    @EntityGraph(attributePaths = {"hotel", "roomType"})
    Page<Room> findAll(Specification<Room> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"hotel", "roomType"})
    List<Room> findAll(Specification<Room> spec);
}
