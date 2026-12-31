package live.irisyle.roleplaytools.platform.fabric;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Fabric implementation of {@link live.irisyle.roleplaytools.platform.PlatformBridge}.
 *
 * <p>Methods in this class are invoked automatically by Architectury's {@code @ExpectPlatform}
 * bytecode transformation.
 */
public final class PlatformBridgeImpl {

    private PlatformBridgeImpl() {
        // Utility class
    }

    public static String getPlatformName() {
        return "Fabric";
    }

    public static boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    public static Path getConfigDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
