package ma.wcupatlas.modules.catalog.localization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * Optional localized display fields for a catalog resource.
 *
 * <p>The base catalog columns remain the English source of truth. A missing
 * row or a missing field deliberately falls back to that source value, which
 * lets translation rollout happen independently for each record and field.
 * This mapping has no collection association on catalog entities: callers
 * batch-load the required rows through {@link CatalogTranslationRepository}.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "catalog_translations", uniqueConstraints = @UniqueConstraint(
        name = "uq_catalog_translations_resource_language",
        columnNames = {"resource_type", "resource_id", "language"}))
public class CatalogTranslation extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 32)
    private TranslatableResource resourceType;

    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    @Column(nullable = false, length = 2)
    private String language;

    @Column(columnDefinition = "text")
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "stadium_name", columnDefinition = "text")
    private String stadiumName;

    @Column(name = "official_name", columnDefinition = "text")
    private String officialName;

    @Column(columnDefinition = "text")
    private String cuisine;

    @Column(name = "line_name", columnDefinition = "text")
    private String lineName;

    @Column(name = "from_area", columnDefinition = "text")
    private String fromArea;

    @Column(name = "to_area", columnDefinition = "text")
    private String toArea;

    public String nameOr(String fallback) {
        return valueOr(name, fallback);
    }

    public String descriptionOr(String fallback) {
        return valueOr(description, fallback);
    }

    public String stadiumNameOr(String fallback) {
        return valueOr(stadiumName, fallback);
    }

    public String officialNameOr(String fallback) {
        return valueOr(officialName, fallback);
    }

    public String cuisineOr(String fallback) {
        return valueOr(cuisine, fallback);
    }

    public String lineNameOr(String fallback) {
        return valueOr(lineName, fallback);
    }

    public String fromAreaOr(String fallback) {
        return valueOr(fromArea, fallback);
    }

    public String toAreaOr(String fallback) {
        return valueOr(toArea, fallback);
    }

    private static String valueOr(String translated, String fallback) {
        return translated == null || translated.isBlank() ? fallback : translated;
    }
}
