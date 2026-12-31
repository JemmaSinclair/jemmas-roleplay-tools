package live.irisyle.roleplaytools.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class NetworkingPayloadTest {

    @Test
    void characterNameSyncPayloadRoundTrips() {
        UUID id = UUID.randomUUID();
        CharacterNameSyncPayload original =
                new CharacterNameSyncPayload(true, true, Map.of(id, "Aria Vance"));

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        CharacterNameSyncPayload.STREAM_CODEC.encode(buf, original);
        CharacterNameSyncPayload decoded = CharacterNameSyncPayload.STREAM_CODEC.decode(buf);

        assertTrue(decoded.clearExisting());
        assertTrue(decoded.showAboveHead());
        assertEquals("Aria Vance", decoded.names().get(id));
    }

    @Test
    void showOnboardingPopupPayloadRoundTrips() {
        RoleplayToolsConfig config = new RoleplayToolsConfig();
        config.onboarding.serverName = "Ironhold RP";
        config.onboarding.serverLore = List.of("Line 1", "Line 2");

        ShowOnboardingPopupPayload original =
                ShowOnboardingPopupPayload.open(config, "Name too short");

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ShowOnboardingPopupPayload.STREAM_CODEC.encode(buf, original);
        ShowOnboardingPopupPayload decoded = ShowOnboardingPopupPayload.STREAM_CODEC.decode(buf);

        assertFalse(decoded.closePopup());
        assertEquals("Ironhold RP", decoded.serverName());
        assertEquals(List.of("Line 1", "Line 2"), decoded.serverLore());
        assertEquals("Name too short", decoded.errorMessage());
        assertEquals(config.character.minNameLength, decoded.minNameLength());
        assertEquals(config.character.maxNameLength, decoded.maxNameLength());
    }

    @Test
    void submitCharacterNamePayloadRoundTrips() {
        SubmitCharacterNamePayload original = new SubmitCharacterNamePayload("Sir Rowan");

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SubmitCharacterNamePayload.STREAM_CODEC.encode(buf, original);
        SubmitCharacterNamePayload decoded = SubmitCharacterNamePayload.STREAM_CODEC.decode(buf);

        assertEquals("Sir Rowan", decoded.characterName());
    }

    @Test
    void configSyncPayloadsRoundTrip() {
        RoleplayToolsConfig config = new RoleplayToolsConfig();
        config.chat.localChatRadius = 42.5;
        String json = ConfigManager.toJson(config);

        FriendlyByteBuf openBuf = new FriendlyByteBuf(Unpooled.buffer());
        OpenConfigScreenPayload.STREAM_CODEC.encode(openBuf, new OpenConfigScreenPayload(json));
        OpenConfigScreenPayload decodedOpen = OpenConfigScreenPayload.STREAM_CODEC.decode(openBuf);
        assertEquals(42.5, ConfigManager.fromJson(decodedOpen.configJson()).chat.localChatRadius);

        FriendlyByteBuf saveBuf = new FriendlyByteBuf(Unpooled.buffer());
        SaveConfigPayload.STREAM_CODEC.encode(saveBuf, new SaveConfigPayload(json));
        SaveConfigPayload decodedSave = SaveConfigPayload.STREAM_CODEC.decode(saveBuf);
        assertEquals(42.5, ConfigManager.fromJson(decodedSave.configJson()).chat.localChatRadius);

        FriendlyByteBuf reqBuf = new FriendlyByteBuf(Unpooled.buffer());
        RequestConfigPayload.STREAM_CODEC.encode(reqBuf, new RequestConfigPayload());
        RequestConfigPayload decodedReq = RequestConfigPayload.STREAM_CODEC.decode(reqBuf);
        assertEquals(RequestConfigPayload.TYPE, decodedReq.type());
    }

    @Test
    void anonymousStateSyncPayloadRoundTrips() {
        UUID friend = UUID.randomUUID();
        RoleplayToolsConfig.AnonymousConfig cfg = new RoleplayToolsConfig.AnonymousConfig();
        cfg.enabled = true;
        cfg.blockNametagsThroughBlocks = true;
        cfg.hideNametagCompletely = true;
        cfg.unknownDisplayName = "Stranger";

        AnonymousStateSyncPayload original =
                AnonymousStateSyncPayload.fullSnapshot(cfg, java.util.Set.of(friend));

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        AnonymousStateSyncPayload.STREAM_CODEC.encode(buf, original);
        AnonymousStateSyncPayload decoded = AnonymousStateSyncPayload.STREAM_CODEC.decode(buf);

        assertTrue(decoded.anonymousEnabled());
        assertTrue(decoded.blockNametagsThroughBlocks());
        assertTrue(decoded.hideNametagCompletely());
        assertEquals("Stranger", decoded.unknownDisplayName());
        assertTrue(decoded.knownPlayerIds().contains(friend));
    }
}
