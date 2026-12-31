package live.irisyle.roleplaytools.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;
import java.nio.file.Path;

/**
 * Cross-loader bridge for platform-specific environment queries.
 *
 * <p>Architectury rewrites calls to {@link ExpectPlatform} methods at build time to invoke the
 * matching {@code PlatformBridgeImpl} class in the active loader module ({@code fabric} or {@code
 * neoforge}).
 */
public final class PlatformBridge {

    private PlatformBridge() {
        // Utility class
    }

    /**
     * Returns the human-readable name of the active mod loader (e.g. {@code "Fabric"} or {@code
     * "NeoForge"}).
     */
    @ExpectPlatform
    public static String getPlatformName() {
        throw new AssertionError("Implemented by platform module");
    }

    /**
     * Checks whether another mod with the given mod ID is currently loaded.
     *
     * @param modId the target mod's identifier
     * @return {@code true} if the mod is present in the runtime environment
     */
    @ExpectPlatform
    public static boolean isModLoaded(String modId) {
        throw new AssertionError("Implemented by platform module");
    }

    /** Returns {@code true} when running inside a local development workspace. */
    @ExpectPlatform
    public static boolean isDevelopmentEnvironment() {
        throw new AssertionError("Implemented by platform module");
    }

    /** Returns the root configuration directory for the active Minecraft instance. */
    @ExpectPlatform
    public static Path getConfigDirectory() {
        throw new AssertionError("Implemented by platform module");
    }

    /** Returns the installed version string of Jemma's Roleplay Tools. */
    @ExpectPlatform
    public static String getModVersion() {
        throw new AssertionError("Implemented by platform module");
    }
}
