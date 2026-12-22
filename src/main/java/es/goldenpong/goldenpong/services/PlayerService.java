package es.goldenpong.goldenpong.services;

import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class PlayerService {

    private final PlayerRepository repository;

    public PlayerService(PlayerRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Player savePlayer(Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player must not be null");
        }
        String normalizedName = normalizeName(player.getName());
        if (repository.existsByNameIgnoreCaseAndActiveTrue(normalizedName)) {
            throw new IllegalArgumentException("A player with name '" + normalizedName + "' already exists");
        }
        player.setName(normalizedName);
        player.setActive(true);
        return repository.save(player);
    }

    @Transactional(readOnly = true)
    public List<Player> getPlayers() {
        return repository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public Optional<Player> getPlayer(Integer id) {
        return repository.findByIdAndActiveTrue(id);
    }

    @Transactional(readOnly = true)
    public Optional<Player> getPlayerIncludingInactive(Integer id) {
        return repository.findById(id);
    }

    @Transactional
    public Player updatePlayer(Player player) {
        if (player == null || player.getId() == null) {
            throw new IllegalArgumentException("Player must have an ID to be updated");
        }
        Player existing = repository.findByIdAndActiveTrue(player.getId())
                .orElseThrow(() -> new NoSuchElementException("No player found with ID: " + player.getId()));

        String normalizedName = normalizeName(player.getName());
        if (repository.existsByNameIgnoreCaseAndActiveTrueAndIdNot(normalizedName, player.getId())) {
            throw new IllegalArgumentException("A player with name '" + normalizedName + "' already exists");
        }

        existing.setName(normalizedName);
        if (player.getPasswordHash() != null && !player.getPasswordHash().isBlank()) {
            existing.setPasswordHash(player.getPasswordHash());
        }
        return repository.save(existing);
    }

    @Transactional
    public Player updatePlayerStats(Player player) {
        if (player == null || player.getId() == null) {
            throw new IllegalArgumentException("Player must have an ID to update statistics");
        }
        Player existing = repository.findById(player.getId())
                .orElseThrow(() -> new NoSuchElementException("No player found with ID: " + player.getId()));

        existing.setGamesWon(player.getGamesWon());
        existing.setGamesLost(player.getGamesLost());
        existing.setTotalPoints(player.getTotalPoints());
        return repository.save(existing);
    }

    @Transactional
    public void deletePlayer(Integer id) {
        Player existing = repository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NoSuchElementException("No player found with ID: " + id));
        existing.setActive(false);
        repository.save(existing);
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Player name must not be blank");
        }
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
