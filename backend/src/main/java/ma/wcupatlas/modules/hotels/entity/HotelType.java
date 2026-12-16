package ma.wcupatlas.modules.hotels.entity;

/**
 * Kinds of accommodation, also used by the filter {@code ?type=}.
 *
 * <p>The database stores the name of each value and refuses any other text (a
 * CHECK constraint). Add values if needed, with a migration, but never rename or
 * remove one: existing rows and the API use these names.
 */
public enum HotelType {
	HOTEL,
	RIAD,
	APARTMENT,
	HOSTEL
}
