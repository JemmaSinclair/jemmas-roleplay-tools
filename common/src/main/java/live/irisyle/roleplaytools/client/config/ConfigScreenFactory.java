package live.irisyle.roleplaytools.client.config;

import dev.architectury.networking.NetworkManager;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.SaveConfigPayload;
import live.irisyle.roleplaytools.platform.PlatformBridge;
import net.minecraft.client.gui.screens.Screen;

/**
 * Selects the richest available in-game configuration screen for the current modpack.
 *
 * <p>Uses Cloth Config when installed (on both Fabric and NeoForge), and falls back to the full
 * 4-tab {@link RoleplayConfigScreen} when Cloth Config is absent or when editing live server config
 * remotely via {@code /jrt config}.
 */
public final class ConfigScreenFactory {

    private ConfigScreenFactory() {
        // Utility class
    }

    /** Creates a local configuration screen that saves to disk and returns to {@code parent}. */
    public static Screen create(Screen parent) {
        if (isClothConfigLoaded()) {
            try {
                return ClothConfigScreenBuilder.create(parent);
            } catch (LinkageError | RuntimeException ex) {
                RoleplayToolsConstants.LOGGER.warn(
                        "Cloth Config was detected but failed to build config screen; using built-in 4-tab UI.",
                        ex);
            }
        }
        return new RoleplayConfigScreen(parent);
    }

    /**
     * Creates a live server configuration screen for OP admins using {@code /jrt config}. Saving
     * sends {@link SaveConfigPayload} back to the multiplayer server.
     */
    public static Screen createRemote(Screen parent, String configJson) {
        RoleplayToolsConfig serverCopy = ConfigManager.fromJson(configJson);
        return new RoleplayConfigScreen(
                parent,
                serverCopy,
                updated ->
                        NetworkManager.sendToServer(
                                new SaveConfigPayload(ConfigManager.toJson(updated))),
                true);
    }

    private static boolean isClothConfigLoaded() {
        return PlatformBridge.isModLoaded("cloth-config")
                || PlatformBridge.isModLoaded("cloth_config")
                || PlatformBridge.isModLoaded("cloth-config2");
    }
}
