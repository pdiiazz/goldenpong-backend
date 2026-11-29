package es.goldenpong.goldenpong;

import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.PlayerJsonRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The name of a player must be unique, in the same way that the id is.
 * The tests run against the file set in "goldenpong.players-file" (see src/test/resources),
 * so the real players.json is never read or written.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PlayerNameUniquenessTests {

    @Autowired
    private PlayerJsonRepository repository;

    @Autowired
    private MockMvc mockMvc;

    @Value("${goldenpong.players-file}")
    private String playersFile;

    @BeforeEach
    void givenTwoPlayers() throws IOException {
        // Every test starts from an empty file with two players
        Files.deleteIfExists(Path.of(playersFile));
        repository.save(new Player("alpha", "pw1"));
        repository.save(new Player("beta", "pw2"));
    }

    @Test
    void saveRejectsDuplicatedName() {
        Player repeated = new Player("alpha", "pw3");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> repository.save(repeated));

        assertTrue(error.getMessage().contains("alpha"));
        assertEquals(2, repository.findAll().size(), "the repeated player must not be stored");
    }

    @Test
    void saveStillRejectsDuplicatedId() {
        Player repeatedId = new Player("gamma", "pw4");
        repeatedId.setId(repository.findAll().get(0).getId());

        assertThrows(IllegalArgumentException.class, () -> repository.save(repeatedId));
        assertEquals(2, repository.findAll().size(), "the repeated player must not be stored");
    }

    @Test
    void updateRejectsNameUsedByAnotherPlayer() {
        Player first = repository.findAll().get(0); // alpha
        Player other = repository.findAll().get(1); // beta

        Player renamed = new Player(first.getName(), other.getPasswordHash());
        renamed.setId(other.getId()); // beta tries to become alpha

        assertThrows(IllegalArgumentException.class, () -> repository.update(renamed));
        assertEquals("beta", repository.findAll().get(1).getName(), "the name must stay unchanged");
    }

    @Test
    void updateKeepsItsOwnName() {
        Player first = repository.findAll().get(0);

        Player unchanged = new Player(first.getName(), first.getPasswordHash());
        unchanged.setId(first.getId());

        Player updated = repository.update(unchanged);

        assertEquals(first.getId(), updated.getId());
        assertEquals(first.getName(), updated.getName());
    }

    // --- HTTP layer: a repeated name must answer 400, not 500 ---

    @Test
    void postWithDuplicatedNameAnswersBadRequest() throws Exception {
        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"alpha\",\"password\":\"pw\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("alpha")));

        assertEquals(2, repository.findAll().size(), "the repeated player must not be stored");
    }

    @Test
    void postWithValidNameAnswersCreated() throws Exception {
        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"gamma\",\"password\":\"pw\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("gamma"));
    }

    @Test
    void putWithDuplicatedNameAnswersBadRequest() throws Exception {
        // beta (second player) tries to be renamed as alpha
        int betaId = repository.findAll().get(1).getId();

        mockMvc.perform(put("/api/players/" + betaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"alpha\",\"password\":\"pw\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("alpha")));

        assertEquals("beta", repository.findAll().get(1).getName(), "the name must stay unchanged");
    }

    @Test
    void putWithItsOwnNameAnswersOk() throws Exception {
        int alphaId = repository.findAll().get(0).getId();

        mockMvc.perform(put("/api/players/" + alphaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"alpha\",\"password\":\"newpw\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("alpha"));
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
