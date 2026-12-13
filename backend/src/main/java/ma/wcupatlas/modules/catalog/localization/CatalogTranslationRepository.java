package ma.wcupatlas.modules.catalog.localization;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Batch lookup avoids a translation query for every result in a list page. */
public interface CatalogTranslationRepository extends JpaRepository<CatalogTranslation, UUID> {

    /** All translation rows of one resource type and language for the given ids. */
    List<CatalogTranslation> findByResourceTypeAndResourceIdInAndLanguage(
            TranslatableResource resourceType, Collection<UUID> resourceIds, String language);
}
