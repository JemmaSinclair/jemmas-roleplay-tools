package live.irisyle.roleplaytools.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Registers the in-game configuration screen with Fabric's Mod Menu.
 *
 * <p>Opens Cloth Config when installed, or falls back to the built-in vanilla toggle screen.
 */
public final class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return live.irisyle.roleplaytools.client.config.ConfigScreenFactory::create;
    }
}
