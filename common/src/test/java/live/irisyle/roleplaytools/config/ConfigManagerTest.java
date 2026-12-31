package live.irisyle.roleplaytools.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigManagerTest {

    @Test
    void createsReadableDefaultConfigOnFirstLoad(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve(ConfigManager.FILE_NAME);
        RoleplayToolsConfig loaded = ConfigManager.load(file);

        assertTrue(Files.exists(file), "Default JSON config should be written to disk");
        assertTrue(loaded.onboarding.enabled);
        assertTrue(loaded.onboarding.showCommandGuide);
        assertTrue(loaded.character.enabled);
        assertTrue(loaded.character.showInChat);
        assertTrue(loaded.character.showAboveHead);
        assertTrue(loaded.chat.enabled);
        assertTrue(loaded.chat.enforceLocalChat);
        assertTrue(loaded.commands.meEnabled);
        assertTrue(loaded.commands.oocEnabled);
    }

    @Test
    void persistsChangesAndReloadsCleanly(@TempDir Path tempDir) {
        Path file = tempDir.resolve(ConfigManager.FILE_NAME);
        RoleplayToolsConfig config = ConfigManager.load(file);

        config.onboarding.serverName = "Eldoria RP";
        config.chat.enforceLocalChat = false;
        config.chat.localChatRadius = 48.0;
        ConfigManager.save();

        RoleplayToolsConfig reloaded = ConfigManager.reload();
        assertEquals("Eldoria RP", reloaded.onboarding.serverName);
        assertFalse(reloaded.chat.enforceLocalChat);
        assertEquals(48.0, reloaded.chat.localChatRadius);
    }

    @Test
    void sanitizesInvalidNumericBounds(@TempDir Path tempDir) {
        Path file = tempDir.resolve(ConfigManager.FILE_NAME);
        RoleplayToolsConfig config = ConfigManager.load(file);

        config.character.minNameLength = -5;
        config.character.maxNameLength = 200;
        config.chat.localChatRadius = -10.0;
        config.commands.meRadius = Double.NaN;
        config.sanitize();

        assertEquals(1, config.character.minNameLength);
        assertEquals(64, config.character.maxNameLength);
        assertEquals(32.0, config.chat.localChatRadius);
        assertEquals(32.0, config.commands.meRadius);
    }

    @Test
    void jsonRoundTripPreservesAllSectionsAndIsolatesCopy() {
        RoleplayToolsConfig original = new RoleplayToolsConfig();
        original.onboarding.serverName = "Silverpine";
        original.chat.localChatFormat = "&a{name}&f: {message}";
        original.commands.oocGlobal = false;

        String json = ConfigManager.toJson(original);
        RoleplayToolsConfig parsed = ConfigManager.fromJson(json);

        assertEquals("Silverpine", parsed.onboarding.serverName);
        assertEquals("&a{name}&f: {message}", parsed.chat.localChatFormat);
        assertFalse(parsed.commands.oocGlobal);

        parsed.onboarding.serverName = "Mutated";
        assertEquals("Silverpine", original.onboarding.serverName);
    }
}
