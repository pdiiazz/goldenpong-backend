package es.goldenpong.goldenpong.services;

import es.goldenpong.goldenpong.models.Match;
import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.MatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class MatchService {
    private static final int WINNING_POINTS = 7;
    private static final int MIN_WIN_MARGIN = 2;
    private static final DateTimeFormatter STRICT_ISO_DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final MatchRepository repository;
    private final PlayerService playerService;

    public MatchService(MatchRepository repository, PlayerService playerService) {
        this.repository = repository;
        this.playerService = playerService;
    }

    @Transactional
    public Match saveMatch(Match match) {
        validateMatch(match);
        match.setActive(true);
        Match saved = repository.save(match);
        updateStats(saved, 1, true);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Match> getMatches() {
        return repository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public Optional<Match> getMatch(Integer id) {
        return repository.findByIdAndActiveTrue(id);
    }

    @Transactional
    public Match updateMatch(Match match) {
        if (match == null || match.getId() == null) {
            throw new IllegalArgumentException("Match must have an ID to be updated");
        }

        // Validate before mutating state so a rejected update leaves the database untouched
        validateMatch(match);
        Match previous = repository.findByIdAndActiveTrue(match.getId())
                .orElseThrow(() -> new NoSuchElementException("No match found with ID: " + match.getId()));

        updateStats(previous, -1, false);

        previous.setDate(match.getDate());
        previous.setPlayer1Id(match.getPlayer1Id());
        previous.setPlayer2Id(match.getPlayer2Id());
        previous.setPoints1(match.getPoints1());
        previous.setPoints2(match.getPoints2());

        Match updated = repository.save(previous);
        updateStats(updated, 1, true);
        return updated;
    }

    @Transactional
    public void deleteMatch(Integer id) {
        Match match = repository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NoSuchElementException("No match found with ID: " + id));

        updateStats(match, -1, false);
        match.setActive(false);
        repository.save(match);
    }

    private void validateMatch(Match match) {
        if (match == null) {
            throw new IllegalArgumentException("Match must not be null");
        }
        validateDate(match.getDate());
        validatePlayers(match);
        checkGameRules(match);
    }

    private void validateDate(String date) {
        if (date == null || date.isBlank()) {
            throw new IllegalArgumentException("Match date must be in yyyy-MM-dd format");
        }
        try {
            LocalDate.parse(date, STRICT_ISO_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid match date: " + date);
        }
    }

    private void validatePlayers(Match match) {
        if (match.getPlayer1Id() == null || match.getPlayer2Id() == null) {
            throw new IllegalArgumentException("Match must specify both players");
        }
        if (match.getPlayer1Id().equals(match.getPlayer2Id())) {
            throw new IllegalArgumentException("A match cannot pair the same player against themselves");
        }

        findActivePlayer(match.getPlayer1Id());
        findActivePlayer(match.getPlayer2Id());
    }

    private void checkGameRules(Match match) {
        if (match.getPoints1() == null || match.getPoints2() == null) {
            throw new IllegalArgumentException("Match must specify points for both players");
        }
        if (match.getPoints1() < 0 || match.getPoints2() < 0) {
            throw new IllegalArgumentException("Points cannot be negative");
        }

        int winner = Math.max(match.getPoints1(), match.getPoints2());
        int loser = Math.min(match.getPoints1(), match.getPoints2());
        if (winner < WINNING_POINTS || winner - loser < MIN_WIN_MARGIN
                || (winner > WINNING_POINTS && winner - loser != MIN_WIN_MARGIN)) {
            throw new IllegalArgumentException("Match must be won at " + WINNING_POINTS
                    + " points with a minimum margin of " + MIN_WIN_MARGIN);
        }
    }

    private Player findActivePlayer(Integer id) {
        return playerService.getPlayer(id)
                .orElseThrow(() -> new IllegalArgumentException("No active player found with ID: " + id));
    }

    private Player findAnyPlayer(Integer id) {
        return playerService.getPlayerIncludingInactive(id)
                .orElseThrow(() -> new IllegalArgumentException("No player found with ID: " + id));
    }

    // delta = 1 when the match is added, -1 when it is removed or replaced
    private void updateStats(Match match, int delta, boolean requireActive) {
        Player player1 = requireActive
                ? findActivePlayer(match.getPlayer1Id())
                : findAnyPlayer(match.getPlayer1Id());
        Player player2 = requireActive
                ? findActivePlayer(match.getPlayer2Id())
                : findAnyPlayer(match.getPlayer2Id());

        player1.setTotalPoints(player1.getTotalPoints() + delta * match.getPoints1());
        player2.setTotalPoints(player2.getTotalPoints() + delta * match.getPoints2());

        if (match.getPoints1() > match.getPoints2()) {
            player1.setGamesWon(player1.getGamesWon() + delta);
            player2.setGamesLost(player2.getGamesLost() + delta);
        } else if (match.getPoints2() > match.getPoints1()) {
            player2.setGamesWon(player2.getGamesWon() + delta);
            player1.setGamesLost(player1.getGamesLost() + delta);
        }

        playerService.updatePlayerStats(player1);
        playerService.updatePlayerStats(player2);
    }
}
