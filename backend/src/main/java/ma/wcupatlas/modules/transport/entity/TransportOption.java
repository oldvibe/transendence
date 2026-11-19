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
 * V2 table `transport` (owner: M3 — me). Extends {@link CatalogItem} —
 * name = human label ("Tram T1 → Stadium"), from_area/to_area give the route.
 * List-only endpoint (no detail) per the frozen contract.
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

	/** Nullable when the option is free or the price does not apply; amounts are MAD. */
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@Column(name = "duration_min", nullable = false)
	private Integer durationMin;
}
