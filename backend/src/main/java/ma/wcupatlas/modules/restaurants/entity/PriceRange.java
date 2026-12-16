package ma.wcupatlas.modules.restaurants.entity;

/**
 * Price levels of a restaurant, also used by the filter {@code ?priceRange=}. The
 * column is called {@code price_level}.
 *
 * <p>The database stores the name of each value and refuses any other text (a
 * CHECK constraint). Add values if needed, with a migration, but never rename or
 * remove one: existing rows and the API use these names.
 */
public enum PriceRange {
	BUDGET,
	MODERATE,
	PREMIUM
}
