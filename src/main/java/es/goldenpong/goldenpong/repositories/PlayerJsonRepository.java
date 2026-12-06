package es.goldenpong.goldenpong.repositories;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import es.goldenpong.goldenpong.models.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Repository
public class PlayerJsonRepository {
    private static final Logger log = LoggerFactory.getLogger(PlayerJsonRepository.class);

    // Class Variables
    private final Gson gson = new Gson(); // Serializer
    private final File file; // File

    private final Type listType = new TypeToken<ArrayList<Player>>(){}.getType(); // Necessary to deserialize
    public static Integer ids = 0; // Dynamic ID, belongs to the Class
    private List<Player> players = new ArrayList<>(); // List of players

    // Init settings, runs only when the repository is created.
    public PlayerJsonRepository(@Value("${goldenpong.players-file:players.json}") String filePath) {
        this.file = new File(filePath);
        init();
    }

    // Methods
    public void init() {
        // File creations
        try {
            if (!file.exists() && file.createNewFile()) {
                System.out.println("File created: " + file.getAbsolutePath());
            }
        } catch (IOException e) {
            throw new RuntimeException("Error de inicialización del archivo", e);
        }

        // Load the already saved players and calculate the next id
        ids = 0;
        players = readPlayers();
        for (Player p : players) {
            if (p != null && p.getId() != null && p.getId() > ids) {
                ids = p.getId();
            }
        }
    }

    private boolean isActive(Player player) {
        return player != null && !Boolean.FALSE.equals(player.getActive());
    }

    private boolean isValidPlayer(Player player) {
        if (player == null || player.getId() == null || player.getName() == null || player.getName().isBlank()) {
            return false;
        }
        try {
            player.getGamesWon();
            player.getGamesLost();
            player.getTotalPoints();
            return true;
        } catch (NullPointerException e) {
            return false;
        }
    }

    private boolean areValidPlayers(List<Player> list) {
        for (Player player : list) {
            if (!isValidPlayer(player)) {
                return false;
            }
        }
        return true;
    }

    private List<Player> recoverCorruptedFile(String reason) {
        Path sourcePath = file.toPath();
        Path backupPath = sourcePath.resolveSibling(file.getName() + ".bak");
        try {
            Files.move(sourcePath, backupPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Error al respaldar el archivo corrupto " + file.getName(), e);
        }

        ids = 0;
        players = new ArrayList<>();
        writePlayers();

        log.warn("El archivo {} estaba corrupto ({}). Se ha renombrado a {} y se ha creado uno nuevo.",
                file.getAbsolutePath(), reason, backupPath.toAbsolutePath());

        return new ArrayList<>();
    }

    // Read: returns the players from the file (empty file or no array yet = empty list)
    private List<Player> readPlayers() {
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }

        boolean corrupted = false;
        String reason = null;
        List<Player> loadedPlayers = new ArrayList<>();

        try (FileReader reader = new FileReader(file)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (element == null || element.isJsonNull()) {
                return new ArrayList<>();
            }

            if (element.isJsonArray()) {
                List<Player> existingPlayers = gson.fromJson(element, listType);
                if (existingPlayers != null) {
                    loadedPlayers = existingPlayers;
                }
            } else if (element.isJsonObject()) {
                // A single object instead of an array treated as a list with one player
                Player single = gson.fromJson(element, Player.class);
                loadedPlayers.add(single);
            } else {
                corrupted = true;
                reason = "La raíz del JSON no es un array ni un objeto";
            }

            if (!corrupted && !areValidPlayers(loadedPlayers)) {
                corrupted = true;
                reason = "Existen registros nulos o con campos obligatorios incompletos";
            }
        } catch (JsonParseException e) {
            corrupted = true;
            reason = e.getMessage();
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo", e);
        }

        if (corrupted) {
            return recoverCorruptedFile(reason);
        }

        for (Player p : loadedPlayers) {
            if (p.getId() > ids) {
                ids = p.getId();
            }
        }

        return loadedPlayers;
    }

    // Write
    private void writePlayers() {
        try (FileWriter writer = new FileWriter(file)) {
            gson.toJson(players, writer);
        } catch (IOException e) {
            throw new RuntimeException("Error de escritura del archivo", e);
        }
    }

    // Save
    public Player save(Player player) {
        // Always start from the latest data saved in the file
        players = readPlayers();

        if (player.getId() == null) {
            // New id: next after the highest existing one
            player.setId(++ids);
        } else {
            // If the ID is not repeated
            for (Player p : players) {
                if (p != null && player.getId().equals(p.getId())) {
                    throw new IllegalArgumentException("Ya existe un jugador con el ID: " + player.getId());
                }
            }
            if (player.getId() > ids) {
                ids = player.getId();
            }
        }

        // The name must be unique too (a new player never matches an existing id)
        checkNameNotTaken(player, players, null);

        // Add a new player
        players.add(player);
        writePlayers();
        return player;
    }

    // Throws IllegalArgumentException when another player already uses that name.
    private void checkNameNotTaken(Player player, List<Player> existing, Integer idToSkip) {
        if (player.getName() == null) {
            return;
        }
        for (Player p : existing) {
            if (!isActive(p)) {
                continue;
            }
            if (idToSkip != null && idToSkip.equals(p.getId())) {
                continue;
            }
            if (player.getName().equals(p.getName())) {
                throw new IllegalArgumentException("Ya existe un jugador con el nickname: " + player.getName());
            }
        }
    }

    // Find all: returns every player saved in the file
    public List<Player> findAll() {
        // Always start from the latest data saved in the file
        players = readPlayers();
        return players.stream()
                .filter(this::isActive)
                .toList();
    }

    // Find by id: empty Optional when the player does not exist
    public Optional<Player> findById(Integer id) {
        players = readPlayers();
        return players.stream()
                .filter(p -> id != null && id.equals(p.getId()) && isActive(p))
                .findFirst();
    }

    // Update: replaces the data of an existing player (same id)
    public Player update(Player player) {
        if (player.getId() == null) {
            throw new IllegalArgumentException("El jugador debe tener un ID para poder actualizarse");
        }

        // Always start from the latest data saved in the file
        players = readPlayers();

        // The name cannot be the one of another player
        checkNameNotTaken(player, players, player.getId());

        for (int i = 0; i < players.size(); i++) {
            if (isActive(players.get(i)) && player.getId().equals(players.get(i).getId())) {
                players.set(i, player);
                writePlayers();
                return player;
            }
        }

        throw new NoSuchElementException("No existe ningún jugador con el ID: " + player.getId());
    }

    // Delete by id
    public void deleteById(Integer id) {
        players = readPlayers();

        Optional<Player> target = players.stream()
                .filter(p -> id != null && id.equals(p.getId()) && isActive(p))
                .findFirst();

        if (target.isEmpty()) {
            throw new NoSuchElementException("No existe ningún jugador con el ID: " + id);
        }

        target.get().setActive(false);

        writePlayers();
    }
}
