package ma.wcupatlas.modules.user.repository;

import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.user.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByName(String name);
}
