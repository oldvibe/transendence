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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "transport")
public class TransportOption extends CatalogItem {

	@Enumerated(EnumType.STRING)
	@Column(name = "mode", nullable = false)
	private TransportMode mode;

	@Column(name = "line_name")
	private String lineName;

	@Column(name = "from_area", nullable = false)
	private String fromArea;

	@Column(name = "to_area", nullable = false)
	private String toArea;

	@Column(precision = 12, scale = 2)
	private BigDecimal price;

	@Column(name = "duration_min")
	private Integer durationMin;
}
