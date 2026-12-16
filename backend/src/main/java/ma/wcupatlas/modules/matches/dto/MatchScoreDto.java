package ma.wcupatlas.modules.matches.dto;

/** Goals per side; the whole score is null in {@link MatchDto} until one is recorded. */
public record MatchScoreDto(Integer home, Integer away) {
}
