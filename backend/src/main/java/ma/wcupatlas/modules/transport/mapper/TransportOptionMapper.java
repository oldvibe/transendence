package ma.wcupatlas.modules.transport.mapper;

import ma.wcupatlas.modules.transport.dto.TransportOptionDto;
import ma.wcupatlas.modules.transport.entity.TransportOption;

/**
 * TransportOption entity → DTO (T6.2). Runs inside the service transaction:
 * city is a LAZY ManyToOne (rule 3), flattened to id + name. mode goes over
 * the wire as its STRING name (TRAM/BUS/TRAIN/TAXI/WALK).
 */
public final class TransportOptionMapper {

	private TransportOptionMapper() {
	}

	public static TransportOptionDto toDto(TransportOption option) {
		return new TransportOptionDto(option.getId(), option.getName(), option.getMode().name(),
				option.getLineName(), option.getFromArea(), option.getToArea(), option.getPrice(),
				option.getDurationMin(), option.getLatitude(), option.getLongitude(),
				option.getCity().getId(), option.getCity().getName());
	}
}
