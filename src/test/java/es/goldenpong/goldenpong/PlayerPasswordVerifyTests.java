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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PlayerPasswordVerifyTests {

    @Autowired
    private PlayerJsonRepository repository;

    @Autowired
    private MockMvc mockMvc;

    @Value("${goldenpong.players-file}")
    private String playersFile;

    @BeforeEach
    void givenAPlayer() throws IOException {
        Files.deleteIfExists(Path.of(playersFile));
        repository.save(new Player("alpha", "secret123"));
    }

    @Test
    void verifyWithCorrectPasswordAnswersOk() throws Exception {
        int id = repository.findAll().get(0).getId();

        mockMvc.perform(post("/api/players/" + id + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("alpha"));
    }

    @Test
    void verifyWithWrongPasswordAnswersUnauthorized() throws Exception {
        int id = repository.findAll().get(0).getId();

        mockMvc.perform(post("/api/players/" + id + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void verifyWithUnknownPlayerAnswersNotFound() throws Exception {
        mockMvc.perform(post("/api/players/9999/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"secret123\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void verifyWithInactivePlayerAnswersNotFound() throws Exception {
        int id = repository.findAll().get(0).getId();
        repository.deleteById(id);

        mockMvc.perform(post("/api/players/" + id + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"secret123\"}"))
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
