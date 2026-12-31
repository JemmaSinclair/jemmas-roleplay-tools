package live.irisyle.roleplaytools.client.config;

import dev.architectury.networking.NetworkManager;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.RequestConfigPayload;
import live.irisyle.roleplaytools.network.SaveConfigPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Central config screen factory used by all config menu mods (Mod Menu, NeoForge Mods, Configured,
 * Catalogue) and {@code /jrt config}.
 *
 * <p>Always opens our custom 5-tab {@link RoleplayConfigScreen}. When connected to a multiplayer
 * server, enforces operator ({@code /op}) permission and syncs live server config automatically.
 */
public final class ConfigScreenFactory {

    private ConfigScreenFactory() {
        // Utility class
    }

    /**
     * Opens the custom config screen from a config menu mod (Mod Menu, NeoForge Mods, etc.).
     *
     * <p>If currently connected to a multiplayer server: non-OP players see {@link
     * OpRequiredConfigScreen}, while OP players automatically request and edit the live server
     * config. On the title screen, edits the local config file.
     */
    public static Screen create(Screen parent) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            if (!mc.player.hasPermissions(2)) {
                return new OpRequiredConfigScreen(parent);
            }

            // Connected as OP: request live server config so the screen populates with server state.
            if (!mc.isLocalServer()) {
                NetworkManager.sendToServer(new RequestConfigPayload());
                return createRemote(parent, ConfigManager.toJson(ConfigManager.get()));
            }
        }
        return new RoleplayConfigScreen(parent);
    }

    /**
     * Creates a live server configuration screen for OP admins. Saving sends {@link
     * SaveConfigPayload} back to the multiplayer server.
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
}
