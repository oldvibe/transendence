package ma.wcupatlas.modules.places.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.catalog.entity.CatalogItem;

/** One row of {@code places}; the shared columns are in {@link CatalogItem}. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "places")
public class Place extends CatalogItem {

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false)
	private PlaceType type;

	@Column
	private String address;

	@Column(name = "starts_at")
	private Instant startsAt;

	@Column(name = "ends_at")
	private Instant endsAt;
}
