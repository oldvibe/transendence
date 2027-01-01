package ma.wcupatlas.modules.hotels.repository;

import java.util.UUID;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface HotelRepository extends JpaRepository<Hotel, UUID>, JpaSpecificationExecutor<Hotel> {

	@EntityGraph(attributePaths = "city")
	Page<Hotel> findAll(Specification<Hotel> specification, Pageable pageable);
}
