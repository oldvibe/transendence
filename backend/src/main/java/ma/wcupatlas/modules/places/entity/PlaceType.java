package ma.wcupatlas.modules.places.entity;

/**
 * Frozen contract — place types (V2 `places.type` CHECK whitelist,
 * API filter `?type=ATTRACTION|FAN_ZONE|EVENT|STATION`).
 * Never rename or remove a value; add-only.
 */
public enum PlaceType {
	ATTRACTION,
	FAN_ZONE,
	EVENT,
	STATION
}
