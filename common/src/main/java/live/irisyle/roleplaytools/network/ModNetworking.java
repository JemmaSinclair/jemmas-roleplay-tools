package live.irisyle.roleplaytools.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import live.irisyle.roleplaytools.RoleplayEnvironment;
import live.irisyle.roleplaytools.character.CharacterNameValidator;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Cross-loader networking registration and handlers for character nameplate sync, forced onboarding
 * popups, and live OP in-game server configuration editing.
 */
public final class ModNetworking {

    private ModNetworking() {
        // Utility class
    }

    /**
     * Registers C2S receivers (always) and S2C payload types (dedicated server only; physical
     * clients register S2C payload types together with their receivers in {@code ClientNetworking}).
     */
    public static void registerCommon() {
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(
                    CharacterNameSyncPayload.TYPE, CharacterNameSyncPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(
                    AnonymousStateSyncPayload.TYPE, AnonymousStateSyncPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(
                    ShowOnboardingPopupPayload.TYPE, ShowOnboardingPopupPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(
                    OpenConfigScreenPayload.TYPE, OpenConfigScreenPayload.STREAM_CODEC);
        }

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                SubmitCharacterNamePayload.TYPE,
                SubmitCharacterNamePayload.STREAM_CODEC,
                ModNetworking::handleSubmitCharacterName);

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                RequestConfigPayload.TYPE,
                RequestConfigPayload.STREAM_CODEC,
                ModNetworking::handleRequestConfig);

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                SaveConfigPayload.TYPE,
                SaveConfigPayload.STREAM_CODEC,
                ModNetworking::handleSaveConfig);
    }

    private static void handleSubmitCharacterName(
            SubmitCharacterNamePayload payload, NetworkManager.PacketContext context) {
        context.queue(
                () -> {
                    if (!(context.getPlayer() instanceof ServerPlayer player)) {
                        return;
                    }
                    MinecraftServer server = player.getServer();
                    if (!RoleplayEnvironment.isMultiplayerActive(server)) {
                        return;
                    }

                    RoleplayToolsConfig config = ConfigManager.get();
                    if (!config.character.enabled) {
                        closeOnboardingPopup(player);
                        return;
                    }

                    CharacterNameValidator.ValidationResult result =
                            CharacterNameValidator.validate(
                                    payload.characterName(), config.character);
                    if (!result.valid()) {
                        openOnboardingPopup(player, config, result.errorMessage());
                        return;
                    }

                    CharacterProfileStore store = CharacterProfileStore.get(server);
                    store.setCharacterName(
                            player.getUUID(),
                            result.normalizedName(),
                            Instant.now().getEpochSecond());

                    broadcastNameUpdate(server, player.getUUID(), result.normalizedName());
                    closeOnboardingPopup(player);

                    player.sendSystemMessage(
                            Component.literal("Welcome! Your character name is now ")
                                    .withStyle(ChatFormatting.GRAY)
                                    .append(
                                            Component.literal(result.normalizedName())
                                                    .withStyle(
                                                            ChatFormatting.GOLD,
                                                            ChatFormatting.BOLD))
                                    .append(
                                            Component.literal(
                                                            ". This is how you will appear in chat and above your head.")
                                                    .withStyle(ChatFormatting.GRAY)));
                });
    }

    private static void handleRequestConfig(
            RequestConfigPayload payload, NetworkManager.PacketContext context) {
        context.queue(
                () -> {
                    if (!(context.getPlayer() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!player.hasPermissions(2)) {
                        player.sendSystemMessage(
                                Component.literal(
                                                "Server operator (/op) permission is required to view or edit server configuration.")
                                        .withStyle(ChatFormatting.RED));
                        return;
                    }
                    openServerConfigScreen(player);
                });
    }

    private static void handleSaveConfig(
            SaveConfigPayload payload, NetworkManager.PacketContext context) {
        context.queue(
                () -> {
                    if (!(context.getPlayer() instanceof ServerPlayer player)) {
                        return;
                    }
                    MinecraftServer server = player.getServer();
                    if (server == null || !player.hasPermissions(2)) {
                        player.sendSystemMessage(
                                Component.literal(
                                                "You do not have permission to modify server configuration.")
                                        .withStyle(ChatFormatting.RED));
                        return;
                    }

                    RoleplayToolsConfig updated = ConfigManager.fromJson(payload.configJson());
                    ConfigManager.replaceAndSave(updated);

                    if (RoleplayEnvironment.isMultiplayerActive(server)) {
                        syncAllToEveryone(server);
                    }

                    player.sendSystemMessage(
                            Component.literal(
                                            "Saved Jemma's Roleplay Tools server configuration.")
                                    .withStyle(ChatFormatting.GREEN));
                });
    }

    /** Opens (or re-opens with an error message) the forced onboarding popup on a client. */
    public static void openOnboardingPopup(
            ServerPlayer player, RoleplayToolsConfig config, String errorMessage) {
        NetworkManager.sendToPlayer(
                player, ShowOnboardingPopupPayload.open(config, errorMessage));
    }

    /** Closes the forced onboarding popup on a client. */
    public static void closeOnboardingPopup(ServerPlayer player) {
        NetworkManager.sendToPlayer(player, ShowOnboardingPopupPayload.close());
    }

    /** Opens the live server config editor on an OP admin's client. */
    public static void openServerConfigScreen(ServerPlayer player) {
        String json = ConfigManager.toJson(ConfigManager.get());
        NetworkManager.sendToPlayer(player, new OpenConfigScreenPayload(json));
    }

    /** Sends full snapshots of character names and anonymous/met-player state to a single player. */
    public static void syncAllToPlayer(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        CharacterProfileStore store = CharacterProfileStore.get(server);
        CharacterNameSyncPayload namePayload =
                new CharacterNameSyncPayload(
                        true, isOverheadNameplateEnabled(), store.getAllActiveNames());
        NetworkManager.sendToPlayer(player, namePayload);

        AnonymousStateSyncPayload anonPayload =
                AnonymousStateSyncPayload.fullSnapshot(
                        ConfigManager.get().anonymous, store.getKnownPlayers(player.getUUID()));
        NetworkManager.sendToPlayer(player, anonPayload);
    }

    /** Broadcasts full snapshots to every online player (e.g. after config save or reload). */
    public static void syncAllToEveryone(MinecraftServer server) {
        CharacterProfileStore store = CharacterProfileStore.get(server);
        CharacterNameSyncPayload namePayload =
                new CharacterNameSyncPayload(
                        true, isOverheadNameplateEnabled(), store.getAllActiveNames());
        NetworkManager.sendToPlayers(server.getPlayerList().getPlayers(), namePayload);

        RoleplayToolsConfig.AnonymousConfig anonCfg = ConfigManager.get().anonymous;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            NetworkManager.sendToPlayer(
                    player,
                    AnonymousStateSyncPayload.fullSnapshot(
                            anonCfg, store.getKnownPlayers(player.getUUID())));
        }
    }

    /** Notifies {@code viewer} that they can now see {@code newlyKnownPlayerId}'s character name. */
    public static void syncIntroductionToViewer(ServerPlayer viewer, UUID newlyKnownPlayerId) {
        NetworkManager.sendToPlayer(
                viewer,
                AnonymousStateSyncPayload.addKnown(
                        ConfigManager.get().anonymous, newlyKnownPlayerId));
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
