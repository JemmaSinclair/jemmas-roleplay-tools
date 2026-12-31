package live.irisyle.roleplaytools.fabric;

import live.irisyle.roleplaytools.RoleplayToolsClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric client-only entrypoint that delegates startup to {@link RoleplayToolsClient}. */
public final class RoleplayToolsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        RoleplayToolsClient.initClient();
    }
}
