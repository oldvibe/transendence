package ma.wcupatlas.modules.matches.entity;

/**
 * Frozen contract — values agreed for the 48-team / 104-match 2030 format.
 * Stored as TEXT with a CHECK whitelist in V1 (owner: M1 — M3 must send this
 * list to M1 before V1 is filled). Never rename or remove a value; add-only.
 */
public enum MatchStage {
	GROUP_STAGE,
	ROUND_OF_32,
	ROUND_OF_16,
	QUARTER_FINAL,
	SEMI_FINAL,
	THIRD_PLACE,
	FINAL
}
