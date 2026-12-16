package ma.wcupatlas.modules.transport.dto;

import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterEnums;
import ma.wcupatlas.modules.transport.entity.TransportMode;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;

/** Filters of the transport list, both optional. Paging and sorting are separate parameters. */
public record TransportQuery(UUID cityId, ModeParam mode) {

	/** Raw {@code mode} request value; see {@link CatalogFilterEnums#parse} for why it stays text. */
	public record ModeParam(String value) {

		/** Wraps the raw request value (may be null). */
		public static ModeParam of(String value) {
			return new ModeParam(value);
		}

		/**
		 * The transport mode, or null when the filter was not sent.
		 *
		 * @throws BusinessException 400 INVALID_TRANSPORT_MODE for an unknown mode
		 */
		public TransportMode toEnum() {
			return CatalogFilterEnums.parse(TransportMode.class, value, ErrorCode.INVALID_TRANSPORT_MODE,
					"Choose a supported transport mode.");
		}
	}
}
