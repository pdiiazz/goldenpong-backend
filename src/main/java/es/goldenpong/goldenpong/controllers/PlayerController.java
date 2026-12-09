package es.goldenpong.goldenpong.controllers;

import es.goldenpong.goldenpong.http.requests.PlayerRequest;
import es.goldenpong.goldenpong.http.requests.PlayerVerifyRequest;
import es.goldenpong.goldenpong.http.requests.UpdatePlayerRequest;
import es.goldenpong.goldenpong.http.responses.PlayerResponse;
import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.services.PlayerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

// REST Controller for players
@RestController
@RequestMapping("/api/players")
public class PlayerController {

    private final PlayerService service;

    public PlayerController(PlayerService service) {
        this.service = service;
    }

    // Create
    @PostMapping
    public ResponseEntity<PlayerResponse> save(@Valid @RequestBody PlayerRequest request) {
        Player player = new Player(request.getName(), request.getPassword());
        Player saved = service.savePlayer(player);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    // Read all
    @GetMapping
    public ResponseEntity<List<PlayerResponse>> findAll() {
        List<PlayerResponse> response = service.getPlayers().stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    // Read one
    @GetMapping("/{id}")
    public ResponseEntity<PlayerResponse> findById(@PathVariable Integer id) {
        return service.getPlayer(id)
                .map(player -> ResponseEntity.ok(toResponse(player)))
                .orElse(ResponseEntity.notFound().build());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<PlayerResponse> update(@PathVariable Integer id,
                                                 @Valid @RequestBody UpdatePlayerRequest request) {
        Player player = service.getPlayer(id).orElse(null);
        if (player == null) {
            return ResponseEntity.notFound().build();
        }

        // Only the data coming from the request is modified: id and statistics are kept
        player.setName(request.getName().trim());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            player.setPasswordHash(request.getPassword());
        }

        Player updated = service.updatePlayer(player);
        return ResponseEntity.ok(toResponse(updated));
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        try {
            service.deletePlayer(id);
            return ResponseEntity.noContent().build();
        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Verify password
    @PostMapping("/{id}/verify")
    public ResponseEntity<PlayerResponse> verifyPassword(@PathVariable Integer id,
                                                         @Valid @RequestBody PlayerVerifyRequest request) {
        Player player = service.getPlayer(id).orElse(null);
        if (player == null) {
            return ResponseEntity.notFound().build();
        }

        if (player.getPasswordHash() == null || !player.getPasswordHash().equals(request.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return ResponseEntity.ok(toResponse(player));
    }

    // Invalid argument (i.e. duplicate id): 400 Bad Request
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    // Model -> response mapping
    private PlayerResponse toResponse(Player player) {
        return new PlayerResponse(
                player.getId(),
                player.getName(),
                player.getGamesWon(),
                player.getGamesLost(),
                player.getTotalPoints(),
                player.getActive()
        );
    }
}
