package ma.wcupatlas.modules.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * Columns shared by hotels, restaurants, places and transport options.
 *
 * <p>{@code @MappedSuperclass} means that there is no {@code catalog_item} table:
 * each subclass has its own table with these columns. One shared table would
 * need many columns that stay empty, such as stars for a restaurant.
 *
 * <p>Fields that only some items have, such as the price or the rating, are in
 * the subclasses.
 */
@Getter
@Setter
@NoArgsConstructor
@MappedSuperclass
public abstract class CatalogItem extends AuditableEntity {

	@Column(nullable = false)
	private String name;

	@Column(columnDefinition = "text")
	private String description;

	@Column(name = "image_url")
	private String imageUrl;

	/** Six decimals are precise to about 11 cm. */
	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal latitude;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal longitude;

	/**
	 * False for a row whose real-world existence could not be verified (V30).
	 * It is left out of lists but stays readable by id for trips that saved it.
	 */
	@Column(nullable = false)
	private boolean listed = true;

	/**
	 * Every item belongs to one city. LAZY: the city is read only when it is used.
	 * Queries that always need it load it with {@code @EntityGraph}.
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "city_id", nullable = false)
	private City city;
}
