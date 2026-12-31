package live.irisyle.roleplaytools.network;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client payload syncing Anonymous Character settings, block-occlusion nametag setting,
 * and the receiving player's met-player list.
 */
public record AnonymousStateSyncPayload(
        boolean anonymousEnabled,
        boolean blockNametagsThroughBlocks,
        boolean hideNametagCompletely,
        String unknownDisplayName,
        boolean clearKnown,
        Set<UUID> knownPlayerIds)
        implements CustomPacketPayload {

    public static final Type<AnonymousStateSyncPayload> TYPE =
            new Type<>(RoleplayToolsConstants.id("anonymous_state_sync"));

    public static final StreamCodec<FriendlyByteBuf, AnonymousStateSyncPayload> STREAM_CODEC =
            StreamCodec.of(AnonymousStateSyncPayload::write, AnonymousStateSyncPayload::read);

    public static AnonymousStateSyncPayload fullSnapshot(
            RoleplayToolsConfig.AnonymousConfig cfg, Set<UUID> knownIds) {
        return new AnonymousStateSyncPayload(
                cfg.enabled,
                cfg.blockNametagsThroughBlocks,
                cfg.hideNametagCompletely,
                cfg.unknownDisplayName,
                true,
                knownIds == null ? Set.of() : Set.copyOf(knownIds));
    }

    public static AnonymousStateSyncPayload addKnown(
            RoleplayToolsConfig.AnonymousConfig cfg, UUID newlyKnownPlayerId) {
        return new AnonymousStateSyncPayload(
                cfg.enabled,
                cfg.blockNametagsThroughBlocks,
                cfg.hideNametagCompletely,
                cfg.unknownDisplayName,
                false,
                Set.of(newlyKnownPlayerId));
    }

    private static void write(FriendlyByteBuf buf, AnonymousStateSyncPayload payload) {
        buf.writeBoolean(payload.anonymousEnabled);
        buf.writeBoolean(payload.blockNametagsThroughBlocks);
        buf.writeBoolean(payload.hideNametagCompletely);
        buf.writeUtf(
                payload.unknownDisplayName == null ? "???" : payload.unknownDisplayName, 32);
        buf.writeBoolean(payload.clearKnown);
        Set<UUID> ids = payload.knownPlayerIds == null ? Set.of() : payload.knownPlayerIds;
        buf.writeVarInt(ids.size());
        for (UUID id : ids) {
            buf.writeUUID(id);
        }
    }

    private static AnonymousStateSyncPayload read(FriendlyByteBuf buf) {
        boolean anonymousEnabled = buf.readBoolean();
        boolean blockNametagsThroughBlocks = buf.readBoolean();
        boolean hideNametagCompletely = buf.readBoolean();
        String unknownDisplayName = buf.readUtf(32);
        boolean clearKnown = buf.readBoolean();
        int count = Math.min(buf.readVarInt(), 4096);
        Set<UUID> ids = new HashSet<>(count);
        for (int i = 0; i < count; i++) {
            ids.add(buf.readUUID());
        }
        return new AnonymousStateSyncPayload(
                anonymousEnabled,
                blockNametagsThroughBlocks,
                hideNametagCompletely,
                unknownDisplayName,
                clearKnown,
                ids);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
