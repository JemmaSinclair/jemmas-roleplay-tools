package live.irisyle.roleplaytools.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import live.irisyle.roleplaytools.RoleplayEnvironment;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers {@code /meet <player>} so Anonymous Characters can introduce themselves to nearby
 * players and reveal their character name.
 *
 * <p>Tab-completion populates nearby players within {@code anonymous.meetRadius}, sorted strictly
 * by distance ascending with a distance readout tooltip (e.g. {@code 3.4m away}).
 */
public final class MeetCommands {

    private MeetCommands() {
        // Utility class
    }

    public record NearbyCandidate(
            ServerPlayer player, String suggestionKey, String visibleLabel, double distance) {}

    public static void register() {
        CommandRegistrationEvent.EVENT.register(
                (dispatcher, registry, selection) -> registerCommands(dispatcher));
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("meet")
                        .executes(ctx -> listNearbyPlayers(ctx.getSource()))
                        .then(
                                Commands.argument("player", StringArgumentType.greedyString())
                                        .suggests(MeetCommands::suggestNearbyPlayers)
                                        .executes(
                                                ctx ->
                                                        executeMeet(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(
                                                                        ctx, "player")))));
    }

    private static CompletableFuture<Suggestions> suggestNearbyPlayers(
            com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx,
            SuggestionsBuilder builder) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sender = source.getPlayer();
        MinecraftServer server = source.getServer();
        if (sender == null || !RoleplayEnvironment.isMultiplayerActive(server)) {
            return Suggestions.empty();
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!config.anonymous.enabled) {
            return Suggestions.empty();
        }

        List<NearbyCandidate> nearby = findNearbySorted(server, sender, config);
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        StringRange range = StringRange.between(builder.getStart(), builder.getInput().length());

        // Construct Suggestions directly so Brigadier preserves our distance-sorted order.
        List<Suggestion> ordered = new ArrayList<>();
        for (NearbyCandidate candidate : nearby) {
            if (remaining.isEmpty()
                    || candidate.suggestionKey().toLowerCase(Locale.ROOT).startsWith(remaining)) {
                String readout = formatDistanceReadout(candidate.distance());
                ordered.add(
                        new Suggestion(
                                range, candidate.suggestionKey(), Component.literal(readout)));
            }
        }
        return CompletableFuture.completedFuture(new Suggestions(range, ordered));
    }

    private static int listNearbyPlayers(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        if (!RoleplayEnvironment.isMultiplayerActive(server)) {
            source.sendFailure(
                    Component.literal(
                            "Jemma's Roleplay Tools is only active on multiplayer servers."));
            return 0;
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!config.anonymous.enabled) {
            source.sendFailure(
                    Component.literal(
                            "Anonymous Characters are currently disabled on this server."));
            return 0;
        }

        ServerPlayer sender = source.getPlayer();
        if (sender == null) {
            source.sendFailure(Component.literal("Only players can use /meet."));
            return 0;
        }

        List<NearbyCandidate> nearby = findNearbySorted(server, sender, config);
        if (nearby.isEmpty()) {
            source.sendSuccess(
                    () ->
                            Component.literal(
                                            "No other characters are within "
                                                    + (int) config.anonymous.meetRadius
                                                    + " blocks.")
                                    .withStyle(ChatFormatting.GRAY),
                    false);
            return Command.SINGLE_SUCCESS;
        }

        source.sendSuccess(
                () ->
                        Component.literal("Nearby Characters (closest first):")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                false);

        for (int i = 0; i < nearby.size(); i++) {
            NearbyCandidate candidate = nearby.get(i);
            String command = "/meet " + candidate.suggestionKey();
            String readout = formatDistanceReadout(candidate.distance());

            Component row =
                    Component.literal((i + 1) + ". ")
                            .withStyle(ChatFormatting.DARK_GRAY)
                            .append(
                                    Component.literal(candidate.visibleLabel())
                                            .withStyle(ChatFormatting.WHITE))
                            .append(
                                    Component.literal(" (" + readout + ") ")
                                            .withStyle(ChatFormatting.GRAY))
                            .append(
                                    Component.literal("[Meet]")
                                            .withStyle(
                                                    style ->
                                                            style.withColor(ChatFormatting.GREEN)
                                                                    .withClickEvent(
                                                                            new ClickEvent(
                                                                                    ClickEvent
                                                                                            .Action
                                                                                            .RUN_COMMAND,
                                                                                    command))
                                                                    .withHoverEvent(
                                                                            new HoverEvent(
                                                                                    HoverEvent
                                                                                            .Action
                                                                                            .SHOW_TEXT,
                                                                                    Component
                                                                                            .literal(
                                                                                                    "Click to introduce yourself ("
                                                                                                            + command
                                                                                                            + ")")))));
            source.sendSuccess(() -> row, false);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int executeMeet(CommandSourceStack source, String targetInput) {
        MinecraftServer server = source.getServer();
        if (!RoleplayEnvironment.isMultiplayerActive(server)) {
            source.sendFailure(
                    Component.literal(
                            "Jemma's Roleplay Tools is only active on multiplayer servers."));
            return 0;
        }

        RoleplayToolsConfig config = ConfigManager.get();
        if (!config.anonymous.enabled) {
            source.sendFailure(
                    Component.literal(
                            "Anonymous Characters are currently disabled on this server."));
            return 0;
        }

        ServerPlayer sender = source.getPlayer();
        if (sender == null) {
            source.sendFailure(Component.literal("Only players can use /meet."));
            return 0;
        }

        List<NearbyCandidate> nearby = findNearbySorted(server, sender, config);
        String query = targetInput.trim();
        NearbyCandidate matched = null;

        for (NearbyCandidate candidate : nearby) {
            if (candidate.suggestionKey().equalsIgnoreCase(query)
                    || candidate.player().getGameProfile().getName().equalsIgnoreCase(query)) {
                matched = candidate;
                break;
            }
        }

        if (matched == null) {
            source.sendFailure(
                    Component.literal(
                            "Could not find '"
                                    + query
                                    + "' within "
                                    + (int) config.anonymous.meetRadius
                                    + " blocks."));
            return 0;
        }

        ServerPlayer target = matched.player();
        CharacterProfileStore store = CharacterProfileStore.get(server);
        String senderName =
                store.getEffectiveName(sender, config.character.enabled && config.character.showInChat);

        boolean newlyMet = store.recordIntroduction(target.getUUID(), sender.getUUID());
        ModNetworking.syncIntroductionToViewer(target, sender.getUUID());

        if (config.anonymous.mutualMeet) {
            store.recordIntroduction(sender.getUUID(), target.getUUID());
            ModNetworking.syncIntroductionToViewer(sender, target.getUUID());
        }

        String targetLabel =
                store.knowsPlayer(sender.getUUID(), target.getUUID())
                        ? store.getEffectiveName(
                                target, config.character.enabled && config.character.showInChat)
                        : config.anonymous.unknownDisplayName;

        if (newlyMet) {
            source.sendSuccess(
                    () ->
                            Component.literal("You introduced yourself to ")
                                    .withStyle(ChatFormatting.GRAY)
                                    .append(
                                            Component.literal(targetLabel)
                                                    .withStyle(ChatFormatting.GOLD))
                                    .append(
                                            Component.literal(
                                                            ". They can now see your name ("
                                                                    + senderName
                                                                    + ").")
                                                    .withStyle(ChatFormatting.GRAY)),
                    false);

            target.sendSystemMessage(
                    Component.literal(senderName)
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            .append(
                                    Component.literal(
                                                    " introduced themselves to you! You can now see their name.")
                                            .withStyle(ChatFormatting.GRAY)));
        } else {
            source.sendSuccess(
                    () ->
                            Component.literal(targetLabel + " already knows your name.")
                                    .withStyle(ChatFormatting.GRAY),
                    false);
        }

        return Command.SINGLE_SUCCESS;
    }

    /** Finds all other players in the same dimension within {@code meetRadius}, sorted closest-first. */
    public static List<NearbyCandidate> findNearbySorted(
            MinecraftServer server, ServerPlayer sender, RoleplayToolsConfig config) {
        double maxDist = config.anonymous.meetRadius;
        double maxDistSqr = maxDist * maxDist;
        CharacterProfileStore store = CharacterProfileStore.get(server);
        boolean useCharNames = config.character.enabled;

        List<NearbyCandidate> candidates = new ArrayList<>();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other.getUUID().equals(sender.getUUID())) {
                continue;
            }
            if (other.level() != sender.level()) {
                continue;
            }
            double distSqr = other.distanceToSqr(sender);
            if (distSqr > maxDistSqr) {
                continue;
            }

            double distance = Math.sqrt(distSqr);
            boolean senderKnowsOther = store.knowsPlayer(sender.getUUID(), other.getUUID());
            String suggestionKey =
                    senderKnowsOther
                            ? store.getEffectiveName(other, useCharNames)
                            : other.getGameProfile().getName();
            String visibleLabel =
                    senderKnowsOther
                            ? store.getEffectiveName(other, useCharNames)
                            : config.anonymous.unknownDisplayName
                                    + " ["
                                    + other.getGameProfile().getName()
                                    + "]";
            candidates.add(new NearbyCandidate(other, suggestionKey, visibleLabel, distance));
        }

        candidates.sort(Comparator.comparingDouble(NearbyCandidate::distance));
        return candidates;
    }

    /** Formats a human-readable distance readout for Brigadier tooltips and lists. */
    public static String formatDistanceReadout(double blocks) {
        return String.format(Locale.ROOT, "%.1fm away", Math.max(0.0, blocks));
    }
}
