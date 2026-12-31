package live.irisyle.roleplaytools.neoforge;

import live.irisyle.roleplaytools.RoleplayToolsClient;
import live.irisyle.roleplaytools.client.config.ConfigScreenFactory;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only NeoForge wiring for {@link RoleplayToolsClient} and NeoForge's built-in Mods screen
 * (also automatically discovered by Configured and Catalogue).
 */
final class RoleplayToolsNeoForgeClient {

    private RoleplayToolsNeoForgeClient() {
        // Utility class
    }

    static void init(ModContainer modContainer) {
        RoleplayToolsClient.initClient();
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> ConfigScreenFactory.create(parent));
    }
}
