package live.irisyle.roleplaytools;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared constants and identifier helpers for Jemma's Roleplay Tools.
 *
 * <p>Keep mod-wide identifiers centralized here so common, Fabric, and NeoForge code always agree
 * on namespaces, translation keys, and logging names.
 */
public final class RoleplayToolsConstants {

    public static final String MOD_ID = "jemmas_roleplay_tools";
    public static final String MOD_NAME = "Jemma's Roleplay Tools";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private RoleplayToolsConstants() {
        // Utility class
    }

    /**
     * Creates a {@link ResourceLocation} namespaced to this mod.
     *
     * @param path the resource path (e.g. {@code "director_wand"})
     * @return a namespaced resource location ({@code jemmas_roleplay_tools:<path>})
     */
    public static ResourceLocation id(String path) {
        Objects.requireNonNull(path, "Resource path must not be null");
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /**
     * Builds a standardized translation key for language files.
     *
     * @param category the key prefix (e.g. {@code "command"}, {@code "item"}, {@code "gui"})
     * @param key the specific translation entry (e.g. {@code "info.header"})
     * @return {@code <category>.jemmas_roleplay_tools.<key>}
     */
    public static String translationKey(String category, String key) {
        Objects.requireNonNull(category, "Translation category must not be null");
        Objects.requireNonNull(key, "Translation key must not be null");
        return category + "." + MOD_ID + "." + key;
    }
}
