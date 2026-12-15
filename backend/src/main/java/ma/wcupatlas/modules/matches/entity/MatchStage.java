package ma.wcupatlas.modules.matches.entity;

/**
 * Tournament stages of the 48-team format. Part of the public API and of the
 * V1 CHECK constraint on {@code matches.stage}: never rename or remove a value.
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
