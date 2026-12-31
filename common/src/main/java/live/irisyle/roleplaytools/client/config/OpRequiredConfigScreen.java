package live.irisyle.roleplaytools.client.config;

import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Clean access-denied screen shown when a non-OP player opens the mod's Config button while
 * connected to a multiplayer server.
 */
public final class OpRequiredConfigScreen extends Screen {

    private final Screen parent;
    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;

    public OpRequiredConfigScreen(Screen parent) {
        super(Component.literal(RoleplayToolsConstants.MOD_NAME + " Config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.panelWidth = Math.min(this.width - 24, 340);
        this.panelHeight = Math.min(this.height - 24, 150);
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = (this.height - this.panelHeight) / 2;

        int btnW = Math.min(120, this.panelWidth - 32);
        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_BACK, btn -> this.onClose())
                        .bounds(
                                (this.width - btnW) / 2,
                                this.panelTop + this.panelHeight - 30,
                                btnW,
                                20)
                        .build());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(
                panelLeft,
                panelTop,
                panelLeft + panelWidth,
                panelTop + panelHeight,
                0xE612141A);
        graphics.renderOutline(panelLeft, panelTop, panelWidth, panelHeight, 0xFF9B2C2C);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int y = panelTop + 18;
        graphics.drawCenteredString(
                this.font,
                Component.literal("Server Operator (/op) Required")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                this.width / 2,
                y,
                0xFFFFFF);
        y += 22;

        Component message =
                Component.literal(
                                "Only server operators (/op) can configure "
                                        + RoleplayToolsConstants.MOD_NAME
                                        + " while connected to a multiplayer server.")
                        .withStyle(ChatFormatting.GRAY);
        for (FormattedCharSequence line : this.font.split(message, panelWidth - 28)) {
            graphics.drawCenteredString(this.font, line, this.width / 2, y, 0xCBD5E0);
            y += 11;
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
