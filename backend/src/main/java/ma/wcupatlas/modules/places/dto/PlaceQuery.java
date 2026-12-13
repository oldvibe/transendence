package ma.wcupatlas.modules.places.dto;

import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ErrorCode;

/**
 * Place list filters — T6.3. Contract: GET /api/v1/places
 * ?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION — no pagination/sort params
 * in the frozen contract. Unknown type value → 400 VALIDATION_ERROR, never
 * silently dropped (docs/api-conventions.md).
 */
public record PlaceQuery(UUID cityId, TypeParam type) {

	/**
	 * Wrapper so the controller can bind the raw {@code type} param without
	 * Spring's enum conversion throwing before validation — unknown values
	 * become a 400 VALIDATION_ERROR with a clear message.
	 */
	public record TypeParam(String value) {

		public static TypeParam of(String value) {
			return new TypeParam(value);
		}

		public ma.wcupatlas.modules.places.entity.PlaceType toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return ma.wcupatlas.modules.places.entity.PlaceType.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_PLACE_TYPE, "Choose a supported place type.");
			}
		}
	}
}
