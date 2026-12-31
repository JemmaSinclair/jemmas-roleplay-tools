package live.irisyle.roleplaytools.client.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.chat.ChatFormatter;
import live.irisyle.roleplaytools.client.onboarding.CharacterOnboardingScreen;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayPreset;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.ShowOnboardingPopupPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Custom 5-tab Roleplay Configuration Studio for Jemma's Roleplay Tools.
 *
 * <p>All config menu mods (Mod Menu, NeoForge Mods, Configured, Catalogue) and {@code /jrt config}
 * route directly to this screen. Features 1-click server presets, interactive sliders, color code
 * chips, live chat/nameplate/command previews, and an interactive onboarding popup preview—all in a
 * scissored scrollable card that stays crisp and readable at every GUI scale.
 */
public final class RoleplayConfigScreen extends Screen {

    private enum Tab {
        PRESETS("Presets"),
        ONBOARDING("Lore"),
        CHARACTER("Identity"),
        CHAT("Chat"),
        COMMANDS("Commands");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private record FieldLabel(Component text, int x, int baseY) {}

    private record ScrollEntry(AbstractWidget widget, int baseY) {}

    private record PreviewCard(int x, int baseY, int width, int height, Supplier<List<Component>> lines) {}

    private static final int[] COOLDOWN_STEPS = {0, 15, 30, 60, 300, 900, 1800, 3600};

    private final Screen parent;
    private final RoleplayToolsConfig workingCopy;
    private final Consumer<RoleplayToolsConfig> onSave;
    private final boolean remoteServerMode;

    private Tab activeTab = Tab.PRESETS;
    private String statusBanner = "";
    private final List<FieldLabel> labels = new ArrayList<>();
    private final List<ScrollEntry> scrollEntries = new ArrayList<>();
    private final List<PreviewCard> previewCards = new ArrayList<>();
    private final List<Runnable> flushers = new ArrayList<>();

    private MultiLineEditBox loreBox;
    private MultiLineEditBox guideBox;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelBottom;
    private int viewportTop;
    private int viewportBottom;
    private int scrollOffset;
    private int maxScroll;

    public RoleplayConfigScreen(Screen parent) {
        this(parent, ConfigManager.copyCurrent(), ConfigManager::replaceAndSave, false);
    }

    public RoleplayConfigScreen(
            Screen parent,
            RoleplayToolsConfig workingCopy,
            Consumer<RoleplayToolsConfig> onSave,
            boolean remoteServerMode) {
        super(
                Component.literal(
                        RoleplayToolsConstants.MOD_NAME
                                + (remoteServerMode ? " — Server Studio" : " — Studio")));
        this.parent = parent;
        this.workingCopy = workingCopy;
        this.onSave = onSave;
        this.remoteServerMode = remoteServerMode;
    }

    public Screen getParentScreen() {
        return this.parent;
    }

    @Override
    protected void init() {
        this.labels.clear();
        this.scrollEntries.clear();
        this.previewCards.clear();
        this.flushers.clear();
        this.loreBox = null;
        this.guideBox = null;

        int marginX = Math.max(6, Math.min(20, this.width / 24));
        int marginY = Math.max(6, Math.min(14, this.height / 24));

        this.panelWidth = Math.min(this.width - marginX * 2, 460);
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = marginY;
        this.panelBottom = this.height - marginY;

        int innerPad = 10;
        int contentWidth = this.panelWidth - innerPad * 2;
        int leftX = this.panelLeft + innerPad;

        // Responsive 5-tab bar that fits cleanly even at 320px width
        int tabGap = 3;
        int tabCount = Tab.values().length;
        int tabWidth = (contentWidth - tabGap * (tabCount - 1)) / tabCount;
        int tabY = this.panelTop + 22;

        for (int i = 0; i < tabCount; i++) {
            Tab tab = Tab.values()[i];
            Button tabBtn =
                    Button.builder(
                                    Component.literal(tab.label)
                                            .withStyle(
                                                    tab == activeTab
                                                            ? ChatFormatting.GOLD
                                                            : ChatFormatting.WHITE),
                                    btn -> switchTab(tab))
                            .bounds(leftX + i * (tabWidth + tabGap), tabY, tabWidth, 18)
                            .build();
            tabBtn.active = tab != activeTab;
            this.addRenderableWidget(tabBtn);
        }

        this.viewportTop = tabY + 23;
        this.viewportBottom = this.panelBottom - 29;

        int colGap = 6;
        int fieldAreaW = contentWidth - 8; // Reserve right edge for scrollbar
        int halfWidth = (fieldAreaW - colGap) / 2;
        int rightX = leftX + halfWidth + colGap;
        int y = this.viewportTop + 4;

        int endY =
                switch (activeTab) {
                    case PRESETS -> buildPresetsTab(leftX, rightX, fieldAreaW, halfWidth, y);
                    case ONBOARDING -> buildOnboardingTab(leftX, rightX, fieldAreaW, halfWidth, y);
                    case CHARACTER -> buildCharacterTab(leftX, rightX, fieldAreaW, halfWidth, y);
                    case CHAT -> buildChatTab(leftX, rightX, fieldAreaW, halfWidth, y);
                    case COMMANDS -> buildCommandsTab(leftX, rightX, fieldAreaW, halfWidth, y);
                };

        int contentHeight = (endY - this.viewportTop) + 8;
        int viewportHeight = Math.max(1, this.viewportBottom - this.viewportTop);
        this.maxScroll = Math.max(0, contentHeight - viewportHeight);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, this.maxScroll);
        applyScrollPositions();

        // Responsive footer bar
        int footerY = this.panelBottom - 24;
        int footerGap = 6;
        int btnW = Math.min(118, (contentWidth - footerGap * 2) / 3);
        int totalFooterW = btnW * 3 + footerGap * 2;
        int footerX = (this.width - totalFooterW) / 2;

        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Preview Popup").withStyle(ChatFormatting.AQUA),
                                btn -> openOnboardingPreview())
                        .bounds(footerX, footerY, btnW, 20)
                        .build());

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_CANCEL, btn -> this.onClose())
                        .bounds(footerX + btnW + footerGap, footerY, btnW, 20)
                        .build());

        this.addRenderableWidget(
                Button.builder(
                                Component.literal(remoteServerMode ? "Save to Server" : "Save")
                                        .withStyle(ChatFormatting.GREEN),
                                btn -> {
                                    flushInputs();
                                    workingCopy.sanitize();
                                    onSave.accept(workingCopy);
                                    this.onClose();
                                })
                        .bounds(footerX + (btnW + footerGap) * 2, footerY, btnW, 20)
                        .build());
    }

    private int buildPresetsTab(int leftX, int rightX, int fullW, int halfW, int y) {
        addSectionHeader(leftX, y, "1-Click Roleplay Presets", ChatFormatting.GOLD);
        y += 13;

        RoleplayPreset[] presets = RoleplayPreset.values();
        for (int i = 0; i < presets.length; i += 2) {
            RoleplayPreset leftPreset = presets[i];
            addScrollableWidget(
                    Button.builder(
                                    Component.literal(leftPreset.displayName()),
                                    btn -> applyPreset(leftPreset))
                            .bounds(leftX, y, halfW, 20)
                            .build(),
                    y);

            if (i + 1 < presets.length) {
                RoleplayPreset rightPreset = presets[i + 1];
                addScrollableWidget(
                        Button.builder(
                                        Component.literal(rightPreset.displayName()),
                                        btn -> applyPreset(rightPreset))
                                .bounds(rightX, y, halfW, 20)
                                .build(),
                        y);
            }
            y += 23;
        }

        if (!statusBanner.isBlank()) {
            labels.add(
                    new FieldLabel(
                            Component.literal(statusBanner).withStyle(ChatFormatting.GREEN),
                            leftX,
                            y));
            y += 13;
        }

        y += 4;
        addSectionHeader(leftX, y, "Master Feature Switches", ChatFormatting.AQUA);
        y += 13;

        addToggle(
                leftX,
                y,
                halfW,
                "Join Onboarding",
                () -> workingCopy.onboarding.enabled,
                v -> workingCopy.onboarding.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Character Names",
                () -> workingCopy.character.enabled,
                v -> workingCopy.character.enabled = v);
        y += 23;

        addToggle(
                leftX,
                y,
                halfW,
                "Custom Chat",
                () -> workingCopy.chat.enabled,
                v -> workingCopy.chat.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Local Chat Only",
                () -> workingCopy.chat.enforceLocalChat,
                v -> workingCopy.chat.enforceLocalChat = v);
        y += 23;

        addToggle(
                leftX,
                y,
                halfW,
                "/me Emotes",
                () -> workingCopy.commands.meEnabled,
                v -> workingCopy.commands.meEnabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "/ooc Chat",
                () -> workingCopy.commands.oocEnabled,
                v -> workingCopy.commands.oocEnabled = v);
        y += 23;

        addToggle(
                leftX,
                y,
                halfW,
                "Anonymous Mode",
                () -> workingCopy.anonymous.enabled,
                v -> workingCopy.anonymous.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Block Wall Tags",
                () -> workingCopy.anonymous.blockNametagsThroughBlocks,
                v -> workingCopy.anonymous.blockNametagsThroughBlocks = v);
        y += 26;

        // Live summary card
        previewCards.add(
                new PreviewCard(
                        leftX,
                        y,
                        fullW,
                        42,
                        () ->
                                List.of(
                                        Component.literal("Active Server Summary")
                                                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                                        Component.literal(
                                                        "Chat: "
                                                                + (workingCopy.chat.enabled
                                                                        ? (workingCopy.chat.enforceLocalChat
                                                                                ? "Local ("
                                                                                        + (int)
                                                                                                workingCopy
                                                                                                        .chat
                                                                                                        .localChatRadius
                                                                                        + "m)"
                                                                                : "Global Formatted")
                                                                        : "Vanilla")
                                                                + "  |  Nameplates: "
                                                                + (workingCopy.character.enabled
                                                                                && workingCopy
                                                                                        .character
                                                                                        .showAboveHead
                                                                        ? "ON"
                                                                        : "OFF"))
                                                .withStyle(ChatFormatting.GRAY))));
        return y + 48;
    }

    private int buildOnboardingTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.OnboardingConfig cfg = workingCopy.onboarding;

        addToggle(leftX, y, halfW, "Onboarding", () -> cfg.enabled, v -> cfg.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Prompt Until Named",
                () -> cfg.promptUntilCharacterNamed,
                v -> cfg.promptUntilCharacterNamed = v);
        y += 23;

        addToggle(
                leftX,
                y,
                halfW,
                "Command Guide",
                () -> cfg.showCommandGuide,
                v -> cfg.showCommandGuide = v);
        y += 24;

        addTextField(
                leftX,
                y,
                fullW,
                "Server Name (shown in popup title)",
                cfg.serverName,
                128,
                val -> cfg.serverName = val);
        y += 32;

        // 1-click Color Code Palette bar for lore & command guide
        labels.add(
                new FieldLabel(
                        Component.literal("Insert Color / Style Code into Lore:")
                                .withStyle(ChatFormatting.GRAY),
                        leftX,
                        y));
        y += 11;
        String[][] chips = {
            {"&6", "Gold"},
            {"&e", "Yel"},
            {"&a", "Grn"},
            {"&b", "Aqua"},
            {"&f", "Wht"},
            {"&7", "Gray"},
            {"&l", "Bold"},
            {"&o", "Ital"}
        };
        int chipGap = 2;
        int chipW = (fullW - chipGap * (chips.length - 1)) / chips.length;
        for (int i = 0; i < chips.length; i++) {
            String code = chips[i][0];
            String name = chips[i][1];
            addScrollableWidget(
                    Button.builder(
                                    ChatFormatter.parseStyledText(code + name),
                                    btn -> insertColorCodeIntoLore(code))
                            .bounds(leftX + i * (chipW + chipGap), y, chipW, 16)
                            .build(),
                    y);
        }
        y += 20;

        this.loreBox =
                addMultiLineField(
                        leftX,
                        y,
                        fullW,
                        52,
                        "Server Lore (one paragraph per line)",
                        cfg.serverLore,
                        lines -> cfg.serverLore = lines);
        y += 66;

        this.guideBox =
                addMultiLineField(
                        leftX,
                        y,
                        fullW,
                        52,
                        "Default Command Guide (one line per command)",
                        cfg.commandGuideLines,
                        lines -> cfg.commandGuideLines = lines);
        return y + 66;
    }

    private int buildCharacterTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.CharacterConfig cfg = workingCopy.character;
        RoleplayToolsConfig.AnonymousConfig anon = workingCopy.anonymous;

        addSectionHeader(leftX, y, "Character Names", ChatFormatting.AQUA);
        y += 13;

        addToggle(leftX, y, halfW, "Character Names", () -> cfg.enabled, v -> cfg.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Show in Chat",
                () -> cfg.showInChat,
                v -> cfg.showInChat = v);
        y += 23;

        addToggle(
                leftX,
                y,
                halfW,
                "Show Above Head",
                () -> cfg.showAboveHead,
                v -> cfg.showAboveHead = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Allow Name Change",
                () -> cfg.allowPlayerNameChange,
                v -> cfg.allowPlayerNameChange = v);
        y += 23;

        addToggle(
                leftX,
                y,
                halfW,
                "Allow Spaces",
                () -> cfg.allowSpacesInName,
                v -> cfg.allowSpacesInName = v);
        y += 25;

        addIntSlider(
                leftX,
                y,
                halfW,
                "Min Length",
                1,
                16,
                cfg.minNameLength,
                v -> {
                    cfg.minNameLength = v;
                    if (cfg.maxNameLength < v) {
                        cfg.maxNameLength = v;
                    }
                });
        addIntSlider(
                rightX,
                y,
                halfW,
                "Max Length",
                8,
                64,
                cfg.maxNameLength,
                v -> cfg.maxNameLength = Math.max(cfg.minNameLength, v));
        y += 24;

        addCooldownSlider(
                leftX, y, fullW, cfg.nameChangeCooldownSeconds, v -> cfg.nameChangeCooldownSeconds = v);
        y += 28;

        addSectionHeader(leftX, y, "Anonymous Characters & Nametag Occlusion", ChatFormatting.GOLD);
        y += 13;

        addToggle(
                leftX,
                y,
                halfW,
                "Anonymous Mode",
                () -> anon.enabled,
                v -> anon.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Block Wall Tags",
                () -> anon.blockNametagsThroughBlocks,
                v -> anon.blockNametagsThroughBlocks = v);
        y += 23;

        addScrollableWidget(
                Button.builder(
                                Component.literal(
                                                "Stranger Tag: "
                                                        + (anon.hideNametagCompletely
                                                                ? "Hidden"
                                                                : anon.unknownDisplayName))
                                        .withStyle(ChatFormatting.YELLOW),
                                b -> {
                                    anon.hideNametagCompletely = !anon.hideNametagCompletely;
                                    b.setMessage(
                                            Component.literal(
                                                            "Stranger Tag: "
                                                                    + (anon.hideNametagCompletely
                                                                            ? "Hidden"
                                                                            : anon.unknownDisplayName))
                                                    .withStyle(ChatFormatting.YELLOW));
                                })
                        .bounds(leftX, y, halfW, 20)
                        .build(),
                y);
        addToggle(
                rightX,
                y,
                halfW,
                "Mutual /meet",
                () -> anon.mutualMeet,
                v -> anon.mutualMeet = v);
        y += 23;

        addRadiusSlider(
                leftX, y, halfW, "/meet Radius", 4, 64, anon.meetRadius, v -> anon.meetRadius = v);
        addTextField(
                rightX,
                y - 4,
                halfW,
                "Unknown Tag Text",
                anon.unknownDisplayName,
                32,
                v -> anon.unknownDisplayName = v);
        y += 30;

        // Live Nameplate Preview Card
        previewCards.add(
                new PreviewCard(
                        leftX,
                        y,
                        fullW,
                        52,
                        () -> {
                            boolean active = cfg.enabled && cfg.showAboveHead;
                            String metText = active ? "Aria Vance" : "JemmaSinclair (vanilla)";
                            String strangerText =
                                    !anon.enabled
                                            ? metText
                                            : (anon.hideNametagCompletely
                                                    ? "(No nametag shown)"
                                                    : anon.unknownDisplayName);
                            return List.of(
                                    Component.literal("Live Overhead Nameplate Preview")
                                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                                    Component.literal("After /meet: ")
                                            .withStyle(ChatFormatting.GRAY)
                                            .append(
                                                    Component.literal(metText)
                                                            .withStyle(ChatFormatting.WHITE)),
                                    Component.literal("Stranger sees: ")
                                            .withStyle(ChatFormatting.GRAY)
                                            .append(
                                                    Component.literal(strangerText)
                                                            .withStyle(ChatFormatting.YELLOW)));
                        }));
        return y + 58;
    }

    private int buildChatTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.ChatConfig cfg = workingCopy.chat;

        addToggle(leftX, y, halfW, "Custom Chat", () -> cfg.enabled, v -> cfg.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Enforce Local Chat",
                () -> cfg.enforceLocalChat,
                v -> cfg.enforceLocalChat = v);
        y += 23;

        addRadiusSlider(
                leftX,
                y,
                fullW,
                "Local Radius",
                4,
                128,
                cfg.localChatRadius,
                v -> cfg.localChatRadius = v);
        y += 25;

        // Quick 1-click chat style presets
        labels.add(
                new FieldLabel(
                        Component.literal("Quick Chat Style Presets:")
                                .withStyle(ChatFormatting.GRAY),
                        leftX,
                        y));
        y += 11;
        String[][] styles = {
            {"Storybook", "&6{name} &8» &f{message}"},
            {"Classic", "&f{name}&7: &f{message}"},
            {"Minimal", "&e{name}&7: &r{message}"},
            {"IC Tag", "&8[IC] &b{name}&7: &f{message}"}
        };
        int sGap = 4;
        int sW = (fullW - sGap * (styles.length - 1)) / styles.length;
        for (int i = 0; i < styles.length; i++) {
            String label = styles[i][0];
            String template = styles[i][1];
            addScrollableWidget(
                    Button.builder(
                                    Component.literal(label),
                                    btn -> {
                                        cfg.localChatFormat = template;
                                        this.rebuildWidgets();
                                    })
                            .bounds(leftX + i * (sW + sGap), y, sW, 18)
                            .build(),
                    y);
        }
        y += 22;

        addTextField(
                leftX,
                y,
                fullW,
                "Local Chat Format ({name}, {username}, {message})",
                cfg.localChatFormat,
                256,
                v -> cfg.localChatFormat = v);
        y += 32;

        addTextField(
                leftX,
                y,
                fullW,
                "Global Chat Format ({name}, {username}, {message})",
                cfg.globalChatFormat,
                256,
                v -> cfg.globalChatFormat = v);
        y += 34;

        // Live Colored Chat Preview
        previewCards.add(
                new PreviewCard(
                        leftX,
                        y,
                        fullW,
                        44,
                        () -> {
                            String template =
                                    cfg.enforceLocalChat
                                            ? cfg.localChatFormat
                                            : cfg.globalChatFormat;
                            Component sample =
                                    ChatFormatter.formatTemplate(
                                            template,
                                            Map.of(
                                                    "name", "Aria Vance",
                                                    "username", "JemmaSinclair",
                                                    "message", "Did you hear footsteps outside?"));
                            return List.of(
                                    Component.literal(
                                                    "Live Chat Preview ("
                                                            + (cfg.enforceLocalChat
                                                                    ? "Local "
                                                                            + (int)
                                                                                    cfg.localChatRadius
                                                                            + "m"
                                                                    : "Global")
                                                            + ")")
                                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                                    sample);
                        }));
        return y + 50;
    }

    private int buildCommandsTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.CommandsConfig cfg = workingCopy.commands;

        addToggle(
                leftX,
                y,
                halfW,
                "/character Cmd",
                () -> cfg.characterCommandEnabled,
                v -> cfg.characterCommandEnabled = v);
        addToggle(rightX, y, halfW, "/me Cmd", () -> cfg.meEnabled, v -> cfg.meEnabled = v);
        y += 23;

        addToggle(
                leftX,
                y,
                halfW,
                "/me Local Radius",
                () -> cfg.meUseLocalRadius,
                v -> cfg.meUseLocalRadius = v);
        addRadiusSlider(
                rightX, y, halfW, "/me Radius", 4, 128, cfg.meRadius, v -> cfg.meRadius = v);
        y += 24;

        addTextField(
                leftX,
                y,
                fullW,
                "/me Format ({name}, {username}, {action})",
                cfg.meFormat,
                256,
                v -> cfg.meFormat = v);
        y += 32;

        addToggle(leftX, y, halfW, "/ooc Cmd", () -> cfg.oocEnabled, v -> cfg.oocEnabled = v);
        addToggle(
                rightX, y, halfW, "/ooc Global", () -> cfg.oocGlobal, v -> cfg.oocGlobal = v);
        y += 23;

        addRadiusSlider(
                leftX,
                y,
                fullW,
                "/ooc Local Radius",
                4,
                128,
                cfg.oocLocalRadius,
                v -> cfg.oocLocalRadius = v);
        y += 24;

        addTextField(
                leftX,
                y,
                fullW,
                "/ooc Format ({name}, {username}, {message})",
                cfg.oocFormat,
                256,
                v -> cfg.oocFormat = v);
        y += 34;

        // Live /me & /ooc preview
        previewCards.add(
                new PreviewCard(
                        leftX,
                        y,
                        fullW,
                        54,
                        () -> {
                            Component meSample =
                                    ChatFormatter.formatTemplate(
                                            cfg.meFormat,
                                            Map.of(
                                                    "name", "Aria Vance",
                                                    "username", "JemmaSinclair",
                                                    "action", "adjusts her lantern",
                                                    "message", "adjusts her lantern"));
                            Component oocSample =
                                    ChatFormatter.formatTemplate(
                                            cfg.oocFormat,
                                            Map.of(
                                                    "name", "Aria Vance",
                                                    "username", "JemmaSinclair",
                                                    "message", "brb grabbing water!"));
                            return List.of(
                                    Component.literal("Live /me & /ooc Preview")
                                            .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                                    meSample,
                                    oocSample);
                        }));
        return y + 60;
    }

    private void applyPreset(RoleplayPreset preset) {
        flushInputs();
        preset.applyTo(workingCopy);
        this.statusBanner = "Applied preset: " + preset.displayName();
        this.rebuildWidgets();
    }

    private void openOnboardingPreview() {
        flushInputs();
        workingCopy.sanitize();
        if (this.minecraft != null) {
            ShowOnboardingPopupPayload previewPayload =
                    ShowOnboardingPopupPayload.open(workingCopy, "");
            this.minecraft.setScreen(new CharacterOnboardingScreen(previewPayload, this));
        }
    }

    private void insertColorCodeIntoLore(String code) {
        MultiLineEditBox target =
                this.guideBox != null && this.guideBox.isFocused() ? this.guideBox : this.loreBox;
        if (target != null) {
            target.setValue(target.getValue() + code);
        }
    }

    private void switchTab(Tab next) {
        flushInputs();
        this.activeTab = next;
        this.scrollOffset = 0;
        this.rebuildWidgets();
    }

    private void flushInputs() {
        for (Runnable flusher : flushers) {
            flusher.run();
        }
    }

    private void applyScrollPositions() {
        for (ScrollEntry entry : scrollEntries) {
            int positionedY = entry.baseY() - scrollOffset;
            entry.widget().setY(positionedY);
            entry.widget().visible =
                    positionedY + entry.widget().getHeight() > viewportTop
                            && positionedY < viewportBottom;
        }
    }

    private void addSectionHeader(int x, int y, String title, ChatFormatting color) {
        labels.add(
                new FieldLabel(
                        Component.literal(title).withStyle(color, ChatFormatting.BOLD), x, y));
    }

    private void addScrollableWidget(AbstractWidget widget, int baseY) {
        this.addWidget(widget);
        this.scrollEntries.add(new ScrollEntry(widget, baseY));
    }

    private void addToggle(
            int x,
            int y,
            int width,
            String label,
            Supplier<Boolean> getter,
            Consumer<Boolean> setter) {
        Button btn =
                Button.builder(
                                formatToggleLabel(label, getter.get()),
                                b -> {
                                    boolean next = !getter.get();
                                    setter.accept(next);
                                    b.setMessage(formatToggleLabel(label, next));
                                })
                        .bounds(x, y, width, 20)
                        .build();
        addScrollableWidget(btn, y);
    }

    private void addTextField(
            int x,
            int y,
            int width,
            String label,
            String initialValue,
            int maxLength,
            Consumer<String> consumer) {
        labels.add(new FieldLabel(Component.literal(label).withStyle(ChatFormatting.GRAY), x, y));
        EditBox box = new EditBox(this.font, x, y + 10, width, 18, Component.literal(label));
        box.setMaxLength(maxLength);
        box.setValue(initialValue == null ? "" : initialValue);
        box.setResponder(consumer);
        addScrollableWidget(box, y + 10);
        flushers.add(() -> consumer.accept(box.getValue()));
    }

    private MultiLineEditBox addMultiLineField(
            int x,
            int y,
            int width,
            int height,
            String label,
            List<String> initialLines,
            Consumer<List<String>> consumer) {
        labels.add(new FieldLabel(Component.literal(label).withStyle(ChatFormatting.GRAY), x, y));
        MultiLineEditBox box =
                new MultiLineEditBox(
                        this.font,
                        x,
                        y + 10,
                        width,
                        height,
                        Component.literal("One entry per line..."),
                        Component.literal(label));
        String joined = initialLines == null ? "" : String.join("\n", initialLines);
        box.setValue(joined);
        Runnable parse =
                () -> {
                    List<String> parsed =
                            Arrays.stream(box.getValue().split("\\R"))
                                    .map(String::trim)
                                    .filter(line -> !line.isEmpty())
                                    .collect(Collectors.toCollection(ArrayList::new));
                    consumer.accept(parsed);
                };
        box.setValueListener(text -> parse.run());
        addScrollableWidget(box, y + 10);
        flushers.add(parse);
        return box;
    }

    private void addIntSlider(
            int x, int y, int width, String label, int min, int max, int current, IntConsumer setter) {
        double normalized = (double) (Mth.clamp(current, min, max) - min) / (max - min);
        AbstractSliderButton slider =
                new AbstractSliderButton(x, y, width, 20, Component.empty(), normalized) {
                    @Override
                    protected void updateMessage() {
                        int val = (int) Math.round(min + this.value * (max - min));
                        this.setMessage(Component.literal(label + ": " + val));
                    }

                    @Override
                    protected void applyValue() {
                        int val = (int) Math.round(min + this.value * (max - min));
                        setter.accept(val);
                    }
                };
        slider.setMessage(Component.literal(label + ": " + Mth.clamp(current, min, max)));
        addScrollableWidget(slider, y);
    }

    private void addRadiusSlider(
            int x,
            int y,
            int width,
            String label,
            int min,
            int max,
            double current,
            DoubleConsumer setter) {
        int clamped = (int) Mth.clamp(Math.round(current), min, max);
        double normalized = (double) (clamped - min) / (max - min);
        AbstractSliderButton slider =
                new AbstractSliderButton(x, y, width, 20, Component.empty(), normalized) {
                    @Override
                    protected void updateMessage() {
                        int val = (int) Math.round(min + this.value * (max - min));
                        this.setMessage(Component.literal(label + ": " + val + "m"));
                    }

                    @Override
                    protected void applyValue() {
                        int val = (int) Math.round(min + this.value * (max - min));
                        setter.accept(val);
                    }
                };
        slider.setMessage(Component.literal(label + ": " + clamped + "m"));
        addScrollableWidget(slider, y);
    }

    private void addCooldownSlider(
            int x, int y, int width, int currentSeconds, IntConsumer setter) {
        int bestIndex = 0;
        for (int i = 0; i < COOLDOWN_STEPS.length; i++) {
            if (Math.abs(COOLDOWN_STEPS[i] - currentSeconds)
                    < Math.abs(COOLDOWN_STEPS[bestIndex] - currentSeconds)) {
                bestIndex = i;
            }
        }
        double normalized = (double) bestIndex / (COOLDOWN_STEPS.length - 1);
        AbstractSliderButton slider =
                new AbstractSliderButton(x, y, width, 20, Component.empty(), normalized) {
                    @Override
                    protected void updateMessage() {
                        int idx = (int) Math.round(this.value * (COOLDOWN_STEPS.length - 1));
                        this.setMessage(
                                Component.literal(
                                        "Name Change Cooldown: "
                                                + formatCooldown(COOLDOWN_STEPS[idx])));
                    }

                    @Override
                    protected void applyValue() {
                        int idx = (int) Math.round(this.value * (COOLDOWN_STEPS.length - 1));
                        setter.accept(COOLDOWN_STEPS[idx]);
                    }
                };
        slider.setMessage(
                Component.literal(
                        "Name Change Cooldown: " + formatCooldown(COOLDOWN_STEPS[bestIndex])));
        addScrollableWidget(slider, y);
    }

    private static String formatCooldown(int seconds) {
        if (seconds <= 0) {
            return "Off";
        }
        if (seconds < 60) {
            return seconds + "s";
        }
        if (seconds < 3600) {
            return (seconds / 60) + "m";
        }
        return (seconds / 3600) + "h";
    }

    private static Component formatToggleLabel(String label, boolean enabled) {
        return Component.literal(label + ": ")
                .append(
                        Component.literal(enabled ? "ON" : "OFF")
                                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY >= viewportTop && mouseY <= viewportBottom && maxScroll > 0) {
            for (ScrollEntry entry : scrollEntries) {
                if (entry.widget() instanceof MultiLineEditBox
                        && entry.widget().isMouseOver(mouseX, mouseY)) {
                    if (entry.widget().mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
                        return true;
                    }
                }
            }
            this.scrollOffset =
                    Mth.clamp(this.scrollOffset - (int) (scrollY * 16), 0, this.maxScroll);
            applyScrollPositions();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelBottom, 0xE612141A);
        graphics.renderOutline(panelLeft, panelTop, panelWidth, panelBottom - panelTop, 0xFF4A5568);

        graphics.fill(
                panelLeft + 10,
                viewportTop - 2,
                panelLeft + panelWidth - 10,
                viewportTop - 1,
                0x664A5568);
        graphics.fill(
                panelLeft + 10,
                viewportBottom + 1,
                panelLeft + panelWidth - 10,
                viewportBottom + 2,
                0x664A5568);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelTop + 8, 0xFFFFFF);

        // Scissored scrollable content viewport
        graphics.enableScissor(
                panelLeft + 8, viewportTop, panelLeft + panelWidth - 8, viewportBottom);

        for (FieldLabel label : labels) {
            int y = label.baseY() - scrollOffset;
            if (y + 10 >= viewportTop && y <= viewportBottom) {
                graphics.drawString(this.font, label.text(), label.x(), y, 0xCBD5E0, false);
            }
        }

        for (ScrollEntry entry : scrollEntries) {
            if (entry.widget().visible) {
                entry.widget().render(graphics, mouseX, mouseY, partialTick);
            }
        }

        for (PreviewCard card : previewCards) {
            int y = card.baseY() - scrollOffset;
            if (y + card.height() >= viewportTop && y <= viewportBottom) {
                graphics.fill(
                        card.x(), y, card.x() + card.width(), y + card.height(), 0xCC0B0D12);
                graphics.renderOutline(card.x(), y, card.width(), card.height(), 0xFF334155);
                int lineY = y + 6;
                for (Component line : card.lines().get()) {
                    for (FormattedCharSequence wrapped :
                            this.font.split(line, Math.max(80, card.width() - 12))) {
                        if (lineY + 9 <= y + card.height() - 2) {
                            graphics.drawString(
                                    this.font, wrapped, card.x() + 6, lineY, 0xFFFFFF, false);
                        }
                        lineY += 11;
                    }
                }
            }
        }

        graphics.disableScissor();

        // Scrollbar indicator
        if (maxScroll > 0) {
            int barX = panelLeft + panelWidth - 8;
            int trackHeight = viewportBottom - viewportTop;
            int thumbHeight = Math.max(16, (trackHeight * trackHeight) / (trackHeight + maxScroll));
            int thumbY =
                    viewportTop
                            + (int)
                                    (((double) scrollOffset / maxScroll)
                                            * (trackHeight - thumbHeight));
            graphics.fill(barX, viewportTop, barX + 3, viewportBottom, 0x44FFFFFF);
            graphics.fill(barX, thumbY, barX + 3, thumbY + thumbHeight, 0xCCCBD5E0);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
