package ma.wcupatlas.modules.transport.dto;

import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.modules.transport.entity.TransportMode;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;

/**
 * Transport list filters — T6.2: GET /api/v1/transport?cityId=&mode=
 * (paging and sort are separate request params). Unknown mode value → 400,
 * never silently dropped (docs/api-conventions.md).
 */
public record TransportQuery(UUID cityId, ModeParam mode) {

	/**
	 * Wrapper so the controller can bind the raw {@code mode} param without
	 * Spring's enum conversion throwing before validation — unknown values
	 * become a 400 VALIDATION_ERROR with a clear message.
	 */
	public record ModeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static ModeParam of(String value) {
			return new ModeParam(value);
		}

		/**
		 * Parses the value case-insensitively; blank → null (no filter).
		 *
		 * @throws BusinessException 400 INVALID_TRANSPORT_MODE for an unknown mode
		 */
		public TransportMode toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return TransportMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_TRANSPORT_MODE, "Choose a supported transport mode.");
			}
		}
	}
}
