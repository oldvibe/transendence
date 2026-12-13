package ma.wcupatlas.modules.cities.repository;

import java.util.UUID;
import ma.wcupatlas.modules.cities.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;

/** Host city persistence; paging and lookups come from Spring Data. */
public interface CityRepository extends JpaRepository<City, UUID> {
}
