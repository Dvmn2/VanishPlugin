package net.dvmn2.vanishplugin.storage;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reads and writes data.yml. Main thread only: the file is tiny and changes only on commands,
 * so it is written synchronously, which also keeps the writes in order.
 */
public final class PlayerStateStore {

    private static final int FORMAT_VERSION = 1;
    private static final String PLAYERS = "players";

    private final Path file;
    private final Logger log;

    public PlayerStateStore(Path file, Logger log) {
        this.file = file;
        this.log = log;
    }

    public Map<UUID, PlayerState> load() {
        Map<UUID, PlayerState> result = new HashMap<>();
        if (!Files.exists(file)) {
            return result;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (IOException | InvalidConfigurationException ex) {
            log.log(Level.SEVERE, "Could not read " + file.getFileName() + "; a copy is kept as .broken", ex);
            backup();
            return result;
        }
        ConfigurationSection players = yaml.getConfigurationSection(PLAYERS);
        if (players == null) {
            return result;
        }
        PlayerState defaults = PlayerState.defaults();
        for (String key : players.getKeys(false)) {
            ConfigurationSection section = players.getConfigurationSection(key);
            UUID id = parseId(key);
            if (section == null || id == null) {
                log.warning("Skipping invalid entry '" + key + "' in " + file.getFileName());
                continue;
            }
            result.put(id, new PlayerState(
                    section.getBoolean("vanished", defaults.vanished()),
                    section.getBoolean("pickup-visible", defaults.pickupVisible()),
                    section.getBoolean("pickup-vanished", defaults.pickupVanished())));
        }
        return result;
    }

    public void save(Map<UUID, PlayerState> states) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("version", FORMAT_VERSION);
        states.forEach((id, state) -> {
            String path = PLAYERS + "." + id + ".";
            yaml.set(path + "vanished", state.vanished());
            yaml.set(path + "pickup-visible", state.pickupVisible());
            yaml.set(path + "pickup-vanished", state.pickupVanished());
        });
        try {
            writeAtomically(yaml.saveToString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            log.log(Level.SEVERE, "Could not save " + file.getFileName(), ex);
        }
    }

    private void writeAtomically(byte[] bytes) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, bytes);
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void backup() {
        try {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.log(Level.SEVERE, "Could not back up " + file.getFileName(), ex);
        }
    }

    private static @Nullable UUID parseId(String key) {
        try {
            return UUID.fromString(key);
        } catch (IllegalArgumentException ex) {
            // Reported by the caller together with the file name.
            return null;
        }
    }
}
