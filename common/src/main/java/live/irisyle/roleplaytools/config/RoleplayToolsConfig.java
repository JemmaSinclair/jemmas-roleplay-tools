package live.irisyle.roleplaytools.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Root configuration model for Jemma's Roleplay Tools.
 *
 * <p>Serialized as pretty-printed JSON in {@code config/jemmas_roleplay_tools.json} so server
 * owners and players can read and edit every setting by hand or through in-game config menus. Every
 * major feature has an explicit {@code enabled} toggle.
 */
public final class RoleplayToolsConfig {

    public OnboardingConfig onboarding = new OnboardingConfig();
    public CharacterConfig character = new CharacterConfig();
    public AnonymousConfig anonymous = new AnonymousConfig();
    public ChatConfig chat = new ChatConfig();
    public CommandsConfig commands = new CommandsConfig();

    /** Ensures all nested sections and numeric bounds are valid after loading from disk. */
    public void sanitize() {
        if (onboarding == null) {
            onboarding = new OnboardingConfig();
        }
        if (character == null) {
            character = new CharacterConfig();
        }
        if (anonymous == null) {
            anonymous = new AnonymousConfig();
        }
        if (chat == null) {
            chat = new ChatConfig();
        }
        if (commands == null) {
            commands = new CommandsConfig();
        }

        onboarding.sanitize();
        character.sanitize();
        anonymous.sanitize();
        chat.sanitize();
        commands.sanitize();
    }

    /** Settings for the welcome lore message and character-name prompt shown when joining. */
    public static final class OnboardingConfig {
        public boolean enabled = true;
        public String serverName = "the Realm";
        public List<String> serverLore =
                new ArrayList<>(
                        List.of(
                                "Welcome, traveler! Every voice here belongs to a character with their own story.",
                                "Before you begin your journey, choose a character name to step into the world."));
        public boolean promptUntilCharacterNamed = true;
        public boolean showCommandGuide = true;
        public List<String> commandGuideLines =
                new ArrayList<>(
                        List.of(
                                "&e/me <action> &7- Perform an in-character action (e.g. &o* Aria adjusts her cloak&7).",
                                "&e/ooc <message> &7- Speak Out Of Character with other players.",
                                "&e/meet <player> &7- Introduce yourself so a nearby player can see your name.",
                                "&e/character name <name> &7- Set or update your character name."));

        void sanitize() {
            if (serverName == null || serverName.isBlank()) {
                serverName = "the Realm";
            }
            if (serverLore == null) {
                serverLore = new ArrayList<>();
            }
            if (commandGuideLines == null) {
                commandGuideLines = new ArrayList<>();
            }
        }
    }

    /** Settings for player character names displayed in chat and above players' heads. */
    public static final class CharacterConfig {
        public boolean enabled = true;
        public boolean showInChat = true;
        public boolean showAboveHead = true;
        public boolean allowPlayerNameChange = true;
        public boolean allowSpacesInName = true;
        public int minNameLength = 2;
        public int maxNameLength = 32;
        public int nameChangeCooldownSeconds = 0;

        void sanitize() {
            minNameLength = Math.max(1, Math.min(minNameLength, 32));
            maxNameLength = Math.max(minNameLength, Math.min(maxNameLength, 64));
            nameChangeCooldownSeconds = Math.max(0, nameChangeCooldownSeconds);
        }
    }

    /**
     * Settings for Anonymous Characters, nametag occlusion through solid blocks, and {@code /meet}.
     */
    public static final class AnonymousConfig {
        public boolean enabled = true;
        public boolean blockNametagsThroughBlocks = true;
        public boolean hideNametagCompletely = false;
        public String unknownDisplayName = "???";
        public double meetRadius = 16.0;
        public boolean mutualMeet = false;

        void sanitize() {
            if (unknownDisplayName == null || unknownDisplayName.isBlank()) {
                unknownDisplayName = "???";
            }
            if (!Double.isFinite(meetRadius) || meetRadius < 2.0) {
                meetRadius = 16.0;
            }
            meetRadius = Math.min(meetRadius, 128.0);
        }
    }

    /** Settings for custom chat formatting and optional server-enforced local proximity chat. */
    public static final class ChatConfig {
        public boolean enabled = true;
        public boolean enforceLocalChat = true;
        public double localChatRadius = 32.0;
        public String localChatFormat = "&6{name} &8» &f{message}";
        public String globalChatFormat = "&8[Global] &6{name} &8» &f{message}";

        void sanitize() {
            if (!Double.isFinite(localChatRadius) || localChatRadius < 1.0) {
                localChatRadius = 32.0;
            }
            if (localChatFormat == null || localChatFormat.isBlank()) {
                localChatFormat = "&6{name} &8» &f{message}";
            }
            if (globalChatFormat == null || globalChatFormat.isBlank()) {
                globalChatFormat = "&8[Global] &6{name} &8» &f{message}";
            }
        }
    }

    /** Settings and formatting templates for default roleplay chat commands. */
    public static final class CommandsConfig {
        public boolean characterCommandEnabled = true;
        public boolean meEnabled = true;
        public String meFormat = "&7* &f{name} &7{action}";
        public boolean meUseLocalRadius = true;
        public double meRadius = 32.0;

        public boolean oocEnabled = true;
        public String oocFormat = "&8[OOC] &7{name} &8({username}): &f{message}";
        public boolean oocGlobal = true;
        public double oocLocalRadius = 48.0;

        void sanitize() {
            if (meFormat == null || meFormat.isBlank()) {
                meFormat = "&7* &f{name} &7{action}";
            }
            if (!Double.isFinite(meRadius) || meRadius < 1.0) {
                meRadius = 32.0;
            }
            if (oocFormat == null || oocFormat.isBlank()) {
                oocFormat = "&8[OOC] &7{name} &8({username}): &f{message}";
            }
            if (!Double.isFinite(oocLocalRadius) || oocLocalRadius < 1.0) {
                oocLocalRadius = 48.0;
            }
        }
    }
}
