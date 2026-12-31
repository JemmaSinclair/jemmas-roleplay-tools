package live.irisyle.roleplaytools.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client payload syncing character names and overhead-nameplate visibility.
 *
 * @param clearExisting if {@code true}, replaces the client's cached map (used on initial join or
 *     config reload)
 * @param showAboveHead whether the server has overhead character nameplates enabled
 * @param names map of player UUIDs to character names (empty string clears a player's name)
 */
public record CharacterNameSyncPayload(
        boolean clearExisting, boolean showAboveHead, Map<UUID, String> names)
        implements CustomPacketPayload {

    public static final Type<CharacterNameSyncPayload> TYPE =
            new Type<>(RoleplayToolsConstants.id("character_name_sync"));

    public static final StreamCodec<FriendlyByteBuf, CharacterNameSyncPayload> STREAM_CODEC =
            StreamCodec.of(CharacterNameSyncPayload::write, CharacterNameSyncPayload::read);

    private static void write(FriendlyByteBuf buf, CharacterNameSyncPayload payload) {
        buf.writeBoolean(payload.clearExisting);
        buf.writeBoolean(payload.showAboveHead);
        buf.writeVarInt(payload.names.size());
        for (Map.Entry<UUID, String> entry : payload.names.entrySet()) {
            buf.writeUUID(entry.getKey());
            buf.writeUtf(entry.getValue() == null ? "" : entry.getValue(), 64);
        }
    }

    private static CharacterNameSyncPayload read(FriendlyByteBuf buf) {
        boolean clearExisting = buf.readBoolean();
        boolean showAboveHead = buf.readBoolean();
        int count = buf.readVarInt();
        Map<UUID, String> names = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            UUID uuid = buf.readUUID();
            String name = buf.readUtf(64);
            names.put(uuid, name);
        }
        return new CharacterNameSyncPayload(clearExisting, showAboveHead, names);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
