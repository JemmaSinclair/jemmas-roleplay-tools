package live.irisyle.roleplaytools.client.config;

import java.util.ArrayList;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Builds the categorized Cloth Config GUI for Jemma's Roleplay Tools.
 *
 * <p>Kept in its own class so the JVM only loads Cloth Config types when the mod is actually
 * installed at runtime.
 */
final class ClothConfigScreenBuilder {

    private ClothConfigScreenBuilder() {
        // Utility class
    }

    static Screen create(Screen parent) {
        RoleplayToolsConfig config = ConfigManager.get();
        RoleplayToolsConfig defaults = new RoleplayToolsConfig();

        ConfigBuilder builder =
                ConfigBuilder.create()
                        .setParentScreen(parent)
                        .setTitle(Component.literal(RoleplayToolsConstants.MOD_NAME))
                        .setSavingRunnable(ConfigManager::save);

        ConfigEntryBuilder entries = builder.entryBuilder();

        addOnboardingCategory(builder, entries, config.onboarding, defaults.onboarding);
        addCharacterCategory(builder, entries, config.character, defaults.character);
        addChatCategory(builder, entries, config.chat, defaults.chat);
        addCommandsCategory(builder, entries, config.commands, defaults.commands);

        return builder.build();
    }

    private static void addOnboardingCategory(
            ConfigBuilder builder,
            ConfigEntryBuilder entries,
            RoleplayToolsConfig.OnboardingConfig cfg,
            RoleplayToolsConfig.OnboardingConfig def) {
        ConfigCategory category = builder.getOrCreateCategory(Component.literal("Onboarding"));

        category.addEntry(
                entries.startBooleanToggle(Component.literal("Enable Join Onboarding"), cfg.enabled)
                        .setDefaultValue(def.enabled)
                        .setTooltip(
                                Component.literal(
                                        "Prompt joining players with server lore and a character name setup."))
                        .setSaveConsumer(val -> cfg.enabled = val)
                        .build());

        category.addEntry(
                entries.startStrField(Component.literal("Server Name"), cfg.serverName)
                        .setDefaultValue(def.serverName)
                        .setTooltip(Component.literal("Displayed in the welcome header on join."))
                        .setSaveConsumer(val -> cfg.serverName = val)
                        .build());

        category.addEntry(
                entries.startStrList(Component.literal("Server Lore Lines"), cfg.serverLore)
                        .setDefaultValue(def.serverLore)
                        .setTooltip(
                                Component.literal(
                                        "Lore paragraphs shown to players on join. Supports & color codes."))
                        .setSaveConsumer(val -> cfg.serverLore = new ArrayList<>(val))
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Prompt Until Character Named"),
                                cfg.promptUntilCharacterNamed)
                        .setDefaultValue(def.promptUntilCharacterNamed)
                        .setTooltip(
                                Component.literal(
                                        "Repeat the onboarding prompt on join until the player sets a character name."))
                        .setSaveConsumer(val -> cfg.promptUntilCharacterNamed = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Show Default Command Guide"),
                                cfg.showCommandGuide)
                        .setDefaultValue(def.showCommandGuide)
                        .setTooltip(
                                Component.literal(
                                        "Explain /me, /ooc, and /character name during join onboarding."))
                        .setSaveConsumer(val -> cfg.showCommandGuide = val)
                        .build());

        category.addEntry(
                entries.startStrList(
                                Component.literal("Command Guide Lines"), cfg.commandGuideLines)
                        .setDefaultValue(def.commandGuideLines)
                        .setTooltip(
                                Component.literal(
                                        "Custom instructions shown in the command guide. Supports & color codes."))
                        .setSaveConsumer(val -> cfg.commandGuideLines = new ArrayList<>(val))
                        .build());
    }

    private static void addCharacterCategory(
            ConfigBuilder builder,
            ConfigEntryBuilder entries,
            RoleplayToolsConfig.CharacterConfig cfg,
            RoleplayToolsConfig.CharacterConfig def) {
        ConfigCategory category =
                builder.getOrCreateCategory(Component.literal("Character Identity"));

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Enable Character Names"), cfg.enabled)
                        .setDefaultValue(def.enabled)
                        .setTooltip(
                                Component.literal(
                                        "Master toggle for the character name identity system."))
                        .setSaveConsumer(val -> cfg.enabled = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Show Character Name in Chat"), cfg.showInChat)
                        .setDefaultValue(def.showInChat)
                        .setTooltip(
                                Component.literal(
                                        "Display each player's character name instead of their username in chat."))
                        .setSaveConsumer(val -> cfg.showInChat = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Show Character Name Above Head"),
                                cfg.showAboveHead)
                        .setDefaultValue(def.showAboveHead)
                        .setTooltip(
                                Component.literal(
                                        "Render each player's character name on their overhead nameplate."))
                        .setSaveConsumer(val -> cfg.showAboveHead = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Allow Players to Change Name"),
                                cfg.allowPlayerNameChange)
                        .setDefaultValue(def.allowPlayerNameChange)
                        .setTooltip(
                                Component.literal(
                                        "If disabled, players can only set their character name once unless an admin changes it."))
                        .setSaveConsumer(val -> cfg.allowPlayerNameChange = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Allow Spaces in Character Names"),
                                cfg.allowSpacesInName)
                        .setDefaultValue(def.allowSpacesInName)
                        .setTooltip(
                                Component.literal(
                                        "Allows multi-word names like 'Aria Vance' or 'Sir Rowan'."))
                        .setSaveConsumer(val -> cfg.allowSpacesInName = val)
                        .build());

        category.addEntry(
                entries.startIntField(Component.literal("Minimum Name Length"), cfg.minNameLength)
                        .setDefaultValue(def.minNameLength)
                        .setMin(1)
                        .setMax(32)
                        .setSaveConsumer(val -> cfg.minNameLength = val)
                        .build());

        category.addEntry(
                entries.startIntField(Component.literal("Maximum Name Length"), cfg.maxNameLength)
                        .setDefaultValue(def.maxNameLength)
                        .setMin(1)
                        .setMax(64)
                        .setSaveConsumer(val -> cfg.maxNameLength = val)
                        .build());

        category.addEntry(
                entries.startIntField(
                                Component.literal("Name Change Cooldown (Seconds)"),
                                cfg.nameChangeCooldownSeconds)
                        .setDefaultValue(def.nameChangeCooldownSeconds)
                        .setMin(0)
                        .setTooltip(Component.literal("0 disables the cooldown."))
                        .setSaveConsumer(val -> cfg.nameChangeCooldownSeconds = val)
                        .build());
    }

    private static void addChatCategory(
            ConfigBuilder builder,
            ConfigEntryBuilder entries,
            RoleplayToolsConfig.ChatConfig cfg,
            RoleplayToolsConfig.ChatConfig def) {
        ConfigCategory category = builder.getOrCreateCategory(Component.literal("Chat"));

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Enable Custom Chat Handling"), cfg.enabled)
                        .setDefaultValue(def.enabled)
                        .setTooltip(
                                Component.literal(
                                        "Master toggle for custom chat formatting and local chat routing."))
                        .setSaveConsumer(val -> cfg.enabled = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Enforce Local Proximity Chat"),
                                cfg.enforceLocalChat)
                        .setDefaultValue(def.enforceLocalChat)
                        .setTooltip(
                                Component.literal(
                                        "When enabled, regular chat is only heard by nearby players."))
                        .setSaveConsumer(val -> cfg.enforceLocalChat = val)
                        .build());

        category.addEntry(
                entries.startDoubleField(
                                Component.literal("Local Chat Radius (Blocks)"),
                                cfg.localChatRadius)
                        .setDefaultValue(def.localChatRadius)
                        .setMin(1.0)
                        .setSaveConsumer(val -> cfg.localChatRadius = val)
                        .build());

        category.addEntry(
                entries.startStrField(Component.literal("Local Chat Format"), cfg.localChatFormat)
                        .setDefaultValue(def.localChatFormat)
                        .setTooltip(
                                Component.literal(
                                        "Placeholders: {name}, {username}, {message}. Supports & color codes."))
                        .setSaveConsumer(val -> cfg.localChatFormat = val)
                        .build());

        category.addEntry(
                entries.startStrField(Component.literal("Global Chat Format"), cfg.globalChatFormat)
                        .setDefaultValue(def.globalChatFormat)
                        .setTooltip(
                                Component.literal(
                                        "Used when local chat enforcement is off. Placeholders: {name}, {username}, {message}."))
                        .setSaveConsumer(val -> cfg.globalChatFormat = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Show 'No One Heard You' Notice"),
                                cfg.showNoOneHeardNotice)
                        .setDefaultValue(def.showNoOneHeardNotice)
                        .setTooltip(
                                Component.literal(
                                        "Inform the speaker if no other players are within local chat range."))
                        .setSaveConsumer(val -> cfg.showNoOneHeardNotice = val)
                        .build());
    }

    private static void addCommandsCategory(
            ConfigBuilder builder,
            ConfigEntryBuilder entries,
            RoleplayToolsConfig.CommandsConfig cfg,
            RoleplayToolsConfig.CommandsConfig def) {
        ConfigCategory category = builder.getOrCreateCategory(Component.literal("Commands"));

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("Enable /character Command"),
                                cfg.characterCommandEnabled)
                        .setDefaultValue(def.characterCommandEnabled)
                        .setSaveConsumer(val -> cfg.characterCommandEnabled = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(Component.literal("Enable /me Command"), cfg.meEnabled)
                        .setDefaultValue(def.meEnabled)
                        .setSaveConsumer(val -> cfg.meEnabled = val)
                        .build());

        category.addEntry(
                entries.startStrField(Component.literal("/me Format"), cfg.meFormat)
                        .setDefaultValue(def.meFormat)
                        .setTooltip(
                                Component.literal(
                                        "Placeholders: {name}, {username}, {action}. Supports & color codes."))
                        .setSaveConsumer(val -> cfg.meFormat = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(
                                Component.literal("/me Uses Local Radius"), cfg.meUseLocalRadius)
                        .setDefaultValue(def.meUseLocalRadius)
                        .setSaveConsumer(val -> cfg.meUseLocalRadius = val)
                        .build());

        category.addEntry(
                entries.startDoubleField(Component.literal("/me Radius (Blocks)"), cfg.meRadius)
                        .setDefaultValue(def.meRadius)
                        .setMin(1.0)
                        .setSaveConsumer(val -> cfg.meRadius = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(Component.literal("Enable /ooc Command"), cfg.oocEnabled)
                        .setDefaultValue(def.oocEnabled)
                        .setSaveConsumer(val -> cfg.oocEnabled = val)
                        .build());

        category.addEntry(
                entries.startStrField(Component.literal("/ooc Format"), cfg.oocFormat)
                        .setDefaultValue(def.oocFormat)
                        .setTooltip(
                                Component.literal(
                                        "Placeholders: {name}, {username}, {message}. Supports & color codes."))
                        .setSaveConsumer(val -> cfg.oocFormat = val)
                        .build());

        category.addEntry(
                entries.startBooleanToggle(Component.literal("/ooc Is Global"), cfg.oocGlobal)
                        .setDefaultValue(def.oocGlobal)
                        .setTooltip(
                                Component.literal(
                                        "When enabled, /ooc reaches the whole server even if local chat is enforced."))
                        .setSaveConsumer(val -> cfg.oocGlobal = val)
                        .build());

        category.addEntry(
                entries.startDoubleField(
                                Component.literal("/ooc Local Radius (Blocks)"), cfg.oocLocalRadius)
                        .setDefaultValue(def.oocLocalRadius)
                        .setMin(1.0)
                        .setSaveConsumer(val -> cfg.oocLocalRadius = val)
                        .build());
    }
}
