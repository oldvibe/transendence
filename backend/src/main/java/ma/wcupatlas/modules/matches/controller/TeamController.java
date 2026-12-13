package ma.wcupatlas.modules.matches.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import ma.wcupatlas.modules.matches.dto.SquadDto;
import ma.wcupatlas.modules.matches.dto.TeamDto;
import ma.wcupatlas.modules.matches.service.TeamService;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public team reads. Squads are intentionally never embedded in match lists. */
@RestController
@RequestMapping("/api/v1/teams")
@Tag(name = "Teams", description = "Teams and their squads")
public class TeamController {
    private final TeamService teamService;
    private final ApiLanguageResolver languageResolver;

    public TeamController(TeamService teamService, ApiLanguageResolver languageResolver) {
        this.teamService = teamService;
        this.languageResolver = languageResolver;
    }

    /** GET /api/v1/teams/{teamId} → team with its name in the requested language; 404 unknown id. */
    @GetMapping("/{teamId}")
    @Operation(summary = "Team detail")
    public TeamDto get(@PathVariable UUID teamId, @RequestParam(required = false) String lang) {
        return teamService.get(teamId, languageResolver.resolve(lang));
    }

    /** GET /api/v1/teams/{teamId}/squad → manager and players in jersey-number order; 404 unknown id. */
    @GetMapping("/{teamId}/squad")
    @Operation(summary = "Team squad")
    public SquadDto squad(@PathVariable UUID teamId) {
        return teamService.squad(teamId);
    }
}
