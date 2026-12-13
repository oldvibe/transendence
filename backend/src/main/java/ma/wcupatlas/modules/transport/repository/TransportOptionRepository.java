package ma.wcupatlas.modules.transport.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TransportOptionRepository
		extends JpaRepository<TransportOption, UUID>, JpaSpecificationExecutor<TransportOption> {

	/** Fetch the DTO's city fields with the result instead of issuing one query per option. */
	@EntityGraph(attributePaths = "city")
	Page<TransportOption> findAll(Specification<TransportOption> specification, Pageable pageable);
}
