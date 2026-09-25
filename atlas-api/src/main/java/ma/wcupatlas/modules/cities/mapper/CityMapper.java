package ma.wcupatlas.modules.cities.mapper;

import ma.wcupatlas.modules.cities.dto.CityDetailDto;
import ma.wcupatlas.modules.cities.dto.CityDto;
import ma.wcupatlas.modules.cities.entity.City;

/**
 * City entity → DTO. Called inside the service transaction so the lazy
 * fields are loaded before the entity leaves the session.
 */
public final class CityMapper {

	private CityMapper() {
	}

	public static CityDto toDto(City city) {
		return new CityDto(city.getId(), city.getName(), city.getSlug(), city.getStadiumName(),
				city.getStadiumCapacity(), city.getLat(), city.getLon());
	}

	public static CityDetailDto toDetailDto(City city) {
		return new CityDetailDto(city.getId(), city.getName(), city.getSlug(), city.getStadiumName(),
				city.getStadiumCapacity(), city.getLat(), city.getLon(), city.getDescription());
	}
}
