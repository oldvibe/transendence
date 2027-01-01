package ma.wcupatlas.modules.transport.dto;

import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterEnums;
import ma.wcupatlas.modules.transport.entity.TransportMode;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;

public record TransportQuery(UUID cityId, ModeParam mode) {

	public record ModeParam(String value) {

		public static ModeParam of(String value) {
			return new ModeParam(value);
		}

		public TransportMode toEnum() {
			return CatalogFilterEnums.parse(TransportMode.class, value, ErrorCode.INVALID_TRANSPORT_MODE,
					"Choose a supported transport mode.");
		}
	}
}
