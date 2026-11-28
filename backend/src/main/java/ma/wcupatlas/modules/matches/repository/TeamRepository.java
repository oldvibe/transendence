package ma.wcupatlas.modules.matches.repository;

import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, UUID> {
}
