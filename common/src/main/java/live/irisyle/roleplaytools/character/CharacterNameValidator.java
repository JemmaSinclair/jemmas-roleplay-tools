package live.irisyle.roleplaytools.character;

import java.util.regex.Pattern;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;

/**
 * Validates player-supplied character names against the active {@link
 * RoleplayToolsConfig.CharacterConfig}.
 */
public final class CharacterNameValidator {

    private static final Pattern ALLOWED_WITH_SPACES =
            Pattern.compile("^[\\p{L}\\p{N} .'_\\-]+$");
    private static final Pattern ALLOWED_NO_SPACES =
            Pattern.compile("^[\\p{L}\\p{N}.'_\\-]+$");

    private CharacterNameValidator() {
        // Utility class
    }

    /** Result of validating a proposed character name. */
    public record ValidationResult(boolean valid, String normalizedName, String errorMessage) {
        public static ValidationResult ok(String normalizedName) {
            return new ValidationResult(true, normalizedName, null);
        }

        public static ValidationResult error(String message) {
            return new ValidationResult(false, "", message);
        }
    }

    /**
     * Normalizes whitespace and checks length, allowed characters, and formatting-code safety.
     *
     * @param rawName raw input from the player
     * @param config active character configuration
     * @return a {@link ValidationResult} containing either the normalized name or a clear error
     */
    public static ValidationResult validate(
            String rawName, RoleplayToolsConfig.CharacterConfig config) {
        if (rawName == null) {
            return ValidationResult.error("Character name cannot be empty.");
        }

        String normalized = rawName.trim().replaceAll("\\s+", " ");
        if (normalized.isEmpty()) {
            return ValidationResult.error("Character name cannot be empty.");
        }

        if (normalized.length() < config.minNameLength) {
            return ValidationResult.error(
                    "Character name must be at least " + config.minNameLength + " characters.");
        }

        if (normalized.length() > config.maxNameLength) {
            return ValidationResult.error(
                    "Character name cannot exceed " + config.maxNameLength + " characters.");
        }

        if (!config.allowSpacesInName && normalized.contains(" ")) {
            return ValidationResult.error("Spaces are not allowed in character names on this server.");
        }

        Pattern pattern = config.allowSpacesInName ? ALLOWED_WITH_SPACES : ALLOWED_NO_SPACES;
        if (!pattern.matcher(normalized).matches()) {
            return ValidationResult.error(
                    "Character names may only contain letters, numbers, spaces, hyphens, apostrophes, periods, and underscores.");
        }

        return ValidationResult.ok(normalized);
    }

    /**
     * Calculates remaining cooldown seconds before a player may change their character name again.
     *
     * @param lastChangeEpochSeconds timestamp of the previous name change (0 if never changed)
     * @param nowEpochSeconds current Unix timestamp in seconds
     * @param cooldownSeconds configured cooldown in seconds
     * @return remaining seconds, or {@code 0} if the player is allowed to change now
     */
    public static long remainingCooldownSeconds(
            long lastChangeEpochSeconds, long nowEpochSeconds, int cooldownSeconds) {
        if (cooldownSeconds <= 0 || lastChangeEpochSeconds <= 0) {
            return 0L;
        }
        long elapsed = Math.max(0L, nowEpochSeconds - lastChangeEpochSeconds);
        return Math.max(0L, cooldownSeconds - elapsed);
    }
}
