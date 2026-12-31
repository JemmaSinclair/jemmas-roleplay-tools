package live.irisyle.roleplaytools.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import java.time.Instant;
import java.util.Optional;
import live.irisyle.roleplaytools.character.CharacterNameValidator;
import live.irisyle.roleplaytools.character.CharacterProfile;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers character identity commands ({@code /character}, {@code /char}, and {@code /setname}).
 */
public final class CharacterCommands {

    private CharacterCommands() {
        // Utility class
    }

    public static void register() {
        CommandRegistrationEvent.EVENT.register(
                (dispatcher, registry, selection) -> registerCommands(dispatcher));
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(buildCharacterTree("character"));
        dispatcher.register(buildCharacterTree("char"));

        // Convenient top-level alias: /setname <name>
        dispatcher.register(
                Commands.literal("setname")
                        .then(
                                Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(
                                                ctx ->
                                                        setOwnCharacterName(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(
                                                                        ctx, "name")))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildCharacterTree(String literal) {
        return Commands.literal(literal)
                .then(
                        Commands.literal("name")
                                .then(
                                        Commands.argument("name", StringArgumentType.greedyString())
                                                .executes(
                                                        ctx ->
                                                                setOwnCharacterName(
                                                                        ctx.getSource(),
                                                                        StringArgumentType.getString(
                                                                                ctx, "name")))))
                .then(
                        Commands.literal("clear")
                                .executes(ctx -> clearOwnCharacterName(ctx.getSource())))
                .then(
                        Commands.literal("info")
                                .executes(ctx -> showOwnCharacterInfo(ctx.getSource())))
                .then(
                        Commands.literal("set")
                                .requires(source -> source.hasPermission(2))
                                .then(
                                        Commands.argument("target", EntityArgument.player())
                                                .then(
                                                        Commands.argument(
                                                                        "name",
                                                                        StringArgumentType
                                                                                .greedyString())
                                                                .executes(
                                                                        ctx ->
                                                                                setOtherCharacterName(
                                                                                        ctx.getSource(),
                                                                                        EntityArgument
                                                                                                .getPlayer(
                                                                                                        ctx,
                                                                                                        "target"),
                                                                                        StringArgumentType
                                                                                                .getString(
                                                                                                        ctx,
                                                                                                        "name"))))));
    }

    private static int setOwnCharacterName(CommandSourceStack source, String rawName) {
        MinecraftServer server = source.getServer();
        if (!live.irisyle.roleplaytools.RoleplayEnvironment.isMultiplayerActive(server)) {
            source.sendFailure(
                    Component.literal(
                            "Jemma's Roleplay Tools is only active on multiplayer servers."));
            return 0;
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!config.character.enabled || !config.commands.characterCommandEnabled) {
            source.sendFailure(
                    Component.literal("Character names are currently disabled on this server."));
            return 0;
        }

        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only players can set their own character name."));
            return 0;
        }

        CharacterProfileStore store = CharacterProfileStore.get(server);
        Optional<CharacterProfile> existing = store.getProfile(player.getUUID());
        boolean isAdmin = source.hasPermission(2);

        if (!isAdmin
                && !config.character.allowPlayerNameChange
                && existing.isPresent()
                && existing.get().hasCharacterName()) {
            source.sendFailure(
                    Component.literal(
                            "You have already set your character name. Ask a server admin if you need it changed."));
            return 0;
        }

        long now = Instant.now().getEpochSecond();
        if (!isAdmin && existing.isPresent() && existing.get().hasCharacterName()) {
            long remaining =
                    CharacterNameValidator.remainingCooldownSeconds(
                            existing.get().lastNameChangeEpochSeconds(),
                            now,
                            config.character.nameChangeCooldownSeconds);
            if (remaining > 0) {
                source.sendFailure(
                        Component.literal(
                                "You must wait "
                                        + remaining
                                        + " more seconds before changing your character name."));
                return 0;
            }
        }

        CharacterNameValidator.ValidationResult result =
                CharacterNameValidator.validate(rawName, config.character);
        if (!result.valid()) {
            source.sendFailure(Component.literal(result.errorMessage()));
            return 0;
        }

        applyCharacterName(server, store, player, result.normalizedName(), now);
        source.sendSuccess(
                () ->
                        Component.literal("Your character name is now ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(
                                        Component.literal(result.normalizedName())
                                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                                .append(
                                        Component.literal(
                                                        ". This is how you will appear in chat and above your head.")
                                                .withStyle(ChatFormatting.GRAY)),
                false);
        return Command.SINGLE_SUCCESS;
    }

    private static int setOtherCharacterName(
            CommandSourceStack source, ServerPlayer target, String rawName) {
        MinecraftServer server = source.getServer();
        if (!live.irisyle.roleplaytools.RoleplayEnvironment.isMultiplayerActive(server)) {
            source.sendFailure(
                    Component.literal(
                            "Jemma's Roleplay Tools is only active on multiplayer servers."));
            return 0;
        }
        RoleplayToolsConfig config = ConfigManager.get();
        CharacterNameValidator.ValidationResult result =
                CharacterNameValidator.validate(rawName, config.character);
        if (!result.valid()) {
            source.sendFailure(Component.literal(result.errorMessage()));
            return 0;
        }

        CharacterProfileStore store = CharacterProfileStore.get(server);
        applyCharacterName(
                server, store, target, result.normalizedName(), Instant.now().getEpochSecond());

        source.sendSuccess(
                () ->
                        Component.literal(
                                "Set character name for "
                                        + target.getGameProfile().getName()
                                        + " to "
                                        + result.normalizedName()
                                        + "."),
                true);
        target.sendSystemMessage(
                Component.literal(
                                "Your character name has been updated to "
                                        + result.normalizedName()
                                        + ".")
                        .withStyle(ChatFormatting.GOLD));
        return Command.SINGLE_SUCCESS;
    }

    private static int clearOwnCharacterName(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        if (!live.irisyle.roleplaytools.RoleplayEnvironment.isMultiplayerActive(server)) {
            source.sendFailure(
                    Component.literal(
                            "Jemma's Roleplay Tools is only active on multiplayer servers."));
            return 0;
        }
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(
                    Component.literal("Only players can clear their own character name."));
            return 0;
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!source.hasPermission(2) && !config.character.allowPlayerNameChange) {
            source.sendFailure(
                    Component.literal("Changing your character name is disabled on this server."));
            return 0;
        }

        CharacterProfileStore store = CharacterProfileStore.get(server);
        store.clearCharacterName(player.getUUID());
        ModNetworking.broadcastNameUpdate(server, player.getUUID(), "");

        source.sendSuccess(
                () ->
                        Component.literal(
                                        "Cleared your character name. You will now appear as "
                                                + player.getGameProfile().getName()
                                                + ".")
                                .withStyle(ChatFormatting.GRAY),
                false);
        return Command.SINGLE_SUCCESS;
    }

    private static int showOwnCharacterInfo(CommandSourceStack source) {
        if (!live.irisyle.roleplaytools.RoleplayEnvironment.isMultiplayerActive(
                source.getServer())) {
            source.sendFailure(
                    Component.literal(
                            "Jemma's Roleplay Tools is only active on multiplayer servers."));
            return 0;
        }
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only players can view their character info."));
            return 0;
        }

        CharacterProfileStore store = CharacterProfileStore.get(source.getServer());
        Optional<String> name = store.getCharacterName(player.getUUID());

        if (name.isPresent()) {
            source.sendSuccess(
                    () ->
                            Component.literal("Character Name: ")
                                    .withStyle(ChatFormatting.GRAY)
                                    .append(
                                            Component.literal(name.get())
                                                    .withStyle(ChatFormatting.GOLD))
                                    .append(
                                            Component.literal(
                                                            " (Minecraft Username: "
                                                                    + player.getGameProfile()
                                                                            .getName()
                                                                    + ")")
                                                    .withStyle(ChatFormatting.DARK_GRAY)),
                    false);
        } else {
            source.sendSuccess(
                    () ->
                            Component.literal(
                                            "You have not set a character name yet. Use /character name <name> to choose one.")
                                    .withStyle(ChatFormatting.YELLOW),
                    false);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static void applyCharacterName(
            MinecraftServer server,
            CharacterProfileStore store,
            ServerPlayer player,
            String normalizedName,
            long nowEpochSeconds) {
        store.setCharacterName(player.getUUID(), normalizedName, nowEpochSeconds);
        ModNetworking.broadcastNameUpdate(server, player.getUUID(), normalizedName);
    }
}
