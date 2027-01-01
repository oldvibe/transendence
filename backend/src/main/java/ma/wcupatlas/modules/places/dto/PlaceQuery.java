package ma.wcupatlas.modules.places.dto;

import java.util.UUID;
import ma.wcupatlas.modules.catalog.CatalogFilterEnums;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;

public record PlaceQuery(UUID cityId, TypeParam type) {

	public record TypeParam(String value) {

		public static TypeParam of(String value) {
			return new TypeParam(value);
		}

		public PlaceType toEnum() {
			return CatalogFilterEnums.parse(PlaceType.class, value, ErrorCode.INVALID_PLACE_TYPE,
					"Choose a supported place type.");
		}
	}
}
