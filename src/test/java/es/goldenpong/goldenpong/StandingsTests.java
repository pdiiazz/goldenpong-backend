package es.goldenpong.goldenpong;

import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.MatchRepository;
import es.goldenpong.goldenpong.repositories.PlayerRepository;
import es.goldenpong.goldenpong.services.StandingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CSV standings are built from active players stored in the isolated H2 in-memory relational database.
 */
@SpringBootTest
@AutoConfigureMockMvc
class StandingsTests {

    private static final String POINTS_HEADER = "position,name,total_points";
    private static final String WINS_HEADER = "position,name,games_won,games_lost";

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private PlayerRepository repository;

    @Autowired
    private StandingsService standingsService;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void emptyPlayers() {
        matchRepository.deleteAll();
        repository.deleteAll();
    }

    @Test
    void pointsCsvOrdersByPointsThenWinsThenName() {
        save("charlie", 20, 4, 1);
        save("alpha", 30, 5, 0);
        save("bravo", 10, 1, 5);
        save("delta", 20, 7, 0);

        assertEquals(
                POINTS_HEADER + "\r\n"
                        + "1,alpha,30\r\n"
                        + "2,delta,20\r\n"
                        + "3,charlie,20\r\n"
                        + "4,bravo,10\r\n",
                standingsService.pointsCsv());
    }

    @Test
    void tiedPlayersSharePositionAndNameOrdersThem() {
        save("bravo", 20, 4, 1);
        save("charlie", 20, 4, 1);
        save("alpha", 30, 5, 0);
        save("delta", 10, 1, 5);

        assertEquals(
                POINTS_HEADER + "\r\n"
                        + "1,alpha,30\r\n"
                        + "2,bravo,20\r\n"
                        + "2,charlie,20\r\n"
                        + "4,delta,10\r\n",
                standingsService.pointsCsv());
    }

    @Test
    void winsCsvOrdersByWinsThenPointsThenName() {
        save("alpha", 50, 3, 2);
        save("bravo", 30, 5, 0);
        save("charlie", 40, 5, 1);
        save("delta", 60, 1, 5);

        assertEquals(
                WINS_HEADER + "\r\n"
                        + "1,charlie,5,1\r\n"
                        + "2,bravo,5,0\r\n"
                        + "3,alpha,3,2\r\n"
                        + "4,delta,1,5\r\n",
                standingsService.winsCsv());
    }

    @Test
    void playersWithoutGamesAreRankedLast() {
        save("alpha", 30, 5, 0);
        save("zero", 0, 0, 0);
        save("beta", 10, 1, 0);

        assertEquals(
                POINTS_HEADER + "\r\n"
                        + "1,alpha,30\r\n"
                        + "2,beta,10\r\n"
                        + "3,zero,0\r\n",
                standingsService.pointsCsv());
    }

    @Test
    void cutoffKeepsExactlyTwentyRowsAndUsesNameToBreakTies() {
        for (int i = 1; i <= 22; i++) {
            save(String.format("player%02d", i), 10, 2, 0);
        }

        String csv = standingsService.pointsCsv();
        String[] lines = csv.split("\r\n");

        assertEquals(21, lines.length, "header plus exactly 20 players");
        assertEquals(POINTS_HEADER, lines[0]);
        assertEquals("1,player01,10", lines[1]);
        assertEquals("1,player20,10", lines[20]);
        assertFalse(csv.contains("player21"));
        assertFalse(csv.contains("player22"));
    }

    @Test
    void csvQuotesNamesWithCommasAndQuotes() {
        save("Doe, \"John\"", 5, 1, 0);
        save("plain", 1, 0, 1);

        assertEquals(
                POINTS_HEADER + "\r\n"
                        + "1,\"Doe, \"\"John\"\"\",5\r\n"
                        + "2,plain,1\r\n",
                standingsService.pointsCsv());
    }

    @Test
    void emptyStandingsOnlyContainTheHeader() {
        assertEquals(POINTS_HEADER + "\r\n", standingsService.pointsCsv());
        assertEquals(WINS_HEADER + "\r\n", standingsService.winsCsv());
    }

    // --- HTTP layer ---

    @Test
    void inactivePlayersAreExcludedFromStandings() {
        save("alpha", 30, 5, 0);
        Player inactive = new Player("ghost", "pw");
        inactive.setTotalPoints(99);
        inactive.setGamesWon(10);
        inactive.setActive(false);
        repository.save(inactive);

        String csv = standingsService.pointsCsv();
        assertFalse(csv.startsWith("\uFEFF"), "CSV must be UTF-8 without BOM");
        assertEquals(POINTS_HEADER + "\r\n1,alpha,30\r\n", csv);
    }

    @Test
    void pointsEndpointDownloadsCsvAttachment() throws Exception {
        save("alpha", 30, 5, 0);

        mockMvc.perform(get("/api/standings/points"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("standings-points.csv")))
                .andExpect(content().string(POINTS_HEADER + "\r\n1,alpha,30\r\n"));
    }

    @Test
    void winsEndpointDownloadsCsvAttachment() throws Exception {
        save("alpha", 30, 5, 0);

        mockMvc.perform(get("/api/standings/wins"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("standings-wins.csv")))
                .andExpect(content().string(WINS_HEADER + "\r\n1,alpha,5,0\r\n"));
    }

    @Test
    void emptyEndpointAnswersHeaderOnlyWithOk() throws Exception {
        mockMvc.perform(get("/api/standings/points"))
                .andExpect(status().isOk())
                .andExpect(content().string(POINTS_HEADER + "\r\n"));
    }

    private void save(String name, int points, int won, int lost) {
        Player player = new Player(name, "pw");
        player.setTotalPoints(points);
        player.setGamesWon(won);
        player.setGamesLost(lost);
        repository.save(player);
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
