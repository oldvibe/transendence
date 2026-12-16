package ma.wcupatlas.modules.catalog.localization;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the French and Arabic names of catalog rows.
 *
 * <p>English is stored on the catalog rows themselves, so it never needs a
 * query here. A missing translation is not an error: the caller shows the
 * English value instead (see {@link CatalogTranslation#nameOr}).
 */
@Service
@Transactional(readOnly = true)
public class CatalogLocalizationService {

    /** The language stored on the catalog rows. */
    public static final String DEFAULT_LANGUAGE = ApiLanguageResolver.DEFAULT_LANGUAGE;

    private final CatalogTranslationRepository catalogTranslationRepository;

    public CatalogLocalizationService(CatalogTranslationRepository catalogTranslationRepository) {
        this.catalogTranslationRepository = catalogTranslationRepository;
    }

    /**
     * Loads the translations of several rows with a single query. A list page
     * calls this once, instead of once per row.
     *
     * @return translations by row id; a row without a translation is absent, and
     *         the map is empty for English or an empty id list (no query is run)
     */
    public Map<UUID, CatalogTranslation> forResources(TranslatableResource resourceType,
            Collection<UUID> resourceIds, String language) {
        if (resourceIds.isEmpty() || DEFAULT_LANGUAGE.equals(language)) {
            return Map.of();
        }
        List<CatalogTranslation> translations = catalogTranslationRepository
                .findByResourceTypeAndResourceIdInAndLanguage(resourceType, resourceIds, language);

        Map<UUID, CatalogTranslation> translationsById = new HashMap<>();
        for (CatalogTranslation translation : translations) {
            translationsById.put(translation.getResourceId(), translation);
        }
        return translationsById;
    }

    /** Loads the translation of one row, or null when there is none or the language is English. */
    public CatalogTranslation forResource(TranslatableResource resourceType, UUID resourceId, String language) {
        return forResources(resourceType, List.of(resourceId), language).get(resourceId);
    }
}
