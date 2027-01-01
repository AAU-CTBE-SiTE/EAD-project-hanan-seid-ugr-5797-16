package et.edu.aau.hotel.hotelservice.repository;

import et.edu.aau.hotel.hotelservice.entity.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface HotelRepository extends JpaRepository<Hotel, UUID>, JpaSpecificationExecutor<Hotel> {
    boolean existsByNameIgnoreCaseAndCityIgnoreCase(String name, String city);
    boolean existsByNameIgnoreCaseAndCityIgnoreCaseAndIdNot(String name, String city, UUID id);
    Optional<Hotel> findByIdAndActiveTrue(UUID id);
}
