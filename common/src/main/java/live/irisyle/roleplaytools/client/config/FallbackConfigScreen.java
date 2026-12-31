package live.irisyle.roleplaytools.client.config;

import java.util.function.Consumer;
import java.util.function.Supplier;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Built-in vanilla configuration screen used when Cloth Config is not installed.
 *
 * <p>Provides quick feature toggles and reload/save controls so every config menu mod (Mod Menu,
 * NeoForge Mods, Configured, Catalogue) works cleanly out of the box with zero required UI
 * dependencies.
 */
public final class FallbackConfigScreen extends Screen {

    private final Screen parent;

    public FallbackConfigScreen(Screen parent) {
        super(Component.literal(RoleplayToolsConstants.MOD_NAME + " Configuration"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        RoleplayToolsConfig config = ConfigManager.get();

        int columnLeft = this.width / 2 - 155;
        int columnRight = this.width / 2 + 5;
        int buttonWidth = 150;
        int buttonHeight = 20;
        int startY = 48;
        int rowSpacing = 24;

        addToggle(
                columnLeft,
                startY,
                buttonWidth,
                buttonHeight,
                "Join Onboarding",
                () -> config.onboarding.enabled,
                val -> config.onboarding.enabled = val);
        addToggle(
                columnRight,
                startY,
                buttonWidth,
                buttonHeight,
                "Command Guide",
                () -> config.onboarding.showCommandGuide,
                val -> config.onboarding.showCommandGuide = val);

        addToggle(
                columnLeft,
                startY + rowSpacing,
                buttonWidth,
                buttonHeight,
                "Character Names",
                () -> config.character.enabled,
                val -> config.character.enabled = val);
        addToggle(
                columnRight,
                startY + rowSpacing,
                buttonWidth,
                buttonHeight,
                "Overhead Nameplate",
                () -> config.character.showAboveHead,
                val -> config.character.showAboveHead = val);

        addToggle(
                columnLeft,
                startY + rowSpacing * 2,
                buttonWidth,
                buttonHeight,
                "Custom Chat",
                () -> config.chat.enabled,
                val -> config.chat.enabled = val);
        addToggle(
                columnRight,
                startY + rowSpacing * 2,
                buttonWidth,
                buttonHeight,
                "Enforce Local Chat",
                () -> config.chat.enforceLocalChat,
                val -> config.chat.enforceLocalChat = val);

        addToggle(
                columnLeft,
                startY + rowSpacing * 3,
                buttonWidth,
                buttonHeight,
                "/me Command",
                () -> config.commands.meEnabled,
                val -> config.commands.meEnabled = val);
        addToggle(
                columnRight,
                startY + rowSpacing * 3,
                buttonWidth,
                buttonHeight,
                "/ooc Command",
                () -> config.commands.oocEnabled,
                val -> config.commands.oocEnabled = val);

        int footerY = this.height - 32;
        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Reload from Disk"),
                                button -> {
                                    ConfigManager.reload();
                                    this.rebuildWidgets();
                                })
                        .bounds(columnLeft, footerY, buttonWidth, buttonHeight)
                        .build());

        this.addRenderableWidget(
                Button.builder(
                                CommonComponents.GUI_DONE,
                                button -> {
                                    ConfigManager.save();
                                    this.onClose();
                                })
                        .bounds(columnRight, footerY, buttonWidth, buttonHeight)
                        .build());
    }

    private void addToggle(
            int x,
            int y,
            int width,
            int height,
            String label,
            Supplier<Boolean> getter,
            Consumer<Boolean> setter) {
        this.addRenderableWidget(
                Button.builder(
                                formatToggleLabel(label, getter.get()),
                                button -> {
                                    boolean next = !getter.get();
                                    setter.accept(next);
                                    button.setMessage(formatToggleLabel(label, next));
                                })
                        .bounds(x, y, width, height)
                        .build());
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
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        graphics.drawCenteredString(
                this.font,
                Component.literal(
                                "Install Cloth Config for full lore & format editing, or edit config/"
                                        + ConfigManager.FILE_NAME)
                        .withStyle(ChatFormatting.GRAY),
                this.width / 2,
                this.height - 52,
                0xAAAAAA);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
