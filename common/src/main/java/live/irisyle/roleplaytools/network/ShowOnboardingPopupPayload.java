package live.irisyle.roleplaytools.network;

import java.util.ArrayList;
import java.util.List;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client payload that opens, updates (with a validation error), or closes the forced
 * character-name onboarding popup on the client.
 */
public record ShowOnboardingPopupPayload(
        boolean closePopup,
        String serverName,
        List<String> serverLore,
        boolean showCommandGuide,
        List<String> commandGuideLines,
        int minNameLength,
        int maxNameLength,
        boolean allowSpacesInName,
        String errorMessage)
        implements CustomPacketPayload {

    public static final Type<ShowOnboardingPopupPayload> TYPE =
            new Type<>(RoleplayToolsConstants.id("show_onboarding_popup"));

    public static final StreamCodec<FriendlyByteBuf, ShowOnboardingPopupPayload> STREAM_CODEC =
            StreamCodec.of(ShowOnboardingPopupPayload::write, ShowOnboardingPopupPayload::read);

    public static ShowOnboardingPopupPayload open(
            RoleplayToolsConfig config, String errorMessage) {
        return new ShowOnboardingPopupPayload(
                false,
                config.onboarding.serverName,
                List.copyOf(config.onboarding.serverLore),
                config.onboarding.showCommandGuide,
                List.copyOf(config.onboarding.commandGuideLines),
                config.character.minNameLength,
                config.character.maxNameLength,
                config.character.allowSpacesInName,
                errorMessage == null ? "" : errorMessage);
    }

    public static ShowOnboardingPopupPayload close() {
        return new ShowOnboardingPopupPayload(
                true, "", List.of(), false, List.of(), 2, 32, true, "");
    }

    private static void write(FriendlyByteBuf buf, ShowOnboardingPopupPayload payload) {
        buf.writeBoolean(payload.closePopup);
        buf.writeUtf(payload.serverName == null ? "" : payload.serverName, 128);
        writeStringList(buf, payload.serverLore);
        buf.writeBoolean(payload.showCommandGuide);
        writeStringList(buf, payload.commandGuideLines);
        buf.writeVarInt(payload.minNameLength);
        buf.writeVarInt(payload.maxNameLength);
        buf.writeBoolean(payload.allowSpacesInName);
        buf.writeUtf(payload.errorMessage == null ? "" : payload.errorMessage, 256);
    }

    private static ShowOnboardingPopupPayload read(FriendlyByteBuf buf) {
        boolean closePopup = buf.readBoolean();
        String serverName = buf.readUtf(128);
        List<String> serverLore = readStringList(buf);
        boolean showCommandGuide = buf.readBoolean();
        List<String> commandGuideLines = readStringList(buf);
        int minNameLength = buf.readVarInt();
        int maxNameLength = buf.readVarInt();
        boolean allowSpacesInName = buf.readBoolean();
        String errorMessage = buf.readUtf(256);
        return new ShowOnboardingPopupPayload(
                closePopup,
                serverName,
                serverLore,
                showCommandGuide,
                commandGuideLines,
                minNameLength,
                maxNameLength,
                allowSpacesInName,
                errorMessage);
    }

    private static void writeStringList(FriendlyByteBuf buf, List<String> lines) {
        List<String> safe = lines == null ? List.of() : lines;
        buf.writeVarInt(safe.size());
        for (String line : safe) {
            buf.writeUtf(line == null ? "" : line, 512);
        }
    }

    private static List<String> readStringList(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), 64);
        List<String> lines = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            lines.add(buf.readUtf(512));
        }
        return lines;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
