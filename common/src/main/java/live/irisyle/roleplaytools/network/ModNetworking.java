package live.irisyle.roleplaytools.network;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import java.util.Map;
import java.util.UUID;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.character.ClientCharacterNameCache;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Cross-loader networking registration and helpers for syncing character identity to clients.
 */
public final class ModNetworking {

    private ModNetworking() {
        // Utility class
    }

    /**
     * Registers S2C payload types on dedicated servers. On physical clients, {@link
     * #registerClient()} registers both the payload type and receiver in one call.
     */
    public static void registerCommon() {
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(
                    CharacterNameSyncPayload.TYPE, CharacterNameSyncPayload.STREAM_CODEC);
        }
    }

    /** Registers client-side S2C receivers and disconnect cleanup. */
    public static void registerClient() {
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                CharacterNameSyncPayload.TYPE,
                CharacterNameSyncPayload.STREAM_CODEC,
                (payload, context) ->
                        context.queue(
                                () ->
                                        ClientCharacterNameCache.applyUpdate(
                                                payload.clearExisting(),
                                                payload.showAboveHead(),
                                                payload.names())));

        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> ClientCharacterNameCache.clear());
    }

    /** Sends a full snapshot of all active character names to a single player. */
    public static void syncAllToPlayer(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        CharacterProfileStore store = CharacterProfileStore.get(server);
        CharacterNameSyncPayload payload =
                new CharacterNameSyncPayload(
                        true, isOverheadNameplateEnabled(), store.getAllActiveNames());
        NetworkManager.sendToPlayer(player, payload);
    }

    /** Broadcasts a full snapshot to every online player (e.g. after {@code /jrt reload}). */
    public static void syncAllToEveryone(MinecraftServer server) {
        CharacterProfileStore store = CharacterProfileStore.get(server);
        CharacterNameSyncPayload payload =
                new CharacterNameSyncPayload(
                        true, isOverheadNameplateEnabled(), store.getAllActiveNames());
        NetworkManager.sendToPlayers(server.getPlayerList().getPlayers(), payload);
    }

    /** Broadcasts a single player's updated (or cleared) character name to all online players. */
    public static void broadcastNameUpdate(
            MinecraftServer server, UUID playerId, String characterName) {
        CharacterNameSyncPayload payload =
                new CharacterNameSyncPayload(
                        false,
                        isOverheadNameplateEnabled(),
                        Map.of(playerId, characterName == null ? "" : characterName));
        NetworkManager.sendToPlayers(server.getPlayerList().getPlayers(), payload);
    }

    private static boolean isOverheadNameplateEnabled() {
        RoleplayToolsConfig.CharacterConfig cfg = ConfigManager.get().character;
        return cfg.enabled && cfg.showAboveHead;
    }
}
