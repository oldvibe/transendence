package ma.wcupatlas.modules.matches.service;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.matches.dto.SquadDto;
import ma.wcupatlas.modules.matches.dto.TeamDto;
import ma.wcupatlas.modules.matches.mapper.TeamMapper;
import ma.wcupatlas.modules.matches.repository.PlayerRepository;
import ma.wcupatlas.modules.matches.repository.TeamRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TeamService {
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final CatalogLocalizationService catalogLocalizationService;

    public TeamService(TeamRepository teamRepository, PlayerRepository playerRepository,
            CatalogLocalizationService catalogLocalizationService) {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.catalogLocalizationService = catalogLocalizationService;
    }

    public TeamDto get(UUID teamId, String language) {
        return teamRepository.findById(teamId).map(team -> TeamMapper.toDto(team, translation(teamId, language)))
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));
    }

    public SquadDto squad(UUID teamId) {
        return teamRepository.findById(teamId)
                .map(team -> new SquadDto(team.getId(), team.getManager(),
                        playerRepository.findByTeamIdOrderByJerseyNumberAsc(teamId).stream()
                                .map(TeamMapper::toPlayerDto).toList()))
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));
    }

    private CatalogTranslation translation(UUID teamId, String language) {
        return catalogLocalizationService.forResources(TranslatableResource.TEAM, List.of(teamId), language).get(teamId);
    }
}
