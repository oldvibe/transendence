package ma.wcupatlas.modules.transport.mapper;

import ma.wcupatlas.modules.transport.dto.TransportOptionDto;
import ma.wcupatlas.modules.transport.entity.TransportOption;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Transport option entity → DTO. The service calls it inside its transaction, because the
 * city is loaded lazily. The entity itself is never sent to the client, so a
 * change in the database does not change the API by accident.
 */
public final class TransportOptionMapper {

	private TransportOptionMapper() {
	}

	/** List item with translated name and description; {@code translation} may be null. */
	public static TransportOptionDto toDto(TransportOption option, CatalogTranslation translation) {
		return new TransportOptionDto(option.getId(), option.getCity().getId(), option.getMode().name(),
				CatalogTranslation.nameOr(translation, option.getName()),
				CatalogTranslation.descriptionOr(translation, option.getDescription()), option.getPrice(),
				option.getLatitude(), option.getLongitude());
	}
}
