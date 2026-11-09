package ma.wcupatlas.modules.places.repository;

import java.util.UUID;
import java.util.List;
import ma.wcupatlas.modules.places.entity.Place;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PlaceRepository extends JpaRepository<Place, UUID>, JpaSpecificationExecutor<Place> {

	/** Fetch the DTO's city fields with the result instead of issuing one query per place. */
	@EntityGraph(attributePaths = "city")
	List<Place> findAll(Specification<Place> specification, Sort sort);
}
