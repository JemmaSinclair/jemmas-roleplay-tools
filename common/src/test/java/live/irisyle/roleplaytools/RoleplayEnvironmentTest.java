package live.irisyle.roleplaytools;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoleplayEnvironmentTest {

    @Test
    void staysDormantInSingleplayer() {
        assertFalse(RoleplayEnvironment.isMultiplayerActive(false, false));
        assertFalse(RoleplayEnvironment.isMultiplayerActive(null));
    }

    @Test
    void activatesOnDedicatedServerAndPublishedLan() {
        assertTrue(RoleplayEnvironment.isMultiplayerActive(true, false));
        assertTrue(RoleplayEnvironment.isMultiplayerActive(false, true));
        assertTrue(RoleplayEnvironment.isMultiplayerActive(true, true));
    }
}
