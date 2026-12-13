package ma.wcupatlas.modules.transport.mapper;

import ma.wcupatlas.modules.transport.dto.TransportOptionDto;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * TransportOption entity → DTO (T6.2). Runs inside the service transaction:
 * city is a LAZY ManyToOne (rule 3), flattened to its id. mode goes over
 * the wire as its STRING name (TRAM/BUS/TRAIN/TAXI/WALKING).
 */
public final class TransportOptionMapper {

	private TransportOptionMapper() {
	}

	/** List item with translated name and description; {@code translation} may be null. */
	public static TransportOptionDto toDto(TransportOption option, CatalogTranslation translation) {
		return new TransportOptionDto(option.getId(), option.getCity().getId(), option.getMode().name(),
				name(translation, option.getName()), description(translation, option.getDescription()), option.getPrice(),
				option.getLatitude(), option.getLongitude());
	}

	/** Translated name or the English fallback; {@code translation} may be null. */
	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	/** Translated description or the English fallback; {@code translation} may be null. */
	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}
}
