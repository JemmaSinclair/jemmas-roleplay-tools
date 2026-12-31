package live.irisyle.roleplaytools.chat;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.ChatEvent;
import java.util.Map;
import java.util.function.Function;
import live.irisyle.roleplaytools.RoleplayEnvironment;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Intercepts player chat messages to apply configurable formatting, character names (including
 * per-recipient Anonymous Character masking), and optional server-enforced local proximity chat.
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
        if (!RoleplayEnvironment.isMultiplayerActive(server)) {
            return EventResult.pass();
        }

        String username = sender.getGameProfile().getName();
        String messageText = rawMessage.getString();
        boolean local = config.chat.enforceLocalChat;
        String template = local ? config.chat.localChatFormat : config.chat.globalChatFormat;

        String speakerTrueName = resolveSpeakerName(server, sender, config);
        String logSummary = speakerTrueName + ": " + messageText;

        deliverPersonalizedMessage(
                server,
                sender,
                local,
                config.chat.localChatRadius,
                logSummary,
                recipient -> {
                    String visibleName =
                            resolveVisibleSpeakerName(server, sender, recipient, config);
                    return ChatFormatter.formatTemplate(
                            template,
                            Map.of(
                                    "name", visibleName,
                                    "username", username,
                                    "message", messageText));
                });

        return EventResult.interruptFalse();
    }

    /** Resolves the speaker's true effective chat name (character name when enabled, else username). */
    public static String resolveSpeakerName(
            MinecraftServer server, ServerPlayer sender, RoleplayToolsConfig config) {
        boolean useCharacterName = config.character.enabled && config.character.showInChat;
        return CharacterProfileStore.get(server).getEffectiveName(sender, useCharacterName);
    }

    /**
     * Resolves the speaker's name as seen by {@code recipient}. Returns the configured anonymous
     * placeholder (e.g. {@code ???}) when Anonymous Characters are enabled and {@code recipient}
     * has not yet met {@code sender}.
     */
    public static String resolveVisibleSpeakerName(
            MinecraftServer server,
            ServerPlayer sender,
            ServerPlayer recipient,
            RoleplayToolsConfig config) {
        if (config.anonymous.enabled && recipient != null) {
            CharacterProfileStore store = CharacterProfileStore.get(server);
            if (!store.knowsPlayer(recipient.getUUID(), sender.getUUID())) {
                return config.anonymous.unknownDisplayName;
            }
        }
        return resolveSpeakerName(server, sender, config);
    }

    /**
     * Delivers a recipient-personalized chat component either globally or to players within {@code
     * radius} blocks of {@code sender} in the same dimension, and logs a summary to the console.
     */
    public static void deliverPersonalizedMessage(
            MinecraftServer server,
            ServerPlayer sender,
            boolean localOnly,
            double radius,
            String logSummary,
            Function<ServerPlayer, Component> messageForRecipient) {
        RoleplayToolsConstants.LOGGER.info(
                "[{}] {}", localOnly ? "Local" : "Global", logSummary);

        if (!localOnly) {
            for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
                recipient.sendSystemMessage(messageForRecipient.apply(recipient));
            }
            return;
        }

        double maxDistanceSquared = radius * radius;
        for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
            boolean isSender = recipient.getUUID().equals(sender.getUUID());
            boolean inRange =
                    !isSender
                            && recipient.level() == sender.level()
                            && recipient.distanceToSqr(sender) <= maxDistanceSquared;

            if (isSender || inRange) {
                recipient.sendSystemMessage(messageForRecipient.apply(recipient));
            }
        }
    }
}
