package ma.wcupatlas.modules.restaurants.repository;

import java.util.UUID;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Restaurant persistence with Specification-based filtering. */
public interface RestaurantRepository extends JpaRepository<Restaurant, UUID>, JpaSpecificationExecutor<Restaurant> {

	/** Fetch the DTO's city fields with the page instead of issuing one query per restaurant. */
	@EntityGraph(attributePaths = "city")
	Page<Restaurant> findAll(Specification<Restaurant> specification, Pageable pageable);
}
