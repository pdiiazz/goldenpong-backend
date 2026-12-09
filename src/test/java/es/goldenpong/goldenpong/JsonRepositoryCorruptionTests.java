package es.goldenpong.goldenpong;

import es.goldenpong.goldenpong.models.Match;
import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.MatchJsonRepository;
import es.goldenpong.goldenpong.repositories.PlayerJsonRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class JsonRepositoryCorruptionTests {

    @TempDir
    Path tempDir;

    @Autowired
    private MockMvc mockMvc;

    @Value("${goldenpong.players-file}")
    private String playersFile;

    @Value("${goldenpong.matches-file}")
    private String matchesFile;

    @BeforeEach
    @AfterEach
    void cleanSpringTestFiles() throws IOException {
        Path pFile = Path.of(playersFile);
        Path mFile = Path.of(matchesFile);
        Files.deleteIfExists(pFile);
        Files.deleteIfExists(pFile.resolveSibling(pFile.getFileName() + ".bak"));
        Files.deleteIfExists(mFile);
        Files.deleteIfExists(mFile.resolveSibling(mFile.getFileName() + ".bak"));
    }

    @Test
    void playerRepositoryRecoversOnStartupAndKeepsBackupInSameFolder() throws IOException {
        Path file = tempDir.resolve("players.json");
        Path backup = tempDir.resolve("players.json.bak");
        Files.writeString(file, "{broken_json");

        PlayerJsonRepository repo = new PlayerJsonRepository(file.toString());

        assertTrue(repo.findAll().isEmpty());
        assertTrue(Files.exists(file));
        assertEquals("[]", Files.readString(file));
        assertTrue(Files.exists(backup));
        assertEquals("{broken_json", Files.readString(backup));
    }

    @Test
    void playerRepositoryRecoversAtRuntimeResetsIdsAndOverwritesPreviousBackup() throws IOException {
        Path file = tempDir.resolve("players.json");
        Path backup = tempDir.resolve("players.json.bak");
        PlayerJsonRepository repo = new PlayerJsonRepository(file.toString());

        repo.save(new Player("alpha", "pw1"));
        Player second = repo.save(new Player("beta", "pw2"));
        assertEquals(2, second.getId());

        // First runtime corruption
        Files.writeString(file, "corruption_1");
        Player afterFirstRecovery = repo.save(new Player("gamma", "pw3"));

        assertEquals(1, afterFirstRecovery.getId(), "IDs must restart from 1 after recreating the file");
        assertEquals("corruption_1", Files.readString(backup));

        // Second runtime corruption overwrites .bak without creating extra files
        Files.writeString(file, "corruption_2");
        assertTrue(repo.findAll().isEmpty());
        assertEquals("corruption_2", Files.readString(backup));
        try (var stream = Files.list(tempDir)) {
            List<Path> filesInFolder = stream.toList();
            assertEquals(2, filesInFolder.size(), "only players.json and players.json.bak must exist");
        }
    }

    @Test
    void playerRepositoryTreatsIncompleteObjectsAsCorruptButAllowsEmptyFile() throws IOException {
        Path file = tempDir.resolve("players.json");
        Path backup = tempDir.resolve("players.json.bak");
        PlayerJsonRepository repo = new PlayerJsonRepository(file.toString());

        // Empty file (0 bytes) is normal, not corrupt
        Files.writeString(file, "");
        assertTrue(repo.findAll().isEmpty());
        assertFalse(Files.exists(backup));

        // Empty JSON object {} has null id and null name -> corrupt
        Files.writeString(file, "{}");
        assertTrue(repo.findAll().isEmpty());
        assertTrue(Files.exists(backup));
        assertEquals("{}", Files.readString(backup));

        // Null numeric counter -> corrupt
        Files.writeString(file, "[{\"id\":1,\"name\":\"alpha\",\"games_won\":null}]");
        assertTrue(repo.findAll().isEmpty());
        assertEquals("[]", Files.readString(file));
    }

    @Test
    void matchRepositoryRecoversIndependentlyWithoutTouchingPlayersFile() throws IOException {
        Path pFile = tempDir.resolve("players.json");
        Path mFile = tempDir.resolve("matches.json");
        Path mBackup = tempDir.resolve("matches.json.bak");

        PlayerJsonRepository playerRepo = new PlayerJsonRepository(pFile.toString());
        MatchJsonRepository matchRepo = new MatchJsonRepository(mFile.toString());

        Player p1 = playerRepo.save(new Player("alpha", "pw1"));
        Player p2 = playerRepo.save(new Player("beta", "pw2"));
        matchRepo.save(new Match("2026-12-06", p1.getId(), p2.getId(), 11, 5));
        Match secondMatch = matchRepo.save(new Match("2026-12-06", p1.getId(), p2.getId(), 11, 7));
        assertEquals(2, secondMatch.getId());

        // Corrupt only matches.json (incomplete object missing points)
        String brokenMatchJson = "[{\"id\":1,\"date\":\"2026-12-06\"}]";
        Files.writeString(mFile, brokenMatchJson);

        assertTrue(matchRepo.findAll().isEmpty());
        assertTrue(Files.exists(mBackup));
        assertEquals(brokenMatchJson, Files.readString(mBackup));
        assertEquals("[]", Files.readString(mFile));

        // Next match ID restarts at 1 and players.json stays untouched
        Match newMatch = matchRepo.save(new Match("2026-12-06", p1.getId(), p2.getId(), 11, 3));
        assertEquals(1, newMatch.getId());
        assertEquals(2, playerRepo.findAll().size());
        assertFalse(Files.exists(tempDir.resolve("players.json.bak")));
    }

    @Test
    void endpointsAnswerOkWithEmptyDataWhenFilesBecomeCorrupted() throws Exception {
        Files.writeString(Path.of(playersFile), "{{{bad_players_json");
        Files.writeString(Path.of(matchesFile), "{{{bad_matches_json");

        mockMvc.perform(get("/api/players"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/standings/points"))
                .andExpect(status().isOk())
                .andExpect(content().string("position,name,total_points\r\n"));

        assertTrue(Files.exists(Path.of(playersFile + ".bak")));
        assertTrue(Files.exists(Path.of(matchesFile + ".bak")));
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
