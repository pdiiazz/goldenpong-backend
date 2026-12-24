package es.goldenpong.goldenpong;

import es.goldenpong.goldenpong.models.Match;
import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.MatchRepository;
import es.goldenpong.goldenpong.repositories.PlayerRepository;
import es.goldenpong.goldenpong.repositories.legacy.MatchJsonRepository;
import es.goldenpong.goldenpong.repositories.legacy.PlayerJsonRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class GoldenpongApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Flyway flyway;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private MatchRepository matchRepository;

    @BeforeEach
    void cleanDatabase() {
        matchRepository.deleteAll();
        playerRepository.deleteAll();
    }

    @Test
    void contextLoadsWithFlywayInitialMigrationApplied() {
        assertNotNull(flyway.info().current(), "Flyway should have applied V1__init_schema.sql");
        assertEquals("1", flyway.info().current().getVersion().getVersion());
        assertTrue(applicationContext.getBeansOfType(PlayerJsonRepository.class).isEmpty(),
                "Legacy PlayerJsonRepository must not be registered as a Spring bean");
        assertTrue(applicationContext.getBeansOfType(MatchJsonRepository.class).isEmpty(),
                "Legacy MatchJsonRepository must not be registered as a Spring bean");
    }

    @Test
    void playerAndMatchRepositoriesPersistAndQueryActiveRecords() {
        Player p1 = playerRepository.save(new Player("alice", "pw1"));
        Player p2 = playerRepository.save(new Player("bob", "pw2"));

        assertNotNull(p1.getId());
        assertNotNull(p2.getId());
        assertTrue(p1.getActive());
        assertEquals(0, p1.getGamesWon());
        assertEquals(0, p1.getGamesLost());
        assertEquals(0, p1.getTotalPoints());

        assertTrue(playerRepository.existsByNameIgnoreCaseAndActiveTrue("ALICE"));
        assertFalse(playerRepository.existsByNameIgnoreCaseAndActiveTrueAndIdNot("alice", p1.getId()));
        assertTrue(playerRepository.existsByNameIgnoreCaseAndActiveTrueAndIdNot("bob", p1.getId()));
        assertEquals(2, playerRepository.findByActiveTrue().size());
        assertTrue(playerRepository.findByIdAndActiveTrue(p1.getId()).isPresent());

        Match match = matchRepository.save(new Match("2026-11-29", p1.getId(), p2.getId(), 7, 4));
        assertNotNull(match.getId());
        assertTrue(match.getActive());

        Match loaded = matchRepository.findByIdAndActiveTrue(match.getId()).orElseThrow();
        assertEquals("2026-11-29", loaded.getDate());
        assertEquals(p1.getId(), loaded.getPlayer1Id());
        assertEquals(p2.getId(), loaded.getPlayer2Id());
        assertEquals(7, loaded.getPoints1());
        assertEquals(4, loaded.getPoints2());
        assertEquals(List.of(match.getId()), matchRepository.findByActiveTrue().stream().map(Match::getId).toList());
    }

    @Test
    void matchRepositoryEnforcesPlayerForeignKeys() {
        Match orphanMatch = new Match("2026-11-29", 999991, 999992, 7, 3);
        assertThrows(DataIntegrityViolationException.class, () -> matchRepository.saveAndFlush(orphanMatch));
    }
}
