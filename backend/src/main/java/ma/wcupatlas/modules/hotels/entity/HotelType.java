package ma.wcupatlas.modules.hotels.entity;

/**
 * Frozen contract — hotel/accommodation types (V2 `hotels.type` CHECK whitelist).
 * Values per database.md V2 table spec. Never rename or remove a value; add-only.
 */
public enum HotelType {
	HOTEL,
	RIAD,
	APARTMENT,
	HOSTEL
}
