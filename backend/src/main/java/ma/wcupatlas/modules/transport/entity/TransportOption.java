package ma.wcupatlas.modules.transport.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.catalog.entity.CatalogItem;

/**
 * One row of {@code transport}; the shared columns are in {@link CatalogItem}.
 * The name is the text that visitors see, for example "Tram T1 → Stadium".
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "transport")
public class TransportOption extends CatalogItem {

	@Enumerated(EnumType.STRING)
	@Column(name = "mode", nullable = false)
	private TransportMode mode;

	/** Nullable — taxis/walk have no line name. */
	@Column(name = "line_name")
	private String lineName;

	@Column(name = "from_area", nullable = false)
	private String fromArea;

	@Column(name = "to_area", nullable = false)
	private String toArea;

	/** Single fare in MAD; null when no reliable source gives one. */
	@Column(precision = 12, scale = 2)
	private BigDecimal price;

	/** Null when unknown. */
	@Column(name = "duration_min")
	private Integer durationMin;
}
