package live.irisyle.roleplaytools.network;

import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server payload sending updated configuration JSON from an OP admin's in-game config
 * screen back to the server.
 */
public record SaveConfigPayload(String configJson) implements CustomPacketPayload {

    public static final Type<SaveConfigPayload> TYPE =
            new Type<>(RoleplayToolsConstants.id("save_config"));

    public static final StreamCodec<FriendlyByteBuf, SaveConfigPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) ->
                            buf.writeUtf(payload.configJson == null ? "{}" : payload.configJson, 65536),
                    buf -> new SaveConfigPayload(buf.readUtf(65536)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
