package live.irisyle.roleplaytools.neoforge;

import live.irisyle.roleplaytools.RoleplayTools;
import live.irisyle.roleplaytools.RoleplayToolsClient;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * NeoForge entrypoint that delegates shared initialization to {@link RoleplayTools} and
 * client-only initialization to {@link RoleplayToolsClient}.
 */
@Mod(RoleplayToolsConstants.MOD_ID)
public final class RoleplayToolsNeoForge {

    public RoleplayToolsNeoForge() {
        RoleplayTools.init();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            RoleplayToolsClient.initClient();
        }
    }
}
