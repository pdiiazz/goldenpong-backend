package es.goldenpong.goldenpong.repositories;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import es.goldenpong.goldenpong.models.Player;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Repository
public class PlayerJsonRepository {
    private final Gson gson = new Gson();
    private final File file = new File("players.json");

    private final Type listType = new TypeToken<ArrayList<Player>>(){}.getType();
    public static Integer ids = 0;
    private List<Player> players = new ArrayList<>();

    // Init settings: runs only when the repository is created (Spring bean or manual new)
    public PlayerJsonRepository() {
        init();
    }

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
        players = readPlayers();
        for (Player p : players) {
            if (p.getId() != null && p.getId() > ids) {
                ids = p.getId();
            }
        }
    }

    // Read: returns the players from the file (empty file or no array yet = empty list)
    private List<Player> readPlayers() {
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }

        try (FileReader reader = new FileReader(file)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (element == null || element.isJsonNull()) {
                return new ArrayList<>();
            }

            // A single object instead of an array: treated as a list with one player
            if (!element.isJsonArray()) {
                Player single = gson.fromJson(element, Player.class);
                List<Player> onlyOne = new ArrayList<>();
                if (single != null) {
                    onlyOne.add(single);
                }
                return onlyOne;
            }

            List<Player> existingPlayers = gson.fromJson(element, listType);
            return existingPlayers != null ? existingPlayers : new ArrayList<>();
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo", e);
        } catch (JsonParseException e) {
            throw new RuntimeException("El archivo " + file.getName() + " no tiene un formato JSON válido", e);
        }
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
                if (player.getId().equals(p.getId())) {
                    throw new IllegalArgumentException("Ya existe un jugador con el ID: " + player.getId());
                }
            }
            if (player.getId() > ids) {
                ids = player.getId();
            }
        }

        // Add a new player
        players.add(player);
        writePlayers();
        return player;
    }

    // Find all: returns every player saved in the file
    public List<Player> findAll() {
        // Always start from the latest data saved in the file
        players = readPlayers();
        return players;
    }

    // Find by id: empty Optional when the player does not exist
    public Optional<Player> findById(Integer id) {
        players = readPlayers();
        return players.stream()
                .filter(p -> id != null && id.equals(p.getId()))
                .findFirst();
    }

    // Update: replaces the data of an existing player (same id)
    public Player update(Player player) {
        if (player.getId() == null) {
            throw new IllegalArgumentException("El jugador debe tener un ID para poder actualizarse");
        }

        // Always start from the latest data saved in the file
        players = readPlayers();

        for (int i = 0; i < players.size(); i++) {
            if (player.getId().equals(players.get(i).getId())) {
                players.set(i, player);
                writePlayers();
                return player;
            }
        }

        throw new NoSuchElementException("No existe ningún jugador con el ID: " + player.getId());
    }

    // Delete by id
    public void deleteById(Integer id) {
        // Always start from the latest data saved in the file
        players = readPlayers();

        boolean removed = players.removeIf(p -> id != null && id.equals(p.getId()));
        if (!removed) {
            throw new NoSuchElementException("No existe ningún jugador con el ID: " + id);
        }

        writePlayers();
    }

}
