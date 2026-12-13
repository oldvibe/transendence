package ma.wcupatlas.modules.places.repository;

import java.util.UUID;
import ma.wcupatlas.modules.places.entity.Place;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Place persistence with Specification-based filtering. */
public interface PlaceRepository extends JpaRepository<Place, UUID>, JpaSpecificationExecutor<Place> {

	/** Fetch the DTO's city fields with the result instead of issuing one query per place. */
	@EntityGraph(attributePaths = "city")
	Page<Place> findAll(Specification<Place> specification, Pageable pageable);
}
