package ma.wcupatlas.modules.transport.entity;

/**
 * Frozen contract — transport modes (V2 `transport.mode` CHECK whitelist,
 * API filter `?mode=`). Never rename or remove a value; add-only.
 */
public enum TransportMode {
	TRAM,
	BUS,
	TRAIN,
	TAXI,
	WALKING
}
