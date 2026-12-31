package live.irisyle.roleplaytools.character;

import java.util.UUID;

/**
 * Persistent roleplay identity for a single player in a world.
 *
 * @param playerId the player's Minecraft UUID
 * @param characterName the chosen in-character name, or empty string if unset
 * @param onboarded whether the player has already received the join onboarding prompt
 * @param lastNameChangeEpochSeconds Unix timestamp (seconds) of the last name change
 */
public record CharacterProfile(
        UUID playerId, String characterName, boolean onboarded, long lastNameChangeEpochSeconds) {

    public boolean hasCharacterName() {
        return characterName != null && !characterName.isBlank();
    }
}
