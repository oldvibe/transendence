package ma.wcupatlas.modules.transport.entity;

/**
 * Kinds of transport, also used by the filter {@code ?mode=}.
 *
 * <p>The database stores the name of each value and refuses any other text (a
 * CHECK constraint). Add values if needed, with a migration, but never rename or
 * remove one: existing rows and the API use these names.
 */
public enum TransportMode {
	TRAM,
	BUS,
	TRAIN,
	TAXI,
	WALKING
}
