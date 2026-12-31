package live.irisyle.roleplaytools.neoforge;

import live.irisyle.roleplaytools.RoleplayTools;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * NeoForge entrypoint that delegates shared initialization to {@link RoleplayTools} and
 * client-only initialization to {@link RoleplayToolsNeoForgeClient}.
 */
@Mod(RoleplayToolsConstants.MOD_ID)
public final class RoleplayToolsNeoForge {

    public RoleplayToolsNeoForge(ModContainer modContainer) {
        RoleplayTools.init();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            RoleplayToolsNeoForgeClient.init(modContainer);
        }
    }
}
