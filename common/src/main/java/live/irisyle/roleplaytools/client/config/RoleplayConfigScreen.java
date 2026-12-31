package live.irisyle.roleplaytools.client.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Complete 4-tab in-game configuration editor for Jemma's Roleplay Tools.
 *
 * <p>Supports editing every single setting—booleans, strings, numbers, and multi-line lore/command
 * lists—directly in-game without requiring external config mods. Works both locally (from Mod Menu
 * / NeoForge Mods) and live against a multiplayer server (via {@code /jrt config} for OP admins).
 */
public final class RoleplayConfigScreen extends Screen {

    private enum Tab {
        ONBOARDING("Onboarding"),
        CHARACTER("Character"),
        CHAT("Chat"),
        COMMANDS("Commands");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private record FieldLabel(String text, int x, int y) {}

    private final Screen parent;
    private final RoleplayToolsConfig workingCopy;
    private final Consumer<RoleplayToolsConfig> onSave;
    private final boolean remoteServerMode;

    private Tab activeTab = Tab.ONBOARDING;
    private final List<FieldLabel> labels = new ArrayList<>();
    private final List<Runnable> flushers = new ArrayList<>();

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
                                + (remoteServerMode ? " (Live Server Config)" : " Config")));
        this.parent = parent;
        this.workingCopy = workingCopy;
        this.onSave = onSave;
        this.remoteServerMode = remoteServerMode;
    }

    @Override
    protected void init() {
        this.labels.clear();
        this.flushers.clear();

        // Top tab bar
        int tabWidth = 90;
        int tabGap = 6;
        int totalTabWidth = Tab.values().length * tabWidth + (Tab.values().length - 1) * tabGap;
        int tabStartX = (this.width - totalTabWidth) / 2;
        int tabY = 26;

        for (int i = 0; i < Tab.values().length; i++) {
            Tab tab = Tab.values()[i];
            Button tabBtn =
                    Button.builder(
                                    Component.literal(tab.label)
                                            .withStyle(
                                                    tab == activeTab
                                                            ? ChatFormatting.GOLD
                                                            : ChatFormatting.WHITE),
                                    btn -> switchTab(tab))
                            .bounds(tabStartX + i * (tabWidth + tabGap), tabY, tabWidth, 20)
                            .build();
            tabBtn.active = tab != activeTab;
            this.addRenderableWidget(tabBtn);
        }

        int contentWidth = Math.min(this.width - 32, 380);
        int leftX = (this.width - contentWidth) / 2;
        int colGap = 10;
        int halfWidth = (contentWidth - colGap) / 2;
        int rightX = leftX + halfWidth + colGap;
        int y = 54;

        switch (activeTab) {
            case ONBOARDING -> buildOnboardingTab(leftX, rightX, contentWidth, halfWidth, y);
            case CHARACTER -> buildCharacterTab(leftX, rightX, contentWidth, halfWidth, y);
            case CHAT -> buildChatTab(leftX, rightX, contentWidth, halfWidth, y);
            case COMMANDS -> buildCommandsTab(leftX, rightX, contentWidth, halfWidth, y);
        }

        // Bottom action bar
        int footerY = this.height - 28;
        int btnW = 108;
        int totalFooterW = btnW * 3 + 12;
        int footerX = (this.width - totalFooterW) / 2;

        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Reset Defaults")
                                        .withStyle(ChatFormatting.YELLOW),
                                btn -> {
                                    RoleplayToolsConfig defaults = new RoleplayToolsConfig();
                                    copyIntoWorking(defaults);
                                    this.rebuildWidgets();
                                })
                        .bounds(footerX, footerY, btnW, 20)
                        .build());

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_CANCEL, btn -> this.onClose())
                        .bounds(footerX + btnW + 6, footerY, btnW, 20)
                        .build());

        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Save & Close").withStyle(ChatFormatting.GREEN),
                                btn -> {
                                    flushInputs();
                                    workingCopy.sanitize();
                                    onSave.accept(workingCopy);
                                    this.onClose();
                                })
                        .bounds(footerX + (btnW + 6) * 2, footerY, btnW, 20)
                        .build());
    }

    private void buildOnboardingTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.OnboardingConfig cfg = workingCopy.onboarding;

        addToggle(leftX, y, halfW, "Join Onboarding", () -> cfg.enabled, v -> cfg.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Prompt Until Named",
                () -> cfg.promptUntilCharacterNamed,
                v -> cfg.promptUntilCharacterNamed = v);
        y += 24;

        addToggle(
                leftX,
                y,
                halfW,
                "Show Command Guide",
                () -> cfg.showCommandGuide,
                v -> cfg.showCommandGuide = v);
        addTextField(
                rightX,
                y,
                halfW,
                "Server Name",
                cfg.serverName,
                128,
                val -> cfg.serverName = val);
        y += 32;

        int remaining = Math.max(88, this.height - 36 - y);
        int boxH = Math.max(40, (remaining - 26) / 2);

        addMultiLineField(
                leftX,
                y,
                fullW,
                boxH,
                "Server Lore (one paragraph per line, supports & color codes)",
                cfg.serverLore,
                lines -> cfg.serverLore = lines);
        y += boxH + 16;

        addMultiLineField(
                leftX,
                y,
                fullW,
                boxH,
                "Default Command Guide (one line per command)",
                cfg.commandGuideLines,
                lines -> cfg.commandGuideLines = lines);
    }

    private void buildCharacterTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.CharacterConfig cfg = workingCopy.character;

        addToggle(leftX, y, halfW, "Character Names", () -> cfg.enabled, v -> cfg.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Show in Chat",
                () -> cfg.showInChat,
                v -> cfg.showInChat = v);
        y += 24;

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
        y += 24;

        addToggle(
                leftX,
                y,
                halfW,
                "Allow Spaces",
                () -> cfg.allowSpacesInName,
                v -> cfg.allowSpacesInName = v);
        y += 32;

        int thirdW = (fullW - 16) / 3;
        addIntField(
                leftX,
                y,
                thirdW,
                "Min Name Length",
                cfg.minNameLength,
                v -> cfg.minNameLength = v);
        addIntField(
                leftX + thirdW + 8,
                y,
                thirdW,
                "Max Name Length",
                cfg.maxNameLength,
                v -> cfg.maxNameLength = v);
        addIntField(
                leftX + (thirdW + 8) * 2,
                y,
                thirdW,
                "Cooldown (sec)",
                cfg.nameChangeCooldownSeconds,
                v -> cfg.nameChangeCooldownSeconds = v);
    }

    private void buildChatTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.ChatConfig cfg = workingCopy.chat;

        addToggle(leftX, y, halfW, "Custom Chat", () -> cfg.enabled, v -> cfg.enabled = v);
        addToggle(
                rightX,
                y,
                halfW,
                "Enforce Local Chat",
                () -> cfg.enforceLocalChat,
                v -> cfg.enforceLocalChat = v);
        y += 24;

        addToggle(
                leftX,
                y,
                halfW,
                "'No One Heard' Notice",
                () -> cfg.showNoOneHeardNotice,
                v -> cfg.showNoOneHeardNotice = v);
        addDoubleField(
                rightX,
                y,
                halfW,
                "Local Radius (blocks)",
                cfg.localChatRadius,
                v -> cfg.localChatRadius = v);
        y += 34;

        addTextField(
                leftX,
                y,
                fullW,
                "Local Chat Format ({name}, {username}, {message})",
                cfg.localChatFormat,
                256,
                v -> cfg.localChatFormat = v);
        y += 34;

        addTextField(
                leftX,
                y,
                fullW,
                "Global Chat Format ({name}, {username}, {message})",
                cfg.globalChatFormat,
                256,
                v -> cfg.globalChatFormat = v);
    }

    private void buildCommandsTab(int leftX, int rightX, int fullW, int halfW, int y) {
        RoleplayToolsConfig.CommandsConfig cfg = workingCopy.commands;

        addToggle(
                leftX,
                y,
                halfW,
                "/character Command",
                () -> cfg.characterCommandEnabled,
                v -> cfg.characterCommandEnabled = v);
        addToggle(rightX, y, halfW, "/me Command", () -> cfg.meEnabled, v -> cfg.meEnabled = v);
        y += 24;

        addToggle(
                leftX,
                y,
                halfW,
                "/me Local Radius",
                () -> cfg.meUseLocalRadius,
                v -> cfg.meUseLocalRadius = v);
        addDoubleField(
                rightX,
                y,
                halfW,
                "/me Radius (blocks)",
                cfg.meRadius,
                v -> cfg.meRadius = v);
        y += 32;

        addTextField(
                leftX,
                y,
                fullW,
                "/me Format ({name}, {username}, {action})",
                cfg.meFormat,
                256,
                v -> cfg.meFormat = v);
        y += 32;

        addToggle(leftX, y, halfW, "/ooc Command", () -> cfg.oocEnabled, v -> cfg.oocEnabled = v);
        addToggle(
                rightX, y, halfW, "/ooc Is Global", () -> cfg.oocGlobal, v -> cfg.oocGlobal = v);
        y += 24;

        addDoubleField(
                leftX,
                y,
                halfW,
                "/ooc Local Radius",
                cfg.oocLocalRadius,
                v -> cfg.oocLocalRadius = v);
        y += 32;

        addTextField(
                leftX,
                y,
                fullW,
                "/ooc Format ({name}, {username}, {message})",
                cfg.oocFormat,
                256,
                v -> cfg.oocFormat = v);
    }

    private void switchTab(Tab next) {
        flushInputs();
        this.activeTab = next;
        this.rebuildWidgets();
    }

    private void flushInputs() {
        for (Runnable flusher : flushers) {
            flusher.run();
        }
    }

    private void copyIntoWorking(RoleplayToolsConfig source) {
        RoleplayToolsConfig clone = ConfigManager.fromJson(ConfigManager.toJson(source));
        workingCopy.onboarding = clone.onboarding;
        workingCopy.character = clone.character;
        workingCopy.chat = clone.chat;
        workingCopy.commands = clone.commands;
    }

    private void addToggle(
            int x,
            int y,
            int width,
            String label,
            Supplier<Boolean> getter,
            Consumer<Boolean> setter) {
        this.addRenderableWidget(
                Button.builder(
                                formatToggleLabel(label, getter.get()),
                                btn -> {
                                    boolean next = !getter.get();
                                    setter.accept(next);
                                    btn.setMessage(formatToggleLabel(label, next));
                                })
                        .bounds(x, y, width, 20)
                        .build());
    }

    private void addTextField(
            int x,
            int y,
            int width,
            String label,
            String initialValue,
            int maxLength,
            Consumer<String> consumer) {
        labels.add(new FieldLabel(label, x, y));
        EditBox box = new EditBox(this.font, x, y + 10, width, 18, Component.literal(label));
        box.setMaxLength(maxLength);
        box.setValue(initialValue == null ? "" : initialValue);
        box.setResponder(consumer);
        this.addRenderableWidget(box);
        flushers.add(() -> consumer.accept(box.getValue()));
    }

    private void addIntField(
            int x, int y, int width, String label, int initialValue, Consumer<Integer> consumer) {
        labels.add(new FieldLabel(label, x, y));
        EditBox box = new EditBox(this.font, x, y + 10, width, 18, Component.literal(label));
        box.setMaxLength(10);
        box.setValue(Integer.toString(initialValue));
        Runnable parse =
                () -> {
                    try {
                        consumer.accept(Integer.parseInt(box.getValue().trim()));
                    } catch (NumberFormatException ignored) {
                        // Keep previous valid value until user finishes typing
                    }
                };
        box.setResponder(text -> parse.run());
        this.addRenderableWidget(box);
        flushers.add(parse);
    }

    private void addDoubleField(
            int x,
            int y,
            int width,
            String label,
            double initialValue,
            Consumer<Double> consumer) {
        labels.add(new FieldLabel(label, x, y));
        EditBox box = new EditBox(this.font, x, y + 10, width, 18, Component.literal(label));
        box.setMaxLength(12);
        box.setValue(Double.toString(initialValue));
        Runnable parse =
                () -> {
                    try {
                        double val = Double.parseDouble(box.getValue().trim());
                        if (Double.isFinite(val) && val >= 1.0) {
                            consumer.accept(val);
                        }
                    } catch (NumberFormatException ignored) {
                        // Keep previous valid value until user finishes typing
                    }
                };
        box.setResponder(text -> parse.run());
        this.addRenderableWidget(box);
        flushers.add(parse);
    }

    private void addMultiLineField(
            int x,
            int y,
            int width,
            int height,
            String label,
            List<String> initialLines,
            Consumer<List<String>> consumer) {
        labels.add(new FieldLabel(label, x, y));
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
        this.addRenderableWidget(box);
        flushers.add(parse);
    }

    private static Component formatToggleLabel(String label, boolean enabled) {
        return Component.literal(label + ": ")
                .append(
                        Component.literal(enabled ? "ON" : "OFF")
                                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFF);

        for (FieldLabel label : labels) {
            graphics.drawString(this.font, label.text(), label.x(), label.y(), 0xCBD5E0, false);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
