package ma.wcupatlas.modules.places.entity;

/**
 * Kinds of places, also used by the filter {@code ?type=}.
 *
 * <p>The database stores the name of each value and refuses any other text (a
 * CHECK constraint). Add values if needed, with a migration, but never rename or
 * remove one: existing rows and the API use these names.
 */
public enum PlaceType {
	ATTRACTION,
	FAN_ZONE,
	EVENT,
	STATION
}
