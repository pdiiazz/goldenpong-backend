package es.goldenpong.goldenpong;

import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.MatchRepository;
import es.goldenpong.goldenpong.repositories.PlayerRepository;
import es.goldenpong.goldenpong.services.PlayerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PlayerTests {

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void cleanDatabase() {
        matchRepository.deleteAll();
        playerRepository.deleteAll();
    }

    // --- Service layer ---

    @Test
    void saveTrimsAndLowercasesNameAndInitializesStats() {
        Player saved = playerService.savePlayer(new Player("  Pablo  ", "secret"));

        assertNotNull(saved.getId());
        assertEquals("pablo", saved.getName());
        assertTrue(saved.getActive());
        assertEquals(0, saved.getGamesWon());
        assertEquals(0, saved.getGamesLost());
        assertEquals(0, saved.getTotalPoints());
        assertEquals("pablo", playerRepository.findByIdAndActiveTrue(saved.getId()).orElseThrow().getName());
    }

    @Test
    void saveRejectsCaseInsensitiveDuplicateActiveName() {
        playerService.savePlayer(new Player("pablo", "pw1"));

        assertThrows(IllegalArgumentException.class,
                () -> playerService.savePlayer(new Player("  PABLO  ", "pw2")));
        assertEquals(1, playerRepository.findByActiveTrue().size());
    }

    @Test
    void softDeleteAllowsReusingNicknameMultipleTimes() {
        Player first = playerService.savePlayer(new Player("alice", "pw1"));
        playerService.deletePlayer(first.getId());

        assertTrue(playerService.getPlayer(first.getId()).isEmpty());
        assertTrue(playerService.getPlayers().isEmpty());
        assertFalse(playerService.getPlayerIncludingInactive(first.getId()).orElseThrow().getActive());

        Player second = playerService.savePlayer(new Player("ALICE", "pw2"));
        assertEquals("alice", second.getName());
        playerService.deletePlayer(second.getId());

        Player third = playerService.savePlayer(new Player("  Alice  ", "pw3"));
        assertEquals("alice", third.getName());
        assertEquals(1, playerService.getPlayers().size());
    }

    @Test
    void updatePreservesStatsAndNormalizesName() {
        Player saved = playerService.savePlayer(new Player("alpha", "pw1"));
        saved.setGamesWon(3);
        saved.setGamesLost(1);
        saved.setTotalPoints(25);
        playerService.updatePlayerStats(saved);

        Player renameRequest = new Player("  ALPHA_NEW  ", "pw2");
        renameRequest.setId(saved.getId());
        Player updated = playerService.updatePlayer(renameRequest);

        assertEquals(saved.getId(), updated.getId());
        assertEquals("alpha_new", updated.getName());
        assertEquals("pw2", updated.getPasswordHash());
        assertEquals(3, updated.getGamesWon());
        assertEquals(1, updated.getGamesLost());
        assertEquals(25, updated.getTotalPoints());
    }

    // --- HTTP layer ---

    @Test
    void crudEndpointsWorkAndNeverExposePasswordHash() throws Exception {
        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Pablo  \",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("pablo"))
                .andExpect(jsonPath("$.games_won").value(0))
                .andExpect(jsonPath("$.games_lost").value(0))
                .andExpect(jsonPath("$.total_points").value(0))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.password_hash").doesNotExist());

        Integer id = playerRepository.findByActiveTrue().getFirst().getId();

        mockMvc.perform(get("/api/players"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("pablo"))
                .andExpect(jsonPath("$[0].password_hash").doesNotExist());

        mockMvc.perform(get("/api/players/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("pablo"))
                .andExpect(jsonPath("$.password_hash").doesNotExist());

        mockMvc.perform(delete("/api/players/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/players"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/players/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void postAndPutRejectCaseInsensitiveDuplicateActiveNameWithBadRequest() throws Exception {
        Player pablo = playerService.savePlayer(new Player("pablo", "pw1"));
        Player maria = playerService.savePlayer(new Player("maria", "pw2"));

        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"PABLO\",\"password\":\"pw3\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/players/" + maria.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  PABLO  \",\"password\":\"pw3\"}"))
                .andExpect(status().isBadRequest());

        assertEquals("pablo", playerService.getPlayer(pablo.getId()).orElseThrow().getName());
        assertEquals("maria", playerService.getPlayer(maria.getId()).orElseThrow().getName());
    }

    @Test
    void putAllowsOwnNameNormalizesCaseAndKeepsPasswordWhenBlankOrOmitted() throws Exception {
        Player pablo = playerService.savePlayer(new Player("pablo", "originalPw"));
        pablo.setGamesWon(2);
        pablo.setTotalPoints(14);
        playerService.updatePlayerStats(pablo);

        // Same name (different case) + blank password -> preserves password and stats
        mockMvc.perform(put("/api/players/" + pablo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  PABLO  \",\"password\":\"   \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("pablo"))
                .andExpect(jsonPath("$.games_won").value(2))
                .andExpect(jsonPath("$.total_points").value(14))
                .andExpect(jsonPath("$.password_hash").doesNotExist());

        assertEquals("originalPw", playerRepository.findByIdAndActiveTrue(pablo.getId()).orElseThrow().getPasswordHash());

        // New name (uppercase with spaces) + omitted password -> preserves password
        mockMvc.perform(put("/api/players/" + pablo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Pablito  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("pablito"))
                .andExpect(jsonPath("$.password_hash").doesNotExist());

        assertEquals("originalPw", playerRepository.findByIdAndActiveTrue(pablo.getId()).orElseThrow().getPasswordHash());
    }

    @Test
    void verifyPasswordReturnsOkUnauthorizedOrNotFound() throws Exception {
        Player alice = playerService.savePlayer(new Player("alice", "secret"));

        mockMvc.perform(post("/api/players/" + alice.getId() + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("alice"))
                .andExpect(jsonPath("$.password_hash").doesNotExist());

        mockMvc.perform(post("/api/players/" + alice.getId() + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/players/99999/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"secret\"}"))
                .andExpect(status().isNotFound());

        playerService.deletePlayer(alice.getId());

        mockMvc.perform(post("/api/players/" + alice.getId() + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"secret\"}"))
                .andExpect(status().isNotFound());
    }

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
