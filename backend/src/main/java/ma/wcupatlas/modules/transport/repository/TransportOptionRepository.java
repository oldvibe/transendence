package ma.wcupatlas.modules.transport.repository;

import java.util.UUID;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TransportOptionRepository
		extends JpaRepository<TransportOption, UUID>, JpaSpecificationExecutor<TransportOption> {
}
