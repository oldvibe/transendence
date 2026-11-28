package ma.wcupatlas.modules.cities.mapper;

import ma.wcupatlas.modules.cities.dto.CityDetailDto;
import ma.wcupatlas.modules.cities.dto.CityDto;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * City entity → DTO. Called inside the service transaction so the lazy
 * fields are loaded before the entity leaves the session.
 */
public final class CityMapper {

	private CityMapper() {
	}

	public static CityDto toDto(City city, CatalogTranslation translation, long matchCount) {
		return new CityDto(city.getId(), name(translation, city.getName()), city.getSlug(), stadiumName(translation, city.getStadiumName()),
				city.getStadiumCapacity(), matchCount, city.getLat(), city.getLon(), city.getImageUrl());
	}

	public static CityDetailDto toDetailDto(City city, CatalogTranslation translation, long matchCount) {
		return new CityDetailDto(city.getId(), name(translation, city.getName()), city.getSlug(), stadiumName(translation, city.getStadiumName()),
				city.getStadiumCapacity(), matchCount, city.getLat(), city.getLon(), city.getImageUrl(), description(translation, city.getDescription()));
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	private static String stadiumName(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.stadiumNameOr(fallback);
	}

	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}
}
