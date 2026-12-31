package live.irisyle.roleplaytools;

import net.minecraft.server.MinecraftServer;

/**
 * Determines whether Jemma's Roleplay Tools should be active for a given server instance.
 *
 * <p>This mod is designed for multiplayer servers and intentionally remains dormant in
 * singleplayer worlds so solo gameplay is never interrupted.
 */
public final class RoleplayEnvironment {

    private RoleplayEnvironment() {
        // Utility class
    }

    /**
     * Returns {@code true} only for multiplayer servers (dedicated servers or published LAN worlds).
     * Pure singleplayer integrated servers return {@code false}.
     */
    public static boolean isMultiplayerActive(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        return isMultiplayerActive(server.isDedicatedServer(), server.isPublished());
    }

    /** Pure-Java helper for testing multiplayer activation rules. */
    public static boolean isMultiplayerActive(boolean dedicatedServer, boolean publishedLan) {
        return dedicatedServer || publishedLan;
    }
}
