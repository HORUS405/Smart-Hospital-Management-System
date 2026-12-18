package com.hospital.persistence;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.hospital.exception.DataPersistenceException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Safe, atomic JSON file-based implementation of {@link Repository}.
 * <p>
 * Scenario 2 resilience:
 * <ul>
 *     <li>Writes atomically via a temporary file and maintains a {@code .bak} backup.</li>
 *     <li>If the primary file is corrupted on load, automatically attempts recovery from {@code .bak}
 *     and quarantines the corrupted file instead of crashing the application.</li>
 *     <li>If a write fails (e.g., read-only directory or I/O error), rolls back in-memory state
 *     and throws {@link DataPersistenceException} cleanly so the UI stays operational.</li>
 * </ul>
 */
public class FileRepository<T, ID> implements Repository<T, ID> {
    private final Path filePath;
    private final Path backupPath;
    private final Type listType;
    private final Function<T, ID> idExtractor;
    private final Gson gson;
    private final Map<ID, T> store = new LinkedHashMap<>();
    private String lastRecoveryWarning;

    public FileRepository(Path filePath, Class<T> entityClass, Function<T, ID> idExtractor) {
        this(filePath, TypeToken.getParameterized(List.class, entityClass).getType(), idExtractor);
    }

    public FileRepository(Path filePath, Type listType, Function<T, ID> idExtractor) {
        this.filePath = filePath;
        this.backupPath = Path.of(filePath.toString() + ".bak");
        this.listType = listType;
        this.idExtractor = idExtractor;
        this.gson = GsonProvider.createGson();
        loadSafely();
    }

    public Path getFilePath() {
        return filePath;
    }

    public String getLastRecoveryWarning() {
        return lastRecoveryWarning;
    }

    @Override
    public synchronized T save(T entity) {
        if (entity == null) {
            throw new DataPersistenceException("Cannot save null entity to " + filePath.getFileName());
        }
        ID id = idExtractor.apply(entity);
        if (id == null) {
            throw new DataPersistenceException("Entity ID cannot be null when saving to " + filePath.getFileName());
        }
        boolean hadPrevious = store.containsKey(id);
        T previous = store.get(id);
        store.put(id, entity);
        try {
            persistToDisk();
            return entity;
        } catch (DataPersistenceException ex) {
            // Rollback in-memory store to preserve consistency on disk failure
            if (hadPrevious) {
                store.put(id, previous);
            } else {
                store.remove(id);
            }
            throw ex;
        }
    }

    @Override
    public synchronized Optional<T> findById(ID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public synchronized List<T> findBy(Predicate<T> predicate) {
        return store.values().stream()
                .filter(predicate)
                .collect(Collectors.toList());
    }

    @Override
    public synchronized boolean existsById(ID id) {
        return store.containsKey(id);
    }

    @Override
    public synchronized boolean deleteById(ID id) {
        if (!store.containsKey(id)) {
            return false;
        }
        T removed = store.remove(id);
        try {
            persistToDisk();
            return true;
        } catch (DataPersistenceException ex) {
            store.put(id, removed);
            throw ex;
        }
    }

    @Override
    public synchronized long count() {
        return store.size();
    }

    @Override
    public synchronized void reload() {
        store.clear();
        loadSafely();
    }

    private void loadSafely() {
        lastRecoveryWarning = null;
        if (!Files.exists(filePath)) {
            if (Files.exists(backupPath)) {
                tryRecoverFromBackup("Primary data file missing; recovered from backup: " + backupPath.getFileName());
            }
            return;
        }
        try {
            loadFromPath(filePath);
        } catch (IOException | JsonParseException ex) {
            // Attempt automatic recovery from backup without crashing
            quarantineCorruptFile();
            if (Files.exists(backupPath)) {
                tryRecoverFromBackup("Corrupted file " + filePath.getFileName()
                        + " was quarantined and recovered from backup.");
            } else {
                store.clear();
                lastRecoveryWarning = "Corrupted file " + filePath.getFileName()
                        + " could not be read and no backup existed; initialized empty store.";
            }
        }
    }

    private void tryRecoverFromBackup(String warningMessage) {
        try {
            loadFromPath(backupPath);
            lastRecoveryWarning = warningMessage;
            try {
                persistToDisk();
            } catch (DataPersistenceException ignored) {
                // Keep in-memory recovered data even if disk is currently unwritable
            }
        } catch (IOException | JsonParseException backupEx) {
            store.clear();
            lastRecoveryWarning = "Both primary and backup files for " + filePath.getFileName()
                    + " failed to load; started with empty store.";
        }
    }

    private void quarantineCorruptFile() {
        try {
            Path corruptPath = Path.of(filePath.toString() + ".corrupt." + System.currentTimeMillis());
            Files.move(filePath, corruptPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // Best-effort quarantine
        }
    }

    private void loadFromPath(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            List<T> items = gson.fromJson(reader, listType);
            store.clear();
            if (items != null) {
                for (T item : items) {
                    if (item != null) {
                        ID id = idExtractor.apply(item);
                        if (id != null) {
                            store.put(id, item);
                        }
                    }
                }
            }
        }
    }

    private void persistToDisk() {
        try {
            Path parent = filePath.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            // Write to temporary file first (atomic save strategy)
            Path tempFile = Path.of(filePath.toString() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                gson.toJson(new ArrayList<>(store.values()), listType, writer);
            }
            // Keep backup of last known good file
            if (Files.exists(filePath)) {
                try {
                    Files.copy(filePath, backupPath, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                    // Backup copy is best-effort
                }
            }
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | SecurityException ex) {
            throw new DataPersistenceException(
                    "Failed to save data to " + filePath.getFileName() + ": " + ex.getMessage(), ex);
        }
    }
}
