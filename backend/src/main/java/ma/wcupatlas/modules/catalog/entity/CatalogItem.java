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

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal latitude;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal longitude;

	@Column(nullable = false)
	private boolean listed = true;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "city_id", nullable = false)
	private City city;
}
