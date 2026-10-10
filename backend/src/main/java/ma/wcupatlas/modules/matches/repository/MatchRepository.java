package ma.wcupatlas.modules.matches.repository;

import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.Match;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MatchRepository extends JpaRepository<Match, UUID>, JpaSpecificationExecutor<Match> {

	/** Fetch the DTO's city fields with the page instead of issuing one query per match. */
	@EntityGraph(attributePaths = "city")
	Page<Match> findAll(Specification<Match> specification, Pageable pageable);

	/** City fixtures view — GET /api/v1/cities/{cityId}/matches. */
	@EntityGraph(attributePaths = "city")
	Page<Match> findByCityId(UUID cityId, Pageable pageable);
}
