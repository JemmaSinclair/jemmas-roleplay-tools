package live.irisyle.roleplaytools.chat;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.ChatEvent;
import java.util.Map;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Intercepts player chat messages to apply configurable formatting, character names, and optional
 * server-enforced local proximity chat.
 */
public final class ChatRouter {

    private ChatRouter() {
        // Utility class
    }

    /** Registers the chat listener on Architectury's cross-loader event bus. */
    public static void register() {
        ChatEvent.RECEIVED.register(ChatRouter::onChatReceived);
    }

    private static EventResult onChatReceived(ServerPlayer sender, Component rawMessage) {
        if (sender == null) {
            return EventResult.pass();
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!config.chat.enabled) {
            return EventResult.pass();
        }

        MinecraftServer server = sender.getServer();
        if (!live.irisyle.roleplaytools.RoleplayEnvironment.isMultiplayerActive(server)) {
            return EventResult.pass();
        }

        String displayName = resolveSpeakerName(server, sender, config);
        String username = sender.getGameProfile().getName();
        String messageText = rawMessage.getString();

        boolean local = config.chat.enforceLocalChat;
        String template = local ? config.chat.localChatFormat : config.chat.globalChatFormat;

        Component formatted =
                ChatFormatter.formatTemplate(
                        template,
                        Map.of(
                                "name", displayName,
                                "username", username,
                                "message", messageText));

        deliverMessage(
                server,
                sender,
                formatted,
                local,
                config.chat.localChatRadius,
                config.chat.showNoOneHeardNotice);

        return EventResult.interruptFalse();
    }

    /** Resolves the speaker's effective chat name (character name when enabled, else username). */
    public static String resolveSpeakerName(
            MinecraftServer server, ServerPlayer sender, RoleplayToolsConfig config) {
        boolean useCharacterName = config.character.enabled && config.character.showInChat;
        return CharacterProfileStore.get(server).getEffectiveName(sender, useCharacterName);
    }

    /**
     * Delivers a formatted chat component either globally or to players within {@code radius}
     * blocks of {@code sender} in the same dimension, and logs it to the server console.
     */
    public static void deliverMessage(
            MinecraftServer server,
            ServerPlayer sender,
            Component formatted,
            boolean localOnly,
            double radius,
            boolean showNoOneHeardNotice) {
        RoleplayToolsConstants.LOGGER.info(
                "[{}] {}", localOnly ? "Local" : "Global", formatted.getString());

        if (!localOnly) {
            for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
                recipient.sendSystemMessage(formatted);
            }
            return;
        }

        double maxDistanceSquared = radius * radius;
        int listeners = 0;

        for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
            boolean isSender = recipient.getUUID().equals(sender.getUUID());
            boolean inRange =
                    !isSender
                            && recipient.level() == sender.level()
                            && recipient.distanceToSqr(sender) <= maxDistanceSquared;

            if (isSender || inRange) {
                recipient.sendSystemMessage(formatted);
                if (!isSender) {
                    listeners++;
                }
            }
        }

        if (listeners == 0 && showNoOneHeardNotice) {
            sender.sendSystemMessage(
                    Component.literal("No one nearby heard you.")
                            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }
}
