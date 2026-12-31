package live.irisyle.roleplaytools.network;

import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server payload submitting the player's chosen character name from the forced onboarding
 * popup.
 */
public record SubmitCharacterNamePayload(String characterName) implements CustomPacketPayload {

    public static final Type<SubmitCharacterNamePayload> TYPE =
            new Type<>(RoleplayToolsConstants.id("submit_character_name"));

    public static final StreamCodec<FriendlyByteBuf, SubmitCharacterNamePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) ->
                            buf.writeUtf(
                                    payload.characterName == null ? "" : payload.characterName, 64),
                    buf -> new SubmitCharacterNamePayload(buf.readUtf(64)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
