package live.irisyle.roleplaytools.client.config;

import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.platform.PlatformBridge;
import net.minecraft.client.gui.screens.Screen;

/**
 * Selects the richest available in-game configuration screen for the current modpack.
 *
 * <p>Uses Cloth Config when installed (on both Fabric and NeoForge), and seamlessly falls back to a
 * built-in vanilla toggle screen when Cloth Config is absent.
 */
public final class ConfigScreenFactory {

    private ConfigScreenFactory() {
        // Utility class
    }

    /**
     * Creates a configuration screen that returns to {@code parent} when closed.
     *
     * @param parent the calling screen (e.g. Mod Menu or NeoForge Mods screen)
     * @return a Cloth Config screen if available, otherwise {@link FallbackConfigScreen}
     */
    public static Screen create(Screen parent) {
        if (isClothConfigLoaded()) {
            try {
                return ClothConfigScreenBuilder.create(parent);
            } catch (LinkageError | RuntimeException ex) {
                RoleplayToolsConstants.LOGGER.warn(
                        "Cloth Config was detected but failed to build config screen; using fallback UI.",
                        ex);
            }
        }
        return new FallbackConfigScreen(parent);
    }

    private static boolean isClothConfigLoaded() {
        return PlatformBridge.isModLoaded("cloth-config")
                || PlatformBridge.isModLoaded("cloth_config")
                || PlatformBridge.isModLoaded("cloth-config2");
    }
}
