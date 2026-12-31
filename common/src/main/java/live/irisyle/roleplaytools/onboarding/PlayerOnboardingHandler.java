package live.irisyle.roleplaytools.onboarding;

import dev.architectury.event.events.common.PlayerEvent;
import java.util.Optional;
import live.irisyle.roleplaytools.RoleplayEnvironment;
import live.irisyle.roleplaytools.character.CharacterProfile;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.chat.ChatFormatter;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Handles multiplayer player join events: syncs character nameplates and opens the forced character
 * onboarding popup (alongside a chat summary) for unnamed players.
 *
 * <p>Does nothing in singleplayer worlds.
 */
public final class PlayerOnboardingHandler {

    private static final String DIVIDER = "----------------------------------------";

    private PlayerOnboardingHandler() {
        // Utility class
    }

    /** Registers the join listener on Architectury's cross-loader event bus. */
    public static void register() {
        PlayerEvent.PLAYER_JOIN.register(PlayerOnboardingHandler::onPlayerJoin);
    }

    private static void onPlayerJoin(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (!RoleplayEnvironment.isMultiplayerActive(server)) {
            return;
        }

        // 1. Always sync character names so overhead nameplates are immediately accurate.
        ModNetworking.syncAllToPlayer(player);

        CharacterProfileStore store = CharacterProfileStore.get(server);
        Optional<CharacterProfile> existingProfile = store.getProfile(player.getUUID());

        if (existingProfile.isPresent() && existingProfile.get().hasCharacterName()) {
            ModNetworking.broadcastNameUpdate(
                    server, player.getUUID(), existingProfile.get().characterName());
        }

        // 2. Show forced onboarding popup + chat lore/command guide when configured.
        RoleplayToolsConfig config = ConfigManager.get();
        RoleplayToolsConfig.OnboardingConfig onboarding = config.onboarding;
        if (!onboarding.enabled) {
            return;
        }

        boolean hasCharacterName =
                existingProfile.map(CharacterProfile::hasCharacterName).orElse(false);
        boolean alreadyOnboarded = existingProfile.map(CharacterProfile::onboarded).orElse(false);

        boolean shouldPrompt =
                !hasCharacterName && (!alreadyOnboarded || onboarding.promptUntilCharacterNamed);
        if (!shouldPrompt) {
            return;
        }

        sendOnboardingChatSummary(player, onboarding);
        if (config.character.enabled) {
            ModNetworking.openOnboardingPopup(player, config, "");
        }
        store.markOnboarded(player.getUUID());
    }

    /** Sends the formatted welcome lore, character name reminder, and default command guide. */
    public static void sendOnboardingChatSummary(
            ServerPlayer player, RoleplayToolsConfig.OnboardingConfig onboarding) {
        player.sendSystemMessage(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_GRAY));
        player.sendSystemMessage(
                Component.literal("Welcome to " + onboarding.serverName + "!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        if (!onboarding.serverLore.isEmpty()) {
            player.sendSystemMessage(Component.empty());
            for (String loreLine : onboarding.serverLore) {
                player.sendSystemMessage(ChatFormatter.parseStyledText(loreLine));
            }
        }

        RoleplayToolsConfig.CharacterConfig characterCfg = ConfigManager.get().character;
        if (characterCfg.enabled) {
            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(
                    Component.literal(
                                    "Please choose your character name. This is how you will show up in chat and above your head.")
                            .withStyle(ChatFormatting.GRAY));

            MutableComponent clickPrompt =
                    Component.literal("[Click here to set your Character Name]")
                            .withStyle(
                                    style ->
                                            style.withColor(ChatFormatting.GREEN)
                                                    .withBold(true)
                                                    .withClickEvent(
                                                            new ClickEvent(
                                                                    ClickEvent.Action
                                                                            .SUGGEST_COMMAND,
                                                                    "/character name "))
                                                    .withHoverEvent(
                                                            new HoverEvent(
                                                                    HoverEvent.Action.SHOW_TEXT,
                                                                    Component.literal(
                                                                            "Suggests: /character name <Your Name>"))));
            player.sendSystemMessage(clickPrompt);
        }

        if (onboarding.showCommandGuide && !onboarding.commandGuideLines.isEmpty()) {
            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(
                    Component.literal("Default Roleplay Commands")
                            .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            for (String line : onboarding.commandGuideLines) {
                player.sendSystemMessage(ChatFormatter.parseStyledText(line));
            }
        }

        player.sendSystemMessage(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_GRAY));
    }
}
