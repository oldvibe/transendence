package ma.wcupatlas.modules.matches.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.matches.entity.Player;
import ma.wcupatlas.modules.matches.entity.PlayerPosition;
import ma.wcupatlas.modules.matches.entity.Team;
import ma.wcupatlas.modules.matches.repository.PlayerRepository;
import ma.wcupatlas.modules.matches.repository.TeamRepository;
import ma.wcupatlas.modules.matches.service.TeamService;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = TeamController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({TeamService.class, ApiLanguageResolver.class})
class TeamControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private TeamRepository teamRepository;
    @MockitoBean
    private PlayerRepository playerRepository;
    @MockitoBean
    private CatalogLocalizationService catalogLocalizationService;

    private final UUID teamId = UUID.randomUUID();
    private Team team;

    @BeforeEach
    void setUp() {
        team = team(teamId);
        when(catalogLocalizationService.forResources(any(), any(), any())).thenReturn(java.util.Map.of());
        when(teamRepository.findById(teamId)).thenReturn(Optional.of(team));
    }

    @Test
    void teamDetailReturnsFullContractShape() throws Exception {
        mockMvc.perform(get("/api/v1/teams/{teamId}", teamId).param("lang", "fr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(teamId.toString()))
                .andExpect(jsonPath("$.name").value("Morocco"))
                .andExpect(jsonPath("$.officialName").value("Morocco national football team"))
                .andExpect(jsonPath("$.nickname").value("Atlas Lions"))
                .andExpect(jsonPath("$.countryCode").value("MAR"));
    }

    @Test
    void squadUsesPlayerCodesAndStats() throws Exception {
        Player player = new Player();
        UUID playerId = UUID.randomUUID();
        ReflectionTestUtils.setField(player, "id", playerId);
        player.setTeam(team);
        player.setName("Example Player");
        player.setJerseyNumber(7);
        player.setPosition(PlayerPosition.FORWARD);
        player.setGoals(2);
        player.setAssists(1);
        when(playerRepository.findByTeamIdOrderByJerseyNumberAsc(teamId)).thenReturn(List.of(player));

        mockMvc.perform(get("/api/v1/teams/{teamId}/squad", teamId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamId").value(teamId.toString()))
                .andExpect(jsonPath("$.manager").value("Walid Regragui"))
                .andExpect(jsonPath("$.players[0].id").value(playerId.toString()))
                .andExpect(jsonPath("$.players[0].position").value("FORWARD"))
                .andExpect(jsonPath("$.players[0].stats.goals").value(2));
    }

    @Test
    void unknownTeamUsesStandardNotFoundResponse() throws Exception {
        UUID unknown = UUID.randomUUID();
        when(teamRepository.findById(unknown)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/teams/{teamId}", unknown))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private static Team team(UUID id) {
        Team team = new Team();
        ReflectionTestUtils.setField(team, "id", id);
        team.setName("Morocco");
        team.setOfficialName("Morocco national football team");
        team.setNickname("Atlas Lions");
        team.setManager("Walid Regragui");
        team.setCountryCode("MAR");
        return team;
    }
}
