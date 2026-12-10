package es.goldenpong.goldenpong;

import es.goldenpong.goldenpong.models.Match;
import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.MatchJsonRepository;
import es.goldenpong.goldenpong.repositories.PlayerJsonRepository;
import es.goldenpong.goldenpong.services.MatchService;
import es.goldenpong.goldenpong.services.PlayerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Matches are stored in the file set in "goldenpong.matches-file" and keep the players statistics
 * in sync. The tests use their own files, so the real players.json and matches.json are never used.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MatchTests {

    @Autowired
    private MatchJsonRepository matchRepository;

    @Autowired
    private PlayerJsonRepository playerRepository;

    @Autowired
    private MatchService matchService;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private MockMvc mockMvc;

    @Value("${goldenpong.players-file}")
    private String playersFile;

    @Value("${goldenpong.matches-file}")
    private String matchesFile;

    private Integer alphaId;
    private Integer betaId;

    @BeforeEach
    void givenTwoPlayers() throws IOException {
        // Every test starts from empty files with two players
        Files.deleteIfExists(Path.of(playersFile));
        Files.deleteIfExists(Path.of(matchesFile));
        alphaId = playerRepository.save(new Player("alpha", "pw1")).getId();
        betaId = playerRepository.save(new Player("beta", "pw2")).getId();
    }

    @Test
    void saveUpdatesPlayerStatistics() {
        matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 7, 4));

        Player alpha = playerService.getPlayer(alphaId).orElseThrow();
        Player beta = playerService.getPlayer(betaId).orElseThrow();

        assertEquals(1, alpha.getGamesWon());
        assertEquals(0, alpha.getGamesLost());
        assertEquals(7, alpha.getTotalPoints());
        assertEquals(0, beta.getGamesWon());
        assertEquals(1, beta.getGamesLost());
        assertEquals(4, beta.getTotalPoints());
    }

    @Test
    void saveRejectsScoresThatDoNotEndTheGame() {
        assertThrows(IllegalArgumentException.class,
                () -> matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 6, 6)));
        assertThrows(IllegalArgumentException.class,
                () -> matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 6, 3)));
        assertThrows(IllegalArgumentException.class,
                () -> matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 7, 6)));
        assertThrows(IllegalArgumentException.class,
                () -> matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 9, 6)));
        assertThrows(IllegalArgumentException.class,
                () -> matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, -1, 7)));

        assertTrue(matchService.getMatches().isEmpty(), "no match must be stored");
        assertEquals(0, playerService.getPlayer(alphaId).orElseThrow().getTotalPoints());
        assertEquals(0, playerService.getPlayer(betaId).orElseThrow().getTotalPoints());
    }

    @Test
    void saveAcceptsWinByTwo() {
        matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 8, 6));

        Player alpha = playerService.getPlayer(alphaId).orElseThrow();
        Player beta = playerService.getPlayer(betaId).orElseThrow();

        assertEquals(1, alpha.getGamesWon());
        assertEquals(8, alpha.getTotalPoints());
        assertEquals(1, beta.getGamesLost());
        assertEquals(6, beta.getTotalPoints());
    }

    @Test
    void deleteRevertsStatisticsAndHidesTheMatch() {
        Match saved = matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 7, 4));

        matchService.deleteMatch(saved.getId());

        assertEquals(0, playerService.getPlayer(alphaId).orElseThrow().getGamesWon());
        assertEquals(0, playerService.getPlayer(alphaId).orElseThrow().getTotalPoints());
        assertEquals(0, playerService.getPlayer(betaId).orElseThrow().getGamesLost());
        assertEquals(0, playerService.getPlayer(betaId).orElseThrow().getTotalPoints());
        assertTrue(matchService.getMatches().isEmpty(), "a deleted match must not be listed");
    }

    @Test
    void updateRecalculatesStatistics() {
        Match saved = matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 7, 4));

        // The rematch is won by beta, with the players swapped
        Match changed = new Match("2026-11-30", betaId, alphaId, 7, 3);
        changed.setId(saved.getId());
        changed.setActive(saved.getActive());
        matchService.updateMatch(changed);

        Player alpha = playerService.getPlayer(alphaId).orElseThrow();
        Player beta = playerService.getPlayer(betaId).orElseThrow();

        assertEquals(0, alpha.getGamesWon());
        assertEquals(1, alpha.getGamesLost());
        assertEquals(3, alpha.getTotalPoints());
        assertEquals(1, beta.getGamesWon());
        assertEquals(0, beta.getGamesLost());
        assertEquals(7, beta.getTotalPoints());
    }

    @Test
    void saveRejectsUnknownPlayer() {
        Match invalid = new Match("2026-11-29", alphaId, 999, 7, 4);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> matchService.saveMatch(invalid));

        assertTrue(error.getMessage().contains("999"));
        assertTrue(matchService.getMatches().isEmpty(), "the match must not be stored");
        assertEquals(0, playerService.getPlayer(alphaId).orElseThrow().getGamesWon());
    }

    @Test
    void saveRejectsSamePlayerTwice() {
        Match invalid = new Match("2026-11-29", alphaId, alphaId, 7, 4);

        assertThrows(IllegalArgumentException.class, () -> matchService.saveMatch(invalid));

        assertTrue(matchService.getMatches().isEmpty(), "the match must not be stored");
    }

    // --- HTTP layer ---

    @Test
    void postCreatesMatchAndUpdatesStatistics() throws Exception {
        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchJson(alphaId, betaId, 7, 4)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.date").value("2026-11-29"))
                .andExpect(jsonPath("$.player1_id").value(alphaId))
                .andExpect(jsonPath("$.player2_id").value(betaId))
                .andExpect(jsonPath("$.points1").value(7))
                .andExpect(jsonPath("$.points2").value(4));

        assertEquals(1, playerService.getPlayer(alphaId).orElseThrow().getGamesWon());
    }

    @Test
    void postWithUnknownPlayerAnswersBadRequest() throws Exception {
        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchJson(alphaId, 999, 7, 4)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("999")));

        assertTrue(matchService.getMatches().isEmpty(), "the match must not be stored");
    }

    @Test
    void postWithUnfinishedScoreAnswersBadRequest() throws Exception {
        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchJson(alphaId, betaId, 7, 6)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("margin")));

        assertTrue(matchService.getMatches().isEmpty(), "the match must not be stored");
    }

    @Test
    void postWithInvalidDateAnswersBadRequest() throws Exception {
        mockMvc.perform(post("/api/matches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"29-11-2026\",\"player1_id\":" + alphaId
                                + ",\"player2_id\":" + betaId + ",\"points1\":7,\"points2\":4}"))
                .andExpect(status().isBadRequest());

        assertTrue(matchService.getMatches().isEmpty(), "the match must not be stored");
    }

    @Test
    void getListsAndFindsMatches() throws Exception {
        Match saved = matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 7, 4));

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(saved.getId()));

        mockMvc.perform(get("/api/matches/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.player1_id").value(alphaId));
    }

    @Test
    void putUpdatesMatchAndDeleteRemovesIt() throws Exception {
        Match saved = matchService.saveMatch(new Match("2026-11-29", alphaId, betaId, 7, 4));

        mockMvc.perform(put("/api/matches/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchJson(betaId, alphaId, 7, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points2").value(3));

        mockMvc.perform(delete("/api/matches/" + saved.getId()))
                .andExpect(status().isNoContent());

        assertTrue(matchService.getMatches().isEmpty(), "the match must not be listed");
        assertEquals(0, playerService.getPlayer(alphaId).orElseThrow().getGamesLost());
        assertEquals(0, playerService.getPlayer(betaId).orElseThrow().getGamesWon());
    }

    private String matchJson(Integer player1Id, Integer player2Id, Integer points1, Integer points2) {
        return String.format("{\"date\":\"2026-11-29\",\"player1_id\":%d,\"player2_id\":%d,"
                + "\"points1\":%d,\"points2\":%d}", player1Id, player2Id, points1, points2);
    }

    /**
     * spring-boot-starter-security-test puts Spring Security in the test classpath, but the
     * application itself has no security. Without this chain every request would answer 403,
     * which does not happen when the application is really running.
     */
    @TestConfiguration
    static class WithoutSecurity {

        @Bean
        SecurityFilterChain permitAll(HttpSecurity http) throws Exception {
            http.csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }
    }
}
