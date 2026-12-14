package ma.wcupatlas.modules.places.dto;

import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;

/**
 * Place list filters — T6.3. Contract: GET /api/v1/places
 * ?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION (paging and sort are
 * separate request params). Unknown type value → 400, never silently dropped
 * (docs/api-conventions.md).
 */
public record PlaceQuery(UUID cityId, TypeParam type) {

	/**
	 * Wrapper so the controller can bind the raw {@code type} param without
	 * Spring's enum conversion throwing before validation — unknown values
	 * become a 400 VALIDATION_ERROR with a clear message.
	 */
	public record TypeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static TypeParam of(String value) {
			return new TypeParam(value);
		}

		/**
		 * Parses the value case-insensitively; blank → null (no filter).
		 *
		 * @throws BusinessException 400 INVALID_PLACE_TYPE for an unknown type
		 */
		public PlaceType toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return PlaceType.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_PLACE_TYPE, "Choose a supported place type.");
			}
		}
	}
}
