package es.goldenpong.goldenpong.controllers;

import es.goldenpong.goldenpong.http.requests.MatchRequest;
import es.goldenpong.goldenpong.http.responses.MatchResponse;
import es.goldenpong.goldenpong.models.Match;
import es.goldenpong.goldenpong.services.MatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

// REST Controller for matches
@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService service;

    public MatchController(MatchService service) {
        this.service = service;
    }

    // Create
    @PostMapping
    public ResponseEntity<MatchResponse> save(@Valid @RequestBody MatchRequest request) {
        Match match = new Match(request.getDate(), request.getPlayer1Id(), request.getPlayer2Id(),
                request.getPoints1(), request.getPoints2());
        Match saved = service.saveMatch(match);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    // Read all
    @GetMapping
    public ResponseEntity<List<MatchResponse>> findAll() {
        List<MatchResponse> response = service.getMatches().stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    // Read one
    @GetMapping("/{id}")
    public ResponseEntity<MatchResponse> findById(@PathVariable Integer id) {
        return service.getMatch(id)
                .map(match -> ResponseEntity.ok(toResponse(match)))
                .orElse(ResponseEntity.notFound().build());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<MatchResponse> update(@PathVariable Integer id,
                                                @Valid @RequestBody MatchRequest request) {
        Match match = service.getMatch(id).orElse(null);
        if (match == null) {
            return ResponseEntity.notFound().build();
        }

        // Only the data coming from the request is modified: id and active are kept
        match.setDate(request.getDate());
        match.setPlayer1Id(request.getPlayer1Id());
        match.setPlayer2Id(request.getPlayer2Id());
        match.setPoints1(request.getPoints1());
        match.setPoints2(request.getPoints2());

        Match updated = service.updateMatch(match);
        return ResponseEntity.ok(toResponse(updated));
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        try {
            service.deleteMatch(id);
            return ResponseEntity.noContent().build();
        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Invalid argument (i.e. unknown player): 400 Bad Request
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    // Model -> response mapping
    private MatchResponse toResponse(Match match) {
        return new MatchResponse(
                match.getId(),
                match.getDate(),
                match.getPlayer1Id(),
                match.getPlayer2Id(),
                match.getPoints1(),
                match.getPoints2(),
                match.getActive()
        );
    }
}
