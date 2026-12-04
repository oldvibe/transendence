package ma.wcupatlas.modules.restaurants.entity;

/**
 * Frozen contract — price levels (V2 `restaurants.price_level` CHECK whitelist).
 * Enum name matches the API filter param `?priceRange=`; the DB column stays
 * `price_level` per database.md. Never rename or remove a value; add-only.
 */
public enum PriceRange {
	BUDGET,
	MODERATE,
	PREMIUM
}
