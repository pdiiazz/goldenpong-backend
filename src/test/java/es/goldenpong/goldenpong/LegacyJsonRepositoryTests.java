package es.goldenpong.goldenpong;

import es.goldenpong.goldenpong.models.Match;
import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.legacy.MatchJsonRepository;
import es.goldenpong.goldenpong.repositories.legacy.PlayerJsonRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Isolated plain JUnit 5 tests for dormant legacy JSON repositories.
 * Never loads a Spring context and never touches runtime players.json / matches.json.
 */
class LegacyJsonRepositoryTests {

    private static final Path PLAYERS_FILE = Path.of("build/test-legacy-players.json");
    private static final Path PLAYERS_BAK = Path.of("build/test-legacy-players.json.bak");
    private static final Path MATCHES_FILE = Path.of("build/test-legacy-matches.json");
    private static final Path MATCHES_BAK = Path.of("build/test-legacy-matches.json.bak");

    @BeforeEach
    @AfterEach
    void cleanFiles() throws IOException {
        Files.deleteIfExists(PLAYERS_FILE);
        Files.deleteIfExists(PLAYERS_BAK);
        Files.deleteIfExists(MATCHES_FILE);
        Files.deleteIfExists(MATCHES_BAK);
        PlayerJsonRepository.ids = 0;
        MatchJsonRepository.ids = 0;
    }

    @Test
    void playerCrudSoftDeleteAndDuplicateValidationWork() {
        PlayerJsonRepository repo = new PlayerJsonRepository(PLAYERS_FILE.toString());

        Player alpha = repo.save(new Player("alpha", "pw1"));
        Player beta = repo.save(new Player("beta", "pw2"));
        assertEquals(1, alpha.getId());
        assertEquals(2, beta.getId());
        assertEquals(2, repo.findAll().size());
        assertEquals("alpha", repo.findById(alpha.getId()).orElseThrow().getName());

        // Duplicate name and duplicate ID rejected
        assertThrows(IllegalArgumentException.class, () -> repo.save(new Player("alpha", "pw3")));
        Player dupId = new Player("gamma", "pw4");
        dupId.setId(alpha.getId());
        assertThrows(IllegalArgumentException.class, () -> repo.save(dupId));

        // Update with another player's name rejected; own name allowed
        Player renameToAlpha = new Player("alpha", "pw2");
        renameToAlpha.setId(beta.getId());
        assertThrows(IllegalArgumentException.class, () -> repo.update(renameToAlpha));

        Player updatedBeta = new Player("beta_updated", "newpw");
        updatedBeta.setId(beta.getId());
        assertEquals("beta_updated", repo.update(updatedBeta).getName());

        // Soft delete hides player and allows nickname reuse
        repo.deleteById(alpha.getId());
        assertTrue(repo.findById(alpha.getId()).isEmpty());
        assertEquals(1, repo.findAll().size());

        Player reused = repo.save(new Player("alpha", "pw5"));
        assertTrue(reused.getId() > beta.getId());
        assertEquals(2, repo.findAll().size());
    }

    @Test
    void matchCrudAndSoftDeleteWork() {
        MatchJsonRepository repo = new MatchJsonRepository(MATCHES_FILE.toString());

        Match saved = repo.save(new Match("2026-11-29", 1, 2, 7, 4));
        assertEquals(1, saved.getId());
        assertEquals(1, repo.findAll().size());
        assertEquals("2026-11-29", repo.findById(saved.getId()).orElseThrow().getDate());

        Match updated = new Match("2026-11-30", 1, 2, 7, 5);
        updated.setId(saved.getId());
        assertEquals(5, repo.update(updated).getPoints2());

        repo.deleteById(saved.getId());
        assertTrue(repo.findById(saved.getId()).isEmpty());
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void playerRepositoryRecoversOnStartupAndOverwritesBackupAtRuntime() throws IOException {
        Files.createDirectories(PLAYERS_FILE.getParent());
        Files.writeString(PLAYERS_FILE, "{broken_json");

        PlayerJsonRepository repo = new PlayerJsonRepository(PLAYERS_FILE.toString());
        assertTrue(repo.findAll().isEmpty());
        assertEquals("[]", Files.readString(PLAYERS_FILE));
        assertTrue(Files.exists(PLAYERS_BAK));
        assertEquals("{broken_json", Files.readString(PLAYERS_BAK));

        repo.save(new Player("alpha", "pw1"));
        assertEquals(2, repo.save(new Player("beta", "pw2")).getId());

        // Runtime corruption resets IDs to 1 and overwrites .bak
        Files.writeString(PLAYERS_FILE, "corruption_1");
        Player recovered = repo.save(new Player("gamma", "pw3"));
        assertEquals(1, recovered.getId());
        assertEquals("corruption_1", Files.readString(PLAYERS_BAK));

        Files.writeString(PLAYERS_FILE, "corruption_2");
        assertTrue(repo.findAll().isEmpty());
        assertEquals("corruption_2", Files.readString(PLAYERS_BAK));
    }

    @Test
    void playerRepositoryAllowsEmptyFileAndRecoversIncompleteRecords() throws IOException {
        PlayerJsonRepository repo = new PlayerJsonRepository(PLAYERS_FILE.toString());

        // 0-byte file is valid, not corrupt
        Files.writeString(PLAYERS_FILE, "");
        assertTrue(repo.findAll().isEmpty());
        assertFalse(Files.exists(PLAYERS_BAK));

        // Incomplete object -> corrupt
        Files.writeString(PLAYERS_FILE, "{}");
        assertTrue(repo.findAll().isEmpty());
        assertTrue(Files.exists(PLAYERS_BAK));
        assertEquals("{}", Files.readString(PLAYERS_BAK));

        // Null numeric counter -> corrupt
        Files.writeString(PLAYERS_FILE, "[{\"id\":1,\"name\":\"alpha\",\"games_won\":null}]");
        assertTrue(repo.findAll().isEmpty());
        assertEquals("[]", Files.readString(PLAYERS_FILE));
    }

    @Test
    void matchRepositoryRecoversIndependentlyWithoutTouchingPlayersFile() throws IOException {
        PlayerJsonRepository playerRepo = new PlayerJsonRepository(PLAYERS_FILE.toString());
        MatchJsonRepository matchRepo = new MatchJsonRepository(MATCHES_FILE.toString());

        Player p1 = playerRepo.save(new Player("alpha", "pw1"));
        Player p2 = playerRepo.save(new Player("beta", "pw2"));
        matchRepo.save(new Match("2026-12-06", p1.getId(), p2.getId(), 7, 5));
        assertEquals(2, matchRepo.save(new Match("2026-12-06", p1.getId(), p2.getId(), 8, 6)).getId());

        String brokenMatchJson = "[{\"id\":1,\"date\":\"2026-12-06\"}]";
        Files.writeString(MATCHES_FILE, brokenMatchJson);

        assertTrue(matchRepo.findAll().isEmpty());
        assertTrue(Files.exists(MATCHES_BAK));
        assertEquals(brokenMatchJson, Files.readString(MATCHES_BAK));
        assertEquals("[]", Files.readString(MATCHES_FILE));

        Match next = matchRepo.save(new Match("2026-12-06", p1.getId(), p2.getId(), 7, 3));
        assertEquals(1, next.getId());
        assertEquals(2, playerRepo.findAll().size());
        assertFalse(Files.exists(PLAYERS_BAK));
    }
}
