package live.irisyle.roleplaytools.character;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side cache of synced player character names used for rendering overhead nameplates.
 *
 * <p>Populated via {@link live.irisyle.roleplaytools.network.CharacterNameSyncPayload} whenever a
 * player joins a server or updates their character name, and cleared on disconnect.
 */
public final class ClientCharacterNameCache {

    private static final Map<UUID, String> NAMES = new ConcurrentHashMap<>();
    private static volatile boolean showAboveHead = true;

    private ClientCharacterNameCache() {
        // Utility class
    }

    public static void applyUpdate(
            boolean clearExisting, boolean showAboveHeadSetting, Map<UUID, String> updates) {
        showAboveHead = showAboveHeadSetting;
        if (clearExisting) {
            NAMES.clear();
        }
        for (Map.Entry<UUID, String> entry : updates.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isBlank()) {
                NAMES.remove(entry.getKey());
            } else {
                NAMES.put(entry.getKey(), entry.getValue());
            }
        }
    }

    public static Optional<String> getName(UUID playerId) {
        return Optional.ofNullable(NAMES.get(playerId));
    }

    public static boolean isShowAboveHead() {
        return showAboveHead;
    }

    public static void clear() {
        NAMES.clear();
        showAboveHead = true;
    }
}
