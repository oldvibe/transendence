package ma.wcupatlas.modules.matches.repository;

import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.Match;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MatchRepository extends JpaRepository<Match, UUID>, JpaSpecificationExecutor<Match> {

	/** City fixtures view — GET /api/v1/cities/{cityId}/matches. */
	Page<Match> findByCityId(UUID cityId, Pageable pageable);
}
