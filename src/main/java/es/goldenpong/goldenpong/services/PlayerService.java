package es.goldenpong.goldenpong.services;

import es.goldenpong.goldenpong.models.Player;
import es.goldenpong.goldenpong.repositories.PlayerJsonRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PlayerService {
    // Class Variables (Repository)
    private final PlayerJsonRepository repository;

    // Constructors
    public PlayerService(PlayerJsonRepository repository) {
        this.repository = repository;
    }

    // Methods
    public Player savePlayer(Player player) {
        return repository.save(player);
    }

    public List<Player> getPlayers() {
        return repository.findAll();
    }

    public Optional<Player> getPlayer(Integer id) {
        return repository.findById(id);
    }

    public Player updatePlayer(Player player) {
        return repository.update(player);
    }

    public void deletePlayer(Integer id) {
        repository.deleteById(id);
    }

}
