package live.irisyle.roleplaytools.config;

import java.util.ArrayList;
import java.util.List;

/**
 * One-click curated configuration presets for common Minecraft roleplay server styles.
 *
 * <p>Used by the in-game custom config studio so server owners can switch between popular setups
 * instantly and then fine-tune individual options.
 */
public enum RoleplayPreset {
    IMMERSIVE_LOCAL(
            "Immersive Local RP",
            "Enforced 32-block local chat, forced character popup, overhead nameplates, local /me, global /ooc."),
    TOWN_TAVERN(
            "Town & Tavern RP",
            "Wider 48-block local chat, 5-minute name cooldown, warm storybook chat style."),
    GLOBAL_SMP(
            "Global Story SMP",
            "Server-wide formatted chat with character names, /me and /ooc enabled, relaxed onboarding."),
    IDENTITY_ONLY(
            "Identity Only",
            "Character names in chat and above head, vanilla chat untouched, commands optional.");

    private final String displayName;
    private final String description;

    RoleplayPreset(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    /** Applies this preset's curated settings onto {@code target} without wiping custom lore. */
    public void applyTo(RoleplayToolsConfig target) {
        List<String> preservedLore =
                target.onboarding != null && target.onboarding.serverLore != null
                        ? new ArrayList<>(target.onboarding.serverLore)
                        : new ArrayList<>();
        String preservedServerName =
                target.onboarding != null && target.onboarding.serverName != null
                        ? target.onboarding.serverName
                        : "the Realm";

        RoleplayToolsConfig fresh = new RoleplayToolsConfig();
        switch (this) {
            case IMMERSIVE_LOCAL -> {
                fresh.onboarding.enabled = true;
                fresh.onboarding.promptUntilCharacterNamed = true;
                fresh.onboarding.showCommandGuide = true;
                fresh.character.enabled = true;
                fresh.character.showInChat = true;
                fresh.character.showAboveHead = true;
                fresh.anonymous.enabled = true;
                fresh.anonymous.blockNametagsThroughBlocks = true;
                fresh.chat.enabled = true;
                fresh.chat.enforceLocalChat = true;
                fresh.chat.localChatRadius = 32.0;
                fresh.chat.localChatFormat = "&6{name} &8» &f{message}";
                fresh.commands.meEnabled = true;
                fresh.commands.meUseLocalRadius = true;
                fresh.commands.meRadius = 32.0;
                fresh.commands.oocEnabled = true;
                fresh.commands.oocGlobal = true;
            }
            case TOWN_TAVERN -> {
                fresh.onboarding.enabled = true;
                fresh.onboarding.promptUntilCharacterNamed = true;
                fresh.onboarding.showCommandGuide = true;
                fresh.character.enabled = true;
                fresh.character.showInChat = true;
                fresh.character.showAboveHead = true;
                fresh.character.nameChangeCooldownSeconds = 300;
                fresh.chat.enabled = true;
                fresh.chat.enforceLocalChat = true;
                fresh.chat.localChatRadius = 48.0;
                fresh.chat.localChatFormat = "&6{name} &8» &f{message}";
                fresh.commands.meEnabled = true;
                fresh.commands.meUseLocalRadius = true;
                fresh.commands.meRadius = 48.0;
                fresh.commands.meFormat = "&e* &6{name} &7{action}";
                fresh.commands.oocEnabled = true;
                fresh.commands.oocGlobal = true;
            }
            case GLOBAL_SMP -> {
                fresh.onboarding.enabled = true;
                fresh.onboarding.promptUntilCharacterNamed = false;
                fresh.onboarding.showCommandGuide = true;
                fresh.character.enabled = true;
                fresh.character.showInChat = true;
                fresh.character.showAboveHead = true;
                fresh.anonymous.enabled = false;
                fresh.anonymous.blockNametagsThroughBlocks = false;
                fresh.chat.enabled = true;
                fresh.chat.enforceLocalChat = false;
                fresh.chat.globalChatFormat = "&b{name}&7: &f{message}";
                fresh.commands.meEnabled = true;
                fresh.commands.meUseLocalRadius = false;
                fresh.commands.oocEnabled = true;
                fresh.commands.oocGlobal = true;
            }
            case IDENTITY_ONLY -> {
                fresh.onboarding.enabled = true;
                fresh.onboarding.promptUntilCharacterNamed = false;
                fresh.onboarding.showCommandGuide = false;
                fresh.character.enabled = true;
                fresh.character.showInChat = true;
                fresh.character.showAboveHead = true;
                fresh.chat.enabled = false;
                fresh.chat.enforceLocalChat = false;
                fresh.commands.meEnabled = false;
                fresh.commands.oocEnabled = false;
            }
        }

        if (!preservedLore.isEmpty()) {
            fresh.onboarding.serverLore = preservedLore;
        }
        fresh.onboarding.serverName = preservedServerName;
        fresh.sanitize();

        target.onboarding = fresh.onboarding;
        target.character = fresh.character;
        target.anonymous = fresh.anonymous;
        target.chat = fresh.chat;
        target.commands = fresh.commands;
    }
}
