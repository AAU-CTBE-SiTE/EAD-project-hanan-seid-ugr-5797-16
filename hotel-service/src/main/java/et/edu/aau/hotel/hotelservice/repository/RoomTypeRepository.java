package et.edu.aau.hotel.hotelservice.repository;

import et.edu.aau.hotel.hotelservice.entity.RoomType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface RoomTypeRepository extends JpaRepository<RoomType, UUID>, JpaSpecificationExecutor<RoomType> {
    boolean existsByHotelIdAndNameIgnoreCase(UUID hotelId, String name);
    boolean existsByHotelIdAndNameIgnoreCaseAndIdNot(UUID hotelId, String name, UUID id);
    boolean existsByHotelId(UUID hotelId);
    long countByHotelId(UUID hotelId);

    @EntityGraph(attributePaths = "hotel")
    Optional<RoomType> findWithHotelById(UUID id);

    @EntityGraph(attributePaths = "hotel")
    Optional<RoomType> findWithHotelByIdAndHotelActiveTrue(UUID id);
}
