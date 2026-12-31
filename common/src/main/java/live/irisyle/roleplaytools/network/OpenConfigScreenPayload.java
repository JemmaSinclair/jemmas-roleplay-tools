package live.irisyle.roleplaytools.network;

import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client payload carrying the server's live configuration JSON so an OP admin can edit
 * it in-game via {@code /jrt config}.
 */
public record OpenConfigScreenPayload(String configJson) implements CustomPacketPayload {

    public static final Type<OpenConfigScreenPayload> TYPE =
            new Type<>(RoleplayToolsConstants.id("open_config_screen"));

    public static final StreamCodec<FriendlyByteBuf, OpenConfigScreenPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) ->
                            buf.writeUtf(payload.configJson == null ? "{}" : payload.configJson, 65536),
                    buf -> new OpenConfigScreenPayload(buf.readUtf(65536)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
