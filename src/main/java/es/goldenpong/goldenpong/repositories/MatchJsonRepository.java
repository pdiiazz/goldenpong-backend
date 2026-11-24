package es.goldenpong.goldenpong.repositories;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import es.goldenpong.goldenpong.models.Match;
import org.springframework.beans.factory.annotation.Value;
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
public class MatchJsonRepository {
    // Class Variables
    private final Gson gson = new Gson(); // Serializer
    private final File file; // File

    private final Type listType = new TypeToken<ArrayList<Match>>(){}.getType(); // Necessary to deserialize
    public static Integer ids = 0; // Dynamic ID, belongs to the Class
    private List<Match> matches = new ArrayList<>(); // List of matches

    // Init settings, runs only when the repository is created.
    public MatchJsonRepository(@Value("${goldenpong.matches-file:matches.json}") String filePath) {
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

        // Load the already saved matches and calculate the next id
        matches = readMatches();
        for (Match m : matches) {
            if (m != null && m.getId() != null && m.getId() > ids) {
                ids = m.getId();
            }
        }
    }

    private boolean isActive(Match match) {
        return match != null && !Boolean.FALSE.equals(match.getActive());
    }

    // Read: returns the matches from the file (empty file or no array yet = empty list)
    private List<Match> readMatches() {
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }

        try (FileReader reader = new FileReader(file)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (element == null || element.isJsonNull()) {
                return new ArrayList<>();
            }

            // A single object instead of an array treated as a list with one match
            if (!element.isJsonArray()) {
                Match single = gson.fromJson(element, Match.class);
                List<Match> onlyOne = new ArrayList<>();
                if (single != null) {
                    onlyOne.add(single);
                }
                return onlyOne;
            }

            List<Match> existingMatches = gson.fromJson(element, listType);
            return existingMatches != null ? existingMatches : new ArrayList<>();
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo", e);
        } catch (JsonParseException e) {
            throw new RuntimeException("El archivo " + file.getName() + " no tiene un formato JSON válido", e);
        }
    }

    // Write
    private void writeMatches() {
        try (FileWriter writer = new FileWriter(file)) {
            gson.toJson(matches, writer);
        } catch (IOException e) {
            throw new RuntimeException("Error de escritura del archivo", e);
        }
    }

    // Save
    public Match save(Match match) {
        // Always start from the latest data saved in the file
        matches = readMatches();

        if (match.getId() == null) {
            // New id: next after the highest existing one
            match.setId(++ids);
        } else {
            // If the ID is not repeated
            for (Match m : matches) {
                if (m != null && match.getId().equals(m.getId())) {
                    throw new IllegalArgumentException("Ya existe una partida con el ID: " + match.getId());
                }
            }
            if (match.getId() > ids) {
                ids = match.getId();
            }
        }

        matches.add(match);
        writeMatches();
        return match;
    }

    // Find all: returns every match saved in the file
    public List<Match> findAll() {
        // Always start from the latest data saved in the file
        matches = readMatches();
        return matches.stream()
                .filter(this::isActive)
                .toList();
    }

    // Find by id: empty Optional when the match does not exist
    public Optional<Match> findById(Integer id) {
        matches = readMatches();
        return matches.stream()
                .filter(m -> id != null && id.equals(m.getId()) && isActive(m))
                .findFirst();
    }

    // Update: replaces the data of an existing match (same id)
    public Match update(Match match) {
        if (match.getId() == null) {
            throw new IllegalArgumentException("La partida debe tener un ID para poder actualizarse");
        }

        // Always start from the latest data saved in the file
        matches = readMatches();

        for (int i = 0; i < matches.size(); i++) {
            if (isActive(matches.get(i)) && match.getId().equals(matches.get(i).getId())) {
                matches.set(i, match);
                writeMatches();
                return match;
            }
        }

        throw new NoSuchElementException("No existe ninguna partida con el ID: " + match.getId());
    }

    // Delete by id
    public void deleteById(Integer id) {
        matches = readMatches();

        Optional<Match> target = matches.stream()
                .filter(m -> id != null && id.equals(m.getId()) && isActive(m))
                .findFirst();

        if (target.isEmpty()) {
            throw new NoSuchElementException("No existe ninguna partida con el ID: " + id);
        }

        target.get().setActive(false);

        writeMatches();
    }
}
