package es.goldenpong.goldenpong.services;

import es.goldenpong.goldenpong.models.Match;
import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.MatchJsonRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class MatchService {
    private static final int WINNING_POINTS = 11;
    private static final int MIN_WIN_MARGIN = 2;

    // Class Variables (Repository)
    private final MatchJsonRepository repository;
    private final PlayerService playerService;

    // Constructors
    public MatchService(MatchJsonRepository repository, PlayerService playerService) {
        this.repository = repository;
        this.playerService = playerService;
    }

    // Methods
    public Match saveMatch(Match match) {
        validateMatch(match);
        Match saved = repository.save(match);
        // The match file and the players file are independent (no transaction between them)
        updateStats(saved, 1);
        return saved;
    }

    public List<Match> getMatches() {
        return repository.findAll();
    }

    public Optional<Match> getMatch(Integer id) {
        return repository.findById(id);
    }

    public Match updateMatch(Match match) {
        if (match.getId() == null) {
            throw new IllegalArgumentException("La partida debe tener un ID para poder actualizarse");
        }

        // Validate before reverting anything, so a rejected update leaves the data untouched
        validateMatch(match);
        Match previous = repository.findById(match.getId())
                .orElseThrow(() -> new NoSuchElementException("No existe ninguna partida con el ID: " + match.getId()));

        updateStats(previous, -1);
        Match updated = repository.update(match);
        updateStats(updated, 1);
        return updated;
    }

    public void deleteMatch(Integer id) {
        Match match = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("No existe ninguna partida con el ID: " + id));

        updateStats(match, -1);
        repository.deleteById(id);
    }

    private void validateMatch(Match match) {
        validatePlayers(match);
        checkGameRules(match);
    }

    private void validatePlayers(Match match) {
        if (match.getPlayer1Id() == null || match.getPlayer2Id() == null) {
            throw new IllegalArgumentException("La partida debe indicar los dos jugadores");
        }
        if (match.getPlayer1Id().equals(match.getPlayer2Id())) {
            throw new IllegalArgumentException("La partida no puede enfrentar al mismo jugador dos veces");
        }

        findActivePlayer(match.getPlayer1Id());
        findActivePlayer(match.getPlayer2Id());
    }

    // Games rules

    private void checkGameRules(Match match) {
        if (match.getPoints1() == null || match.getPoints2() == null) {
            throw new IllegalArgumentException("La partida debe indicar los puntos de ambos jugadores");
        }
        if (match.getPoints1() < 0 || match.getPoints2() < 0) {
            throw new IllegalArgumentException("Los puntos no pueden ser negativos");
        }

        int winner = Math.max(match.getPoints1(), match.getPoints2());
        int loser = Math.min(match.getPoints1(), match.getPoints2());
        if (winner < WINNING_POINTS || winner - loser < MIN_WIN_MARGIN || (winner > WINNING_POINTS && winner - loser != MIN_WIN_MARGIN)){
            throw new IllegalArgumentException("La partida debe ganarse a " + WINNING_POINTS
                    + " puntos con diferencia mínima de " + MIN_WIN_MARGIN);
        }
    }

    private Player findActivePlayer(Integer id) {
        return playerService.getPlayer(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe ningún jugador activo con el ID: " + id));
    }

    // delta = 1 when the match is added, -1 when it is removed or replaced
    private void updateStats(Match match, int delta) {
        Player player1 = findActivePlayer(match.getPlayer1Id());
        Player player2 = findActivePlayer(match.getPlayer2Id());

        player1.setTotalPoints(player1.getTotalPoints() + delta * match.getPoints1());
        player2.setTotalPoints(player2.getTotalPoints() + delta * match.getPoints2());

        if (match.getPoints1() > match.getPoints2()) {
            player1.setGamesWon(player1.getGamesWon() + delta);
            player2.setGamesLost(player2.getGamesLost() + delta);
        } else if (match.getPoints2() > match.getPoints1()) {
            player2.setGamesWon(player2.getGamesWon() + delta);
            player1.setGamesLost(player1.getGamesLost() + delta);
        }

        playerService.updatePlayer(player1);
        playerService.updatePlayer(player2);
    }
}
