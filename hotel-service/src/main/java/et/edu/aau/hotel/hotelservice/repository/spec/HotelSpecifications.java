package et.edu.aau.hotel.hotelservice.repository.spec;

import et.edu.aau.hotel.hotelservice.entity.Hotel;
import org.springframework.data.jpa.domain.Specification;

public final class HotelSpecifications {

    private HotelSpecifications() {
    }

    public static Specification<Hotel> filter(String name, String city, String country,
                                              Integer minStarRating, Boolean active) {
        return Specification.allOf(
                nameContains(name),
                cityEquals(city),
                countryEquals(country),
                minStars(minStarRating),
                hasActive(active)
        );
    }

    private static Specification<Hotel> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern);
    }

    private static Specification<Hotel> cityEquals(String city) {
        if (city == null || city.isBlank()) {
            return null;
        }
        String normalized = city.trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("city")), normalized);
    }

    private static Specification<Hotel> countryEquals(String country) {
        if (country == null || country.isBlank()) {
            return null;
        }
        String normalized = country.trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("country")), normalized);
    }

    private static Specification<Hotel> minStars(Integer minStarRating) {
        if (minStarRating == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("starRating"), minStarRating.shortValue());
    }

    private static Specification<Hotel> hasActive(Boolean active) {
        if (active == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("active"), active);
    }
}
