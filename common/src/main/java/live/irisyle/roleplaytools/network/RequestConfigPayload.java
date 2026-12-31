package live.irisyle.roleplaytools.network;

import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server payload sent when an OP player clicks the mod's Config button in-game (via Mod
 * Menu, NeoForge Mods, Configured, or Catalogue) while connected to a multiplayer server.
 */
public record RequestConfigPayload() implements CustomPacketPayload {

    public static final Type<RequestConfigPayload> TYPE =
            new Type<>(RoleplayToolsConstants.id("request_config"));

    public static final StreamCodec<FriendlyByteBuf, RequestConfigPayload> STREAM_CODEC =
            StreamCodec.unit(new RequestConfigPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
