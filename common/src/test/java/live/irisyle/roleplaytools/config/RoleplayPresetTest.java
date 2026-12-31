package live.irisyle.roleplaytools.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class RoleplayPresetTest {

    @Test
    void presetsApplyExpectedSettingsAndPreserveCustomLore() {
        RoleplayToolsConfig config = new RoleplayToolsConfig();
        config.onboarding.serverName = "Eldoria";
        config.onboarding.serverLore = List.of("Custom lore line");

        RoleplayPreset.TOWN_TAVERN.applyTo(config);
        assertEquals("Eldoria", config.onboarding.serverName);
        assertEquals(List.of("Custom lore line"), config.onboarding.serverLore);
        assertTrue(config.chat.enforceLocalChat);
        assertEquals(48.0, config.chat.localChatRadius);
        assertEquals(300, config.character.nameChangeCooldownSeconds);

        RoleplayPreset.GLOBAL_SMP.applyTo(config);
        assertFalse(config.chat.enforceLocalChat);
        assertTrue(config.chat.enabled);

        RoleplayPreset.IDENTITY_ONLY.applyTo(config);
        assertFalse(config.chat.enabled);
        assertTrue(config.character.enabled);
        assertTrue(config.character.showAboveHead);
    }
}
