package ma.wcupatlas.modules.catalog.localization;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads translations in one query per resource type for an endpoint response.
 * English is stored on the primary entities and consequently never needs a
 * duplicate translation row.
 */
@Service
@Transactional(readOnly = true)
public class CatalogLocalizationService {

	public static final String DEFAULT_LANGUAGE = ApiLanguageResolver.DEFAULT_LANGUAGE;

    private final CatalogTranslationRepository catalogTranslationRepository;

    public CatalogLocalizationService(CatalogTranslationRepository catalogTranslationRepository) {
        this.catalogTranslationRepository = catalogTranslationRepository;
    }

    /**
     * Loads the {@code language} translation rows of the given resources in a single query.
     *
     * @return translations keyed by resource id; resources without a row are absent,
     *         and the map is empty for English or an empty id list (no query is run)
     */
    public Map<UUID, CatalogTranslation> forResources(TranslatableResource resourceType,
            Collection<UUID> resourceIds, String language) {
        if (resourceIds.isEmpty() || DEFAULT_LANGUAGE.equals(language)) {
            return Map.of();
        }
        return catalogTranslationRepository
                .findByResourceTypeAndResourceIdInAndLanguage(resourceType, resourceIds, language)
                .stream()
                .collect(Collectors.toMap(CatalogTranslation::getResourceId, Function.identity()));
    }
}
