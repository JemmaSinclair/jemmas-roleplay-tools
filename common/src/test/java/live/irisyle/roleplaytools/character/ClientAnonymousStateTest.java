package live.irisyle.roleplaytools.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import live.irisyle.roleplaytools.command.MeetCommands;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.AnonymousStateSyncPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ClientAnonymousStateTest {

    @AfterEach
    void tearDown() {
        ClientAnonymousState.clear();
    }

    @Test
    void masksStrangersUntilMetAndNeverMasksSelf() {
        UUID self = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        UUID friend = UUID.randomUUID();

        RoleplayToolsConfig.AnonymousConfig cfg = new RoleplayToolsConfig.AnonymousConfig();
        cfg.enabled = true;
        cfg.blockNametagsThroughBlocks = true;
        cfg.hideNametagCompletely = false;
        cfg.unknownDisplayName = "???";

        ClientAnonymousState.setLocalPlayerId(self);
        ClientAnonymousState.applySync(AnonymousStateSyncPayload.fullSnapshot(cfg, Set.of(friend)));

        assertFalse(ClientAnonymousState.isUnknownStranger(self));
        assertFalse(ClientAnonymousState.isUnknownStranger(friend));
        assertTrue(ClientAnonymousState.isUnknownStranger(stranger));
        assertTrue(ClientAnonymousState.isBlockNametagsThroughBlocks());
        assertEquals("???", ClientAnonymousState.getUnknownDisplayName());

        // After stranger introduces themselves via /meet:
        ClientAnonymousState.applySync(AnonymousStateSyncPayload.addKnown(cfg, stranger));
        assertFalse(ClientAnonymousState.isUnknownStranger(stranger));
    }

    @Test
    void formatsDistanceReadoutCleanly() {
        assertEquals("3.4m away", MeetCommands.formatDistanceReadout(3.42));
        assertEquals("0.0m away", MeetCommands.formatDistanceReadout(-1.0));
    }
}
