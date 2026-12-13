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
		return new CityDto(city.getId(), name(translation, city.getName()), city.getSlug(), stadiumName(translation, city.getStadiumName()),
				city.getStadiumCapacity(), matchCount, city.getLat(), city.getLon(), city.getImageUrl());
	}

	/** Detail view: the list fields plus the (translated) long description. */
	public static CityDetailDto toDetailDto(City city, CatalogTranslation translation, long matchCount) {
		return new CityDetailDto(city.getId(), name(translation, city.getName()), city.getSlug(), stadiumName(translation, city.getStadiumName()),
				city.getStadiumCapacity(), matchCount, city.getLat(), city.getLon(), city.getImageUrl(), description(translation, city.getDescription()));
	}

	/** Translated name or the English fallback; {@code translation} may be null. */
	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	/** Translated stadium name or the English fallback; {@code translation} may be null. */
	private static String stadiumName(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.stadiumNameOr(fallback);
	}

	/** Translated description or the English fallback; {@code translation} may be null. */
	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}
}
