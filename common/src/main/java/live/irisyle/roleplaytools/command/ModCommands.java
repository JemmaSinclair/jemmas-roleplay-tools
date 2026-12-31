package live.irisyle.roleplaytools.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.platform.PlatformBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * Registers chat commands for Jemma's Roleplay Tools.
 *
 * <p>Provides {@code /roleplaytools} (and short alias {@code /jrt}) as the root command tree for
 * future roleplay tools and diagnostics.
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
                        Commands.literal("info")
                                .executes(context -> showInfo(context.getSource())));
    }

    private static int showInfo(CommandSourceStack source) {
        String platform = PlatformBridge.getPlatformName();
        String environment = PlatformBridge.isDevelopmentEnvironment() ? "development" : "release";

        source.sendSuccess(
                () ->
                        Component.translatable(
                                RoleplayToolsConstants.translationKey("command", "info"),
                                RoleplayToolsConstants.MOD_NAME,
                                platform,
                                environment),
                false);
        return Command.SINGLE_SUCCESS;
    }
}
