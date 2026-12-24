package es.goldenpong.goldenpong.repositories.legacy;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import es.goldenpong.goldenpong.models.Match;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

public class MatchJsonRepository {
    private static final Logger log = LoggerFactory.getLogger(MatchJsonRepository.class);

    private final Gson gson = new Gson();
    private final File file;

    private final Type listType = new TypeToken<ArrayList<Match>>(){}.getType();
    public static Integer ids = 0;
    private List<Match> matches = new ArrayList<>();

    public MatchJsonRepository(String filePath) {
        this.file = new File(filePath);
        init();
    }

    public void init() {
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            if (!file.exists() && file.createNewFile()) {
                log.debug("File created: {}", file.getAbsolutePath());
            }
        } catch (IOException e) {
            throw new RuntimeException("Error initializing file", e);
        }

        ids = 0;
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

    private boolean isValidMatch(Match match) {
        return match != null
                && match.getId() != null
                && match.getDate() != null && !match.getDate().isBlank()
                && match.getPlayer1Id() != null
                && match.getPlayer2Id() != null
                && match.getPoints1() != null
                && match.getPoints2() != null;
    }

    private boolean areValidMatches(List<Match> list) {
        for (Match match : list) {
            if (!isValidMatch(match)) {
                return false;
            }
        }
        return true;
    }

    private List<Match> recoverCorruptedFile(String reason) {
        Path sourcePath = file.toPath();
        Path backupPath = sourcePath.resolveSibling(file.getName() + ".bak");
        try {
            Files.move(sourcePath, backupPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Error backing up corrupted file " + file.getName(), e);
        }

        ids = 0;
        matches = new ArrayList<>();
        writeMatches();

        log.warn("File {} was corrupted ({}). It has been renamed to {} and a new one was created.",
                file.getAbsolutePath(), reason, backupPath.toAbsolutePath());

        return new ArrayList<>();
    }

    private List<Match> readMatches() {
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }

        boolean corrupted = false;
        String reason = null;
        List<Match> loadedMatches = new ArrayList<>();

        try (FileReader reader = new FileReader(file)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (element == null || element.isJsonNull()) {
                return new ArrayList<>();
            }

            if (element.isJsonArray()) {
                List<Match> existingMatches = gson.fromJson(element, listType);
                if (existingMatches != null) {
                    loadedMatches = existingMatches;
                }
            } else if (element.isJsonObject()) {
                Match single = gson.fromJson(element, Match.class);
                loadedMatches.add(single);
            } else {
                corrupted = true;
                reason = "JSON root is neither an array nor an object";
            }

            if (!corrupted && !areValidMatches(loadedMatches)) {
                corrupted = true;
                reason = "Found null records or records with missing required fields";
            }
        } catch (JsonParseException e) {
            corrupted = true;
            reason = e.getMessage();
        } catch (IOException e) {
            throw new RuntimeException("Error reading file", e);
        }

        if (corrupted) {
            return recoverCorruptedFile(reason);
        }

        for (Match m : loadedMatches) {
            if (m.getId() > ids) {
                ids = m.getId();
            }
        }

        return loadedMatches;
    }

    private void writeMatches() {
        try (FileWriter writer = new FileWriter(file)) {
            gson.toJson(matches, writer);
        } catch (IOException e) {
            throw new RuntimeException("Error writing file", e);
        }
    }

    public Match save(Match match) {
        matches = readMatches();

        if (match.getId() == null) {
            match.setId(++ids);
        } else {
            for (Match m : matches) {
                if (m != null && match.getId().equals(m.getId())) {
                    throw new IllegalArgumentException("A match already exists with ID: " + match.getId());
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

    public List<Match> findAll() {
        matches = readMatches();
        return matches.stream()
                .filter(this::isActive)
                .toList();
    }

    public Optional<Match> findById(Integer id) {
        matches = readMatches();
        return matches.stream()
                .filter(m -> id != null && id.equals(m.getId()) && isActive(m))
                .findFirst();
    }

    public Match update(Match match) {
        if (match.getId() == null) {
            throw new IllegalArgumentException("Match must have an ID to be updated");
        }

        matches = readMatches();

        for (int i = 0; i < matches.size(); i++) {
            if (isActive(matches.get(i)) && match.getId().equals(matches.get(i).getId())) {
                matches.set(i, match);
                writeMatches();
                return match;
            }
        }

        throw new NoSuchElementException("No match found with ID: " + match.getId());
    }

    public void deleteById(Integer id) {
        matches = readMatches();

        Optional<Match> target = matches.stream()
                .filter(m -> id != null && id.equals(m.getId()) && isActive(m))
                .findFirst();

        if (target.isEmpty()) {
            throw new NoSuchElementException("No match found with ID: " + id);
        }

        target.get().setActive(false);
        writeMatches();
    }
}
