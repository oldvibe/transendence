package ma.wcupatlas.modules.transport.mapper;

import ma.wcupatlas.modules.transport.dto.TransportOptionDto;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * TransportOption entity → DTO (T6.2). Runs inside the service transaction:
 * city is a LAZY ManyToOne (rule 3), flattened to id + name. mode goes over
 * the wire as its STRING name (TRAM/BUS/TRAIN/TAXI/WALK).
 */
public final class TransportOptionMapper {

	private TransportOptionMapper() {
	}

	public static TransportOptionDto toDto(TransportOption option, CatalogTranslation translation, CatalogTranslation cityTranslation) {
		return new TransportOptionDto(option.getId(), name(translation, option.getName()), option.getMode().name(),
				lineName(translation, option.getLineName()), fromArea(translation, option.getFromArea()), toArea(translation, option.getToArea()), option.getPrice(),
				option.getDurationMin(), option.getLatitude(), option.getLongitude(),
				option.getCity().getId(), name(cityTranslation, option.getCity().getName()));
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	private static String lineName(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.lineNameOr(fallback);
	}

	private static String fromArea(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.fromAreaOr(fallback);
	}

	private static String toArea(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.toAreaOr(fallback);
	}
}
