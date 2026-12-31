package live.irisyle.roleplaytools.fabric;

import live.irisyle.roleplaytools.RoleplayTools;
import net.fabricmc.api.ModInitializer;

/** Fabric common entrypoint that delegates startup to {@link RoleplayTools}. */
public final class RoleplayToolsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        RoleplayTools.init();
    }
}
