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
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Complete 4-tab in-game configuration editor for Jemma's Roleplay Tools.
 *
 * <p>Uses a responsive card layout with scissored vertical scrolling so every toggle, text field,
 * number field, and multi-line lore/command editor stays readable and accessible at every Minecraft
 * GUI scale (1x through 4x/Auto).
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

    private record FieldLabel(String text, int x, int baseY) {}

    private record ScrollEntry(AbstractWidget widget, int baseY) {}

    private final Screen parent;
    private final RoleplayToolsConfig workingCopy;
    private final Consumer<RoleplayToolsConfig> onSave;

    private Tab activeTab = Tab.ONBOARDING;
    private final List<FieldLabel> labels = new ArrayList<>();
    private final List<ScrollEntry> scrollEntries = new ArrayList<>();
    private final List<Runnable> flushers = new ArrayList<>();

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
                                + (remoteServerMode ? " (Live Server)" : " Config")));
        this.parent = parent;
        this.workingCopy = workingCopy;
        this.onSave = onSave;
    }

    @Override
    protected void init() {
        this.labels.clear();
        this.scrollEntries.clear();
        this.flushers.clear();

        int marginX = Math.max(8, Math.min(20, this.width / 24));
        int marginY = Math.max(6, Math.min(14, this.height / 24));

        this.panelWidth = Math.min(this.width - marginX * 2, 430);
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = marginY;
        this.panelBottom = this.height - marginY;

        int innerPad = 12;
        int contentWidth = this.panelWidth - innerPad * 2;
        int leftX = this.panelLeft + innerPad;

        // Responsive 4-tab bar that always fits even at 320px width
        int tabGap = 4;
        int tabWidth = (contentWidth - tabGap * (Tab.values().length - 1)) / Tab.values().length;
        int tabY = this.panelTop + 22;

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
                            .bounds(leftX + i * (tabWidth + tabGap), tabY, tabWidth, 20)
                            .build();
            tabBtn.active = tab != activeTab;
            this.addRenderableWidget(tabBtn);
        }

        this.viewportTop = tabY + 25;
        this.viewportBottom = this.panelBottom - 30;

        int colGap = 8;
        int fieldAreaW = contentWidth - 8; // Reserve 8px on right for scrollbar
        int halfWidth = (fieldAreaW - colGap) / 2;
        int rightX = leftX + halfWidth + colGap;
        int y = this.viewportTop + 4;

        int endY =
                switch (activeTab) {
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
        int footerY = this.panelBottom - 25;
        int footerGap = 6;
        int btnW = Math.min(112, (contentWidth - footerGap * 2) / 3);
        int totalFooterW = btnW * 3 + footerGap * 2;
        int footerX = (this.width - totalFooterW) / 2;

        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Defaults").withStyle(ChatFormatting.YELLOW),
                                btn -> {
                                    copyIntoWorking(new RoleplayToolsConfig());
                                    this.scrollOffset = 0;
                                    this.rebuildWidgets();
                                })
                        .bounds(footerX, footerY, btnW, 20)
                        .build());

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_CANCEL, btn -> this.onClose())
                        .bounds(footerX + btnW + footerGap, footerY, btnW, 20)
                        .build());

        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Save").withStyle(ChatFormatting.GREEN),
                                btn -> {
                                    flushInputs();
                                    workingCopy.sanitize();
                                    onSave.accept(workingCopy);
                                    this.onClose();
                                })
                        .bounds(footerX + (btnW + footerGap) * 2, footerY, btnW, 20)
                        .build());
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
        y += 24;

        addToggle(
                leftX,
                y,
                halfW,
                "Command Guide",
                () -> cfg.showCommandGuide,
                v -> cfg.showCommandGuide = v);
        y += 26;

        addTextField(
                leftX,
                y,
                fullW,
                "Server Name",
                cfg.serverName,
                128,
                val -> cfg.serverName = val);
        y += 34;

        addMultiLineField(
                leftX,
                y,
                fullW,
                54,
                "Server Lore (one paragraph per line, supports & codes)",
                cfg.serverLore,
                lines -> cfg.serverLore = lines);
        y += 70;

        addMultiLineField(
                leftX,
                y,
                fullW,
                54,
                "Default Command Guide (one line per command)",
                cfg.commandGuideLines,
                lines -> cfg.commandGuideLines = lines);
        return y + 68;
    }

    private int buildCharacterTab(int leftX, int rightX, int fullW, int halfW, int y) {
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
        y += 28;

        int thirdW = (fullW - 12) / 3;
        addIntField(
                leftX,
                y,
                thirdW,
                "Min Length",
                cfg.minNameLength,
                v -> cfg.minNameLength = v);
        addIntField(
                leftX + thirdW + 6,
                y,
                thirdW,
                "Max Length",
                cfg.maxNameLength,
                v -> cfg.maxNameLength = v);
        addIntField(
                leftX + (thirdW + 6) * 2,
                y,
                thirdW,
                "Cooldown (s)",
                cfg.nameChangeCooldownSeconds,
                v -> cfg.nameChangeCooldownSeconds = v);
        return y + 34;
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
        y += 24;

        addToggle(
                leftX,
                y,
                halfW,
                "'No One Heard'",
                () -> cfg.showNoOneHeardNotice,
                v -> cfg.showNoOneHeardNotice = v);
        y += 26;

        addDoubleField(
                leftX,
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
        return y + 34;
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
        y += 24;

        addToggle(
                leftX,
                y,
                halfW,
                "/me Local Radius",
                () -> cfg.meUseLocalRadius,
                v -> cfg.meUseLocalRadius = v);
        y += 26;

        addDoubleField(
                leftX,
                y,
                halfW,
                "/me Radius (blocks)",
                cfg.meRadius,
                v -> cfg.meRadius = v);
        y += 34;

        addTextField(
                leftX,
                y,
                fullW,
                "/me Format ({name}, {username}, {action})",
                cfg.meFormat,
                256,
                v -> cfg.meFormat = v);
        y += 34;

        addToggle(leftX, y, halfW, "/ooc Cmd", () -> cfg.oocEnabled, v -> cfg.oocEnabled = v);
        addToggle(
                rightX, y, halfW, "/ooc Global", () -> cfg.oocGlobal, v -> cfg.oocGlobal = v);
        y += 26;

        addDoubleField(
                leftX,
                y,
                halfW,
                "/ooc Local Radius (blocks)",
                cfg.oocLocalRadius,
                v -> cfg.oocLocalRadius = v);
        y += 34;

        addTextField(
                leftX,
                y,
                fullW,
                "/ooc Format ({name}, {username}, {message})",
                cfg.oocFormat,
                256,
                v -> cfg.oocFormat = v);
        return y + 34;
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
            boolean visible =
                    positionedY + entry.widget().getHeight() > viewportTop
                            && positionedY < viewportBottom;
            entry.widget().visible = visible;
        }
    }

    private void copyIntoWorking(RoleplayToolsConfig source) {
        RoleplayToolsConfig clone = ConfigManager.fromJson(ConfigManager.toJson(source));
        workingCopy.onboarding = clone.onboarding;
        workingCopy.character = clone.character;
        workingCopy.chat = clone.chat;
        workingCopy.commands = clone.commands;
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
        labels.add(new FieldLabel(label, x, y));
        EditBox box = new EditBox(this.font, x, y + 10, width, 18, Component.literal(label));
        box.setMaxLength(maxLength);
        box.setValue(initialValue == null ? "" : initialValue);
        box.setResponder(consumer);
        addScrollableWidget(box, y + 10);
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
        addScrollableWidget(box, y + 10);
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
        addScrollableWidget(box, y + 10);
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
        addScrollableWidget(box, y + 10);
        flushers.add(parse);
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
            // Let a focused MultiLineEditBox handle scrolling if hovered directly.
            for (ScrollEntry entry : scrollEntries) {
                if (entry.widget() instanceof MultiLineEditBox && entry.widget().isMouseOver(mouseX, mouseY)) {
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

        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelBottom, 0xE012141A);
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

        // Title
        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelTop + 8, 0xFFFFFF);

        // Scissored scrollable form fields & labels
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
        graphics.disableScissor();

        // Scrollbar indicator when fields overflow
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
