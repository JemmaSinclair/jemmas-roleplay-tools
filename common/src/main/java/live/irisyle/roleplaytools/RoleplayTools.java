package live.irisyle.roleplaytools;

import live.irisyle.roleplaytools.chat.ChatRouter;
import live.irisyle.roleplaytools.command.CharacterCommands;
import live.irisyle.roleplaytools.command.MeetCommands;
import live.irisyle.roleplaytools.command.ModCommands;
import live.irisyle.roleplaytools.command.RoleplayChatCommands;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.network.ModNetworking;
import live.irisyle.roleplaytools.onboarding.PlayerOnboardingHandler;
import live.irisyle.roleplaytools.platform.PlatformBridge;
import live.irisyle.roleplaytools.registry.ModRegistries;

/**
 * Main cross-loader entrypoint for Jemma's Roleplay Tools.
 *
 * <p>Both Fabric and NeoForge delegate their common startup here so gameplay features, registries,
 * and commands live in one shared place.
 */
public final class RoleplayTools {

    private RoleplayTools() {
        // Utility class
    }

    /** Initializes shared mod systems. Called once by the active loader during startup. */
    public static void init() {
        RoleplayToolsConstants.LOGGER.info(
                "Initializing {} on {} (config dir: {})",
                RoleplayToolsConstants.MOD_NAME,
                PlatformBridge.getPlatformName(),
                PlatformBridge.getConfigDirectory());

        ConfigManager.init();
        ModRegistries.registerAll();
        ModNetworking.registerCommon();
        PlayerOnboardingHandler.register();
        ChatRouter.register();

        ModCommands.register();
        CharacterCommands.register();
        MeetCommands.register();
        RoleplayChatCommands.register();
    }
}
