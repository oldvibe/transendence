package ma.wcupatlas.modules.matches.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.shared.entity.AuditableEntity;

/** A compact team reference for the catalog match contract. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "teams")
public class Team extends AuditableEntity {

	@Column(nullable = false)
	private String name;

	@Column(name = "official_name", nullable = false)
	private String officialName;

	@Column
	private String nickname;

	@Column(nullable = false)
	private String manager;

	@Column(name = "country_code", nullable = false, length = 3, unique = true)
	private String countryCode;
}
