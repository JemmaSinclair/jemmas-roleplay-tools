package live.irisyle.roleplaytools.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import org.junit.jupiter.api.Test;

class CharacterNameValidatorTest {

    @Test
    void acceptsValidMultiWordCharacterName() {
        RoleplayToolsConfig.CharacterConfig config = new RoleplayToolsConfig.CharacterConfig();
        CharacterNameValidator.ValidationResult result =
                CharacterNameValidator.validate("  Lady   Aria   Vance  ", config);

        assertTrue(result.valid());
        assertEquals("Lady Aria Vance", result.normalizedName());
    }

    @Test
    void rejectsSpacesWhenDisallowed() {
        RoleplayToolsConfig.CharacterConfig config = new RoleplayToolsConfig.CharacterConfig();
        config.allowSpacesInName = false;

        CharacterNameValidator.ValidationResult result =
                CharacterNameValidator.validate("Aria Vance", config);
        assertFalse(result.valid());
    }

    @Test
    void rejectsTooShortOrFormattingCodes() {
        RoleplayToolsConfig.CharacterConfig config = new RoleplayToolsConfig.CharacterConfig();

        assertFalse(CharacterNameValidator.validate("A", config).valid());
        assertFalse(CharacterNameValidator.validate("&cEvilAdmin", config).valid());
        assertFalse(CharacterNameValidator.validate("   ", config).valid());
    }

    @Test
    void calculatesRemainingCooldown() {
        assertEquals(0L, CharacterNameValidator.remainingCooldownSeconds(0L, 1000L, 60));
        assertEquals(25L, CharacterNameValidator.remainingCooldownSeconds(1000L, 1035L, 60));
        assertEquals(0L, CharacterNameValidator.remainingCooldownSeconds(1000L, 1065L, 60));
    }
}
