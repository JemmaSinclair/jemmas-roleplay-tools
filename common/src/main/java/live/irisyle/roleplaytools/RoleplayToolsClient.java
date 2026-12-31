package live.irisyle.roleplaytools;

import live.irisyle.roleplaytools.network.ModNetworking;
import live.irisyle.roleplaytools.platform.PlatformBridge;

/**
 * Client-only cross-loader entrypoint for Jemma's Roleplay Tools.
 *
 * <p>Keep keybinds, screens, HUD overlays, and client renderers wired through this class so
 * dedicated servers never attempt to load client-only Minecraft classes.
 */
public final class RoleplayToolsClient {

    private RoleplayToolsClient() {
        // Utility class
    }

    /** Initializes client-side systems. Called only on the physical client. */
    public static void initClient() {
        RoleplayToolsConstants.LOGGER.debug(
                "Initializing {} client hooks on {}",
                RoleplayToolsConstants.MOD_NAME,
                PlatformBridge.getPlatformName());

        ModNetworking.registerClient();
    }
}
