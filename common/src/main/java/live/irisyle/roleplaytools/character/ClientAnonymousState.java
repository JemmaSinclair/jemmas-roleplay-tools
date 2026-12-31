package live.irisyle.roleplaytools.character;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import live.irisyle.roleplaytools.network.AnonymousStateSyncPayload;

/**
 * Client-side cache of server-synced Anonymous Character settings, nametag occlusion rules, and the
 * set of players the local player has met via {@code /meet}.
 *
 * <p>Contains zero references to {@code net.minecraft.client.*} so it is safe to query from common
 * mixins without risking classloading issues on dedicated servers.
 */
public final class ClientAnonymousState {

    private static final Set<UUID> KNOWN_PLAYERS = ConcurrentHashMap.newKeySet();

    private static volatile UUID localPlayerId;
    private static volatile boolean anonymousEnabled = false;
    private static volatile boolean blockNametagsThroughBlocks = false;
    private static volatile boolean hideNametagCompletely = false;
    private static volatile String unknownDisplayName = "???";

    private ClientAnonymousState() {
        // Utility class
    }

    public static void setLocalPlayerId(UUID playerId) {
        localPlayerId = playerId;
    }

    public static void applySync(AnonymousStateSyncPayload payload) {
        anonymousEnabled = payload.anonymousEnabled();
        blockNametagsThroughBlocks = payload.blockNametagsThroughBlocks();
        hideNametagCompletely = payload.hideNametagCompletely();
        unknownDisplayName =
                payload.unknownDisplayName() == null || payload.unknownDisplayName().isBlank()
                        ? "???"
                        : payload.unknownDisplayName();
        if (payload.clearKnown()) {
            KNOWN_PLAYERS.clear();
        }
        if (payload.knownPlayerIds() != null) {
            KNOWN_PLAYERS.addAll(payload.knownPlayerIds());
        }
    }

    public static boolean isAnonymousEnabled() {
        return anonymousEnabled;
    }

    public static boolean isBlockNametagsThroughBlocks() {
        return blockNametagsThroughBlocks;
    }

    public static boolean isHideNametagCompletely() {
        return hideNametagCompletely;
    }

    public static String getUnknownDisplayName() {
        return unknownDisplayName;
    }

    /**
     * Returns {@code true} when Anonymous Mode is active and {@code targetId} is another player
     * whom the local player has not yet met.
     */
    public static boolean isUnknownStranger(UUID targetId) {
        if (!anonymousEnabled || targetId == null) {
            return false;
        }
        if (targetId.equals(localPlayerId)) {
            return false;
        }
        return !KNOWN_PLAYERS.contains(targetId);
    }

    public static void clear() {
        KNOWN_PLAYERS.clear();
        localPlayerId = null;
        anonymousEnabled = false;
        blockNametagsThroughBlocks = false;
        hideNametagCompletely = false;
        unknownDisplayName = "???";
    }
}
