package ma.wcupatlas.modules.places.dto;

import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterEnums;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;

/** Filters of the place list, both optional. Paging and sorting are separate parameters. */
public record PlaceQuery(UUID cityId, TypeParam type) {

	/** Raw {@code type} request value; see {@link CatalogFilterEnums#parse} for why it stays text. */
	public record TypeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static TypeParam of(String value) {
			return new TypeParam(value);
		}

		/**
		 * The place type, or null when the filter was not sent.
		 *
		 * @throws BusinessException 400 INVALID_PLACE_TYPE for an unknown type
		 */
		public PlaceType toEnum() {
			return CatalogFilterEnums.parse(PlaceType.class, value, ErrorCode.INVALID_PLACE_TYPE,
					"Choose a supported place type.");
		}
	}
}
