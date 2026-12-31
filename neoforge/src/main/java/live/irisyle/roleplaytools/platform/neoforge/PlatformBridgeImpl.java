package live.irisyle.roleplaytools.platform.neoforge;

import java.nio.file.Path;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;

/**
 * NeoForge implementation of {@link live.irisyle.roleplaytools.platform.PlatformBridge}.
 *
 * <p>Methods in this class are invoked automatically by Architectury's {@code @ExpectPlatform}
 * bytecode transformation.
 */
public final class PlatformBridgeImpl {

    private PlatformBridgeImpl() {
        // Utility class
    }

    public static String getPlatformName() {
        return "NeoForge";
    }

    public static boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    public static boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    public static Path getConfigDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static String getModVersion() {
        return ModList.get()
                .getModContainerById(RoleplayToolsConstants.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }
}
