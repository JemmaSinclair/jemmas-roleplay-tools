package live.irisyle.roleplaytools.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import java.util.Map;
import live.irisyle.roleplaytools.RoleplayEnvironment;
import live.irisyle.roleplaytools.chat.ChatFormatter;
import live.irisyle.roleplaytools.chat.ChatRouter;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers the default roleplay chat commands: {@code /me <action>} and {@code /ooc <message>}.
 *
 * <p>Uses {@link MessageArgument} for {@code /me} to stay compatible with vanilla Minecraft's
 * {@code /me} command node, and stays dormant in singleplayer.
 */
public final class RoleplayChatCommands {

    private RoleplayChatCommands() {
        // Utility class
    }

    public static void register() {
        CommandRegistrationEvent.EVENT.register(
                (dispatcher, registry, selection) -> registerCommands(dispatcher));
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("me")
                        .then(
                                Commands.argument("action", MessageArgument.message())
                                        .executes(
                                                ctx ->
                                                        executeMe(
                                                                ctx.getSource(),
                                                                MessageArgument.getMessage(
                                                                        ctx, "action")))));

        dispatcher.register(
                Commands.literal("ooc")
                        .then(
                                Commands.argument("message", StringArgumentType.greedyString())
                                        .executes(
                                                ctx ->
                                                        executeOoc(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(
                                                                        ctx, "message")))));
    }

    private static int executeMe(CommandSourceStack source, Component actionComponent)
            throws CommandSyntaxException {
        MinecraftServer server = source.getServer();
        String action = actionComponent.getString();

        // In singleplayer, preserve vanilla /me behavior without applying roleplay formatting.
        if (!RoleplayEnvironment.isMultiplayerActive(server)) {
            server.getPlayerList()
                    .broadcastSystemMessage(
                            Component.translatable(
                                    "chat.type.emote", source.getDisplayName(), actionComponent),
                            false);
            return Command.SINGLE_SUCCESS;
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!config.commands.meEnabled) {
            source.sendFailure(Component.literal("/me is currently disabled on this server."));
            return 0;
        }

        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only players can use /me."));
            return 0;
        }

        String trueName = ChatRouter.resolveSpeakerName(server, player, config);
        String username = player.getGameProfile().getName();

        ChatRouter.deliverPersonalizedMessage(
                server,
                player,
                config.commands.meUseLocalRadius,
                config.commands.meRadius,
                "* " + trueName + " " + action,
                recipient -> {
                    String visibleName =
                            ChatRouter.resolveVisibleSpeakerName(server, player, recipient, config);
                    return ChatFormatter.formatTemplate(
                            config.commands.meFormat,
                            Map.of(
                                    "name", visibleName,
                                    "username", username,
                                    "action", action,
                                    "message", action));
                });
        return Command.SINGLE_SUCCESS;
    }

    private static int executeOoc(CommandSourceStack source, String message) {
        MinecraftServer server = source.getServer();
        if (!RoleplayEnvironment.isMultiplayerActive(server)) {
            source.sendFailure(
                    Component.literal(
                            "Jemma's Roleplay Tools is only active on multiplayer servers."));
            return 0;
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!config.commands.oocEnabled) {
            source.sendFailure(Component.literal("/ooc is currently disabled on this server."));
            return 0;
        }

        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only players can use /ooc."));
            return 0;
        }

        String trueName = ChatRouter.resolveSpeakerName(server, player, config);
        String username = player.getGameProfile().getName();
        boolean localOnly = !config.commands.oocGlobal;

        ChatRouter.deliverPersonalizedMessage(
                server,
                player,
                localOnly,
                config.commands.oocLocalRadius,
                "[OOC] " + trueName + " (" + username + "): " + message,
                recipient -> {
                    String visibleName =
                            ChatRouter.resolveVisibleSpeakerName(server, player, recipient, config);
                    return ChatFormatter.formatTemplate(
                            config.commands.oocFormat,
                            Map.of(
                                    "name", visibleName,
                                    "username", username,
                                    "message", message));
                });
        return Command.SINGLE_SUCCESS;
    }
}
