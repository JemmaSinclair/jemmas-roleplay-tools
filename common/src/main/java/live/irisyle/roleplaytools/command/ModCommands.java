package live.irisyle.roleplaytools.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import live.irisyle.roleplaytools.RoleplayEnvironment;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.network.ModNetworking;
import live.irisyle.roleplaytools.platform.PlatformBridge;
import live.irisyle.roleplaytools.version.ModUpdateChecker;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers root utility commands for Jemma's Roleplay Tools ({@code /roleplaytools} / {@code
 * /jrt}): {@code version}, {@code config}, and {@code reload}.
 */
public final class ModCommands {

    private ModCommands() {
        // Utility class
    }

    /** Hooks command registration into Architectury's cross-loader event bus. */
    public static void register() {
        CommandRegistrationEvent.EVENT.register(
                (dispatcher, registry, selection) -> registerCommands(dispatcher));
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(buildRootCommand("roleplaytools"));
        dispatcher.register(buildRootCommand("jrt"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRootCommand(String literal) {
        return Commands.literal(literal)
                .then(
                        Commands.literal("version")
                                .executes(context -> showVersionAndCheckUpdate(context.getSource())))
                .then(
                        Commands.literal("config")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> openConfig(context.getSource())))
                .then(
                        Commands.literal("reload")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> reloadConfig(context.getSource())));
    }

    private static int showVersionAndCheckUpdate(CommandSourceStack source) {
        String currentVersion = PlatformBridge.getModVersion();
        MinecraftServer server = source.getServer();

        source.sendSuccess(
                () ->
                        Component.literal(RoleplayToolsConstants.MOD_NAME + " ")
                                .withStyle(ChatFormatting.GOLD)
                                .append(
                                        Component.literal("v" + currentVersion)
                                                .withStyle(ChatFormatting.WHITE))
                                .append(
                                        Component.literal(" — Checking for updates...")
                                                .withStyle(ChatFormatting.GRAY)),
                false);

        ModUpdateChecker.checkAsync(currentVersion)
                .thenAccept(
                        result ->
                                server.execute(
                                        () -> sendUpdateResult(source, result)));
        return Command.SINGLE_SUCCESS;
    }

    private static void sendUpdateResult(
            CommandSourceStack source, ModUpdateChecker.UpdateResult result) {
        MutableComponent message =
                switch (result.status()) {
                    case UP_TO_DATE ->
                            Component.literal("You are up to date! (v" + result.currentVersion() + ")")
                                    .withStyle(ChatFormatting.GREEN);
                    case UPDATE_AVAILABLE ->
                            Component.literal(
                                            "Update available: v" + result.latestVersion() + " ")
                                    .withStyle(ChatFormatting.YELLOW)
                                    .append(
                                            Component.literal("[Download]")
                                                    .withStyle(
                                                            style ->
                                                                    style.withColor(
                                                                                    ChatFormatting
                                                                                            .AQUA)
                                                                            .withUnderlined(true)
                                                                            .withClickEvent(
                                                                                    new ClickEvent(
                                                                                            ClickEvent
                                                                                                    .Action
                                                                                                    .OPEN_URL,
                                                                                            result
                                                                                                    .releaseUrl()))
                                                                            .withHoverEvent(
                                                                                    new HoverEvent(
                                                                                            HoverEvent
                                                                                                    .Action
                                                                                                    .SHOW_TEXT,
                                                                                            Component
                                                                                                    .literal(
                                                                                                            result
                                                                                                                    .releaseUrl())))));
                    case NO_RELEASES_YET ->
                            Component.literal("No public releases published yet.")
                                    .withStyle(ChatFormatting.GRAY);
                    case ERROR ->
                            Component.literal("Could not check for updates right now.")
                                    .withStyle(ChatFormatting.GRAY);
                };

        source.sendSuccess(() -> message, false);
    }

    private static int openConfig(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(
                    Component.literal("Only in-game OP players can open the config screen."));
            return 0;
        }
        ModNetworking.openServerConfigScreen(player);
        return Command.SINGLE_SUCCESS;
    }

    private static int reloadConfig(CommandSourceStack source) {
        ConfigManager.reload();
        if (RoleplayEnvironment.isMultiplayerActive(source.getServer())) {
            ModNetworking.syncAllToEveryone(source.getServer());
        }
        source.sendSuccess(
                () ->
                        Component.translatable(
                                RoleplayToolsConstants.translationKey("command", "reload"),
                                RoleplayToolsConstants.MOD_NAME),
                true);
        return Command.SINGLE_SUCCESS;
    }
}
