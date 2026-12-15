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

	/** List item: English values with translated name/stadium when {@code translation} has them. */
	public static CityDto toDto(City city, CatalogTranslation translation, long matchCount) {
		return new CityDto(city.getId(), CatalogTranslation.nameOr(translation, city.getName()), city.getSlug(),
				CatalogTranslation.stadiumNameOr(translation, city.getStadiumName()),
				city.getStadiumCapacity(), matchCount, city.getLat(), city.getLon(), city.getImageUrl());
	}

	/** Detail view: the list fields plus the (translated) long description. */
	public static CityDetailDto toDetailDto(City city, CatalogTranslation translation, long matchCount) {
		return new CityDetailDto(city.getId(), CatalogTranslation.nameOr(translation, city.getName()), city.getSlug(),
				CatalogTranslation.stadiumNameOr(translation, city.getStadiumName()),
				city.getStadiumCapacity(), matchCount, city.getLat(), city.getLon(), city.getImageUrl(),
				CatalogTranslation.descriptionOr(translation, city.getDescription()),
				city.getStadiumLat(), city.getStadiumLon(), city.getStadiumStatus());
	}
}
