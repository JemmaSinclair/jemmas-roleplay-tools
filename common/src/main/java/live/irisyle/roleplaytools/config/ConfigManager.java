package live.irisyle.roleplaytools.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.platform.PlatformBridge;

/**
 * Loads, saves, and reloads {@link RoleplayToolsConfig} from a human-readable JSON file.
 *
 * <p>Default file location: {@code <instance>/config/jemmas_roleplay_tools.json}.
 */
public final class ConfigManager {

    public static final String FILE_NAME = RoleplayToolsConstants.MOD_ID + ".json";

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static volatile RoleplayToolsConfig current = new RoleplayToolsConfig();
    private static volatile Path configPath;

    private ConfigManager() {
        // Utility class
    }

    /** Initializes the config manager using the active mod loader's config directory. */
    public static void init() {
        Path path = PlatformBridge.getConfigDirectory().resolve(FILE_NAME);
        load(path);
    }

    /** Returns the active configuration instance. Always non-null. */
    public static RoleplayToolsConfig get() {
        return current;
    }

    /** Returns the resolved path of the active config file, if initialized. */
    public static Path getConfigPath() {
        return configPath;
    }

    /**
     * Loads configuration from the given path, creating a default file if it does not yet exist.
     *
     * @param path path to the JSON config file
     * @return the loaded and sanitized configuration
     */
    public static synchronized RoleplayToolsConfig load(Path path) {
        configPath = path;

        if (!Files.exists(path)) {
            RoleplayToolsConfig defaults = new RoleplayToolsConfig();
            defaults.sanitize();
            current = defaults;
            save();
            RoleplayToolsConstants.LOGGER.info("Created default config at {}", path);
            return current;
        }

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            RoleplayToolsConfig loaded = GSON.fromJson(reader, RoleplayToolsConfig.class);
            if (loaded == null) {
                loaded = new RoleplayToolsConfig();
            }
            loaded.sanitize();
            current = loaded;
            // Re-save so newly added fields from mod updates appear cleanly in the file.
            save();
            RoleplayToolsConstants.LOGGER.info("Loaded config from {}", path);
        } catch (IOException | JsonParseException ex) {
            RoleplayToolsConstants.LOGGER.error(
                    "Failed to read config at {}; falling back to defaults.", path, ex);
            RoleplayToolsConfig fallback = new RoleplayToolsConfig();
            fallback.sanitize();
            current = fallback;
        }

        return current;
    }

    /** Reloads the config file from disk using the previously initialized path. */
    public static synchronized RoleplayToolsConfig reload() {
        if (configPath == null) {
            init();
            return current;
        }
        return load(configPath);
    }

    /** Writes the active configuration to disk in pretty-printed UTF-8 JSON. */
    public static synchronized void save() {
        if (configPath == null) {
            return;
        }

        current.sanitize();
        try {
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
                GSON.toJson(current, writer);
            }
        } catch (IOException ex) {
            RoleplayToolsConstants.LOGGER.error("Failed to save config to {}", configPath, ex);
        }
    }

    /** Serializes a configuration instance to pretty-printed JSON. */
    public static String toJson(RoleplayToolsConfig config) {
        RoleplayToolsConfig target = config == null ? new RoleplayToolsConfig() : config;
        target.sanitize();
        return GSON.toJson(target);
    }

    /** Parses and sanitizes a configuration instance from a JSON string. */
    public static RoleplayToolsConfig fromJson(String json) {
        if (json == null || json.isBlank()) {
            RoleplayToolsConfig defaults = new RoleplayToolsConfig();
            defaults.sanitize();
            return defaults;
        }
        RoleplayToolsConfig parsed = GSON.fromJson(json, RoleplayToolsConfig.class);
        if (parsed == null) {
            parsed = new RoleplayToolsConfig();
        }
        parsed.sanitize();
        return parsed;
    }

    /** Creates an isolated deep copy of the active configuration for safe in-game editing. */
    public static RoleplayToolsConfig copyCurrent() {
        return fromJson(toJson(current));
    }

    /** Replaces the active configuration and persists it to disk. */
    public static synchronized void replaceAndSave(RoleplayToolsConfig updated) {
        if (updated == null) {
            return;
        }
        updated.sanitize();
        current = updated;
        save();
    }
}
