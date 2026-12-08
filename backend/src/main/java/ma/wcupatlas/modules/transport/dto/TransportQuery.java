package ma.wcupatlas.modules.transport.dto;

import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ErrorCode;

/**
 * Transport list filters — T6.2. Contract: GET /api/v1/transport
 * ?cityId=&mode= — list-only, no pagination/sort params in the frozen
 * contract. Unknown mode value → 400 VALIDATION_ERROR, never silently
 * dropped (docs/api-conventions.md).
 */
public record TransportQuery(UUID cityId, ModeParam mode) {

	/**
	 * Wrapper so the controller can bind the raw {@code mode} param without
	 * Spring's enum conversion throwing before validation — unknown values
	 * become a 400 VALIDATION_ERROR with a clear message.
	 */
	public record ModeParam(String value) {

		public static ModeParam of(String value) {
			return new ModeParam(value);
		}

		public ma.wcupatlas.modules.transport.entity.TransportMode toEnum() {
			if (value == null || value.isBlank()) {
				return null;
			}
			try {
				return ma.wcupatlas.modules.transport.entity.TransportMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw new BusinessException(ErrorCode.INVALID_TRANSPORT_MODE, "Choose a supported transport mode.");
			}
		}
	}
}
