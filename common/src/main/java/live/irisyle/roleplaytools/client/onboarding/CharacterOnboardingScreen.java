package live.irisyle.roleplaytools.client.onboarding;

import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.List;
import live.irisyle.roleplaytools.character.CharacterNameValidator;
import live.irisyle.roleplaytools.chat.ChatFormatter;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import live.irisyle.roleplaytools.network.ShowOnboardingPopupPayload;
import live.irisyle.roleplaytools.network.SubmitCharacterNamePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * Forced modal popup shown to players joining a multiplayer server until they choose a valid
 * character name.
 *
 * <p>Uses a responsive card layout with an anchored header, a scissored scrollable middle section
 * for server lore and default commands, and an anchored bottom name-entry bar so it remains
 * readable and uncluttered at every Minecraft GUI scale.
 */
public final class CharacterOnboardingScreen extends Screen {

    private record DisplayLine(FormattedCharSequence text, int color, boolean centered) {}

    private static final int LINE_HEIGHT = 11;

    private final ShowOnboardingPopupPayload data;
    private final Screen previewReturnScreen;
    private final List<DisplayLine> scrollLines = new ArrayList<>();

    private EditBox nameInput;
    private Button confirmButton;
    private String errorMessage;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelBottom;
    private int scrollTop;
    private int scrollBottom;
    private int scrollOffset;
    private int maxScroll;

    public CharacterOnboardingScreen(ShowOnboardingPopupPayload data) {
        this(data, null);
    }

    /** Creates an interactive preview of the onboarding popup that returns to {@code returnScreen}. */
    public CharacterOnboardingScreen(ShowOnboardingPopupPayload data, Screen returnScreen) {
        super(Component.literal("Welcome to " + data.serverName()));
        this.data = data;
        this.previewReturnScreen = returnScreen;
        this.errorMessage = data.errorMessage() == null ? "" : data.errorMessage();
    }

    private boolean isPreviewMode() {
        return this.previewReturnScreen != null;
    }

    @Override
    protected void init() {
        int marginX = Math.max(8, Math.min(20, this.width / 24));
        int marginY = Math.max(8, Math.min(18, this.height / 18));

        this.panelWidth = Math.min(this.width - marginX * 2, 440);
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = marginY;
        this.panelBottom = this.height - marginY;

        int innerPad = 12;
        int innerWidth = this.panelWidth - innerPad * 2;

        // Anchored footer: prompt text + input box + error line + Confirm/Disconnect buttons
        int buttonsY = this.panelBottom - 28;
        int errorLineHeight = 12;
        int inputY = buttonsY - 24 - errorLineHeight;
        int footerDividerY = inputY - 24;

        this.scrollTop = this.panelTop + 28;
        this.scrollBottom = Math.max(this.scrollTop + 24, footerDividerY - 4);

        rebuildScrollLines(innerWidth - 10);

        String previousText = this.nameInput != null ? this.nameInput.getValue() : "";
        int inputWidth = Math.min(innerWidth, 280);
        int inputX = (this.width - inputWidth) / 2;

        this.nameInput =
                new EditBox(
                        this.font,
                        inputX,
                        inputY,
                        inputWidth,
                        18,
                        Component.literal("Character Name"));
        this.nameInput.setMaxLength(Math.max(1, data.maxNameLength()));
        this.nameInput.setHint(
                Component.literal("Enter your character name...")
                        .withStyle(ChatFormatting.DARK_GRAY));
        this.nameInput.setValue(previousText);
        this.nameInput.setResponder(text -> this.errorMessage = "");
        this.addRenderableWidget(this.nameInput);
        this.setInitialFocus(this.nameInput);

        int gap = 6;
        int disconnectW = Math.min(82, (innerWidth - gap) / 3);
        int confirmW = Math.min(190, innerWidth - disconnectW - gap);
        int rowTotalW = disconnectW + gap + confirmW;
        int rowStartX = (this.width - rowTotalW) / 2;

        this.addRenderableWidget(
                Button.builder(
                                isPreviewMode()
                                        ? Component.literal("Close Preview")
                                                .withStyle(ChatFormatting.YELLOW)
                                        : Component.literal("Disconnect")
                                                .withStyle(ChatFormatting.RED),
                                button -> {
                                    if (isPreviewMode()) {
                                        this.onClose();
                                    } else {
                                        disconnectFromServer();
                                    }
                                })
                        .bounds(rowStartX, buttonsY, disconnectW, 20)
                        .build());

        this.confirmButton =
                this.addRenderableWidget(
                        Button.builder(
                                        Component.literal(
                                                        isPreviewMode()
                                                                ? "Test Name"
                                                                : "Confirm Name")
                                                .withStyle(ChatFormatting.GREEN),
                                        button -> submitName())
                                .bounds(rowStartX + disconnectW + gap, buttonsY, confirmW, 20)
                                .build());
    }

    private void rebuildScrollLines(int wrapWidth) {
        this.scrollLines.clear();
        int safeWidth = Math.max(120, wrapWidth);

        // Server lore paragraphs
        for (String loreLine : data.serverLore()) {
            Component parsed = ChatFormatter.parseStyledText(loreLine);
            for (FormattedCharSequence wrapped : this.font.split(parsed, safeWidth)) {
                this.scrollLines.add(new DisplayLine(wrapped, 0xE2E8F0, true));
            }
            this.scrollLines.add(new DisplayLine(FormattedCharSequence.EMPTY, 0xFFFFFF, true));
        }

        // Default command guide
        if (data.showCommandGuide() && !data.commandGuideLines().isEmpty()) {
            Component header =
                    Component.literal("Default Roleplay Commands")
                            .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);
            this.scrollLines.add(new DisplayLine(header.getVisualOrderText(), 0xFFFFFF, true));

            for (String guideLine : data.commandGuideLines()) {
                Component parsed = ChatFormatter.parseStyledText(guideLine);
                for (FormattedCharSequence wrapped : this.font.split(parsed, safeWidth)) {
                    this.scrollLines.add(new DisplayLine(wrapped, 0xCBD5E0, false));
                }
            }
        }

        int contentHeight = this.scrollLines.size() * LINE_HEIGHT + 6;
        int viewportHeight = Math.max(1, this.scrollBottom - this.scrollTop);
        this.maxScroll = Math.max(0, contentHeight - viewportHeight);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, this.maxScroll);
    }

    private void submitName() {
        String raw = this.nameInput.getValue();
        RoleplayToolsConfig.CharacterConfig clientRules = new RoleplayToolsConfig.CharacterConfig();
        clientRules.minNameLength = data.minNameLength();
        clientRules.maxNameLength = data.maxNameLength();
        clientRules.allowSpacesInName = data.allowSpacesInName();

        CharacterNameValidator.ValidationResult result =
                CharacterNameValidator.validate(raw, clientRules);
        if (!result.valid()) {
            this.errorMessage = result.errorMessage();
            return;
        }

        if (isPreviewMode()) {
            this.errorMessage = "";
            this.onClose();
            return;
        }

        this.confirmButton.active = false;
        NetworkManager.sendToServer(new SubmitCharacterNamePayload(result.normalizedName()));
    }

    private void disconnectFromServer() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.disconnect();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.maxScroll > 0) {
            this.scrollOffset = Mth.clamp(this.scrollOffset - (int) (scrollY * 14), 0, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            submitName();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        // Forced popup on live servers; Esc closes when previewing from the config menu.
        return isPreviewMode();
    }

    @Override
    public void onClose() {
        if (isPreviewMode() && this.minecraft != null) {
            this.minecraft.setScreen(this.previewReturnScreen);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        // Crisp card container on top of the blurred world backdrop.
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelBottom, 0xE012141A);
        graphics.renderOutline(panelLeft, panelTop, panelWidth, panelBottom - panelTop, 0xFF4A5568);

        // Subtle dividers separating header, scrollable body, and anchored footer.
        graphics.fill(panelLeft + 10, scrollTop - 3, panelLeft + panelWidth - 10, scrollTop - 2, 0x664A5568);
        graphics.fill(panelLeft + 10, scrollBottom + 2, panelLeft + panelWidth - 10, scrollBottom + 3, 0x664A5568);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        // Fixed header
        graphics.drawCenteredString(
                this.font,
                Component.literal("Welcome to " + data.serverName() + "!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                this.width / 2,
                panelTop + 9,
                0xFFFFFF);

        // Scissored scrollable lore & default commands body
        graphics.enableScissor(panelLeft + 10, scrollTop, panelLeft + panelWidth - 10, scrollBottom);
        int y = scrollTop + 4 - scrollOffset;
        for (DisplayLine line : scrollLines) {
            if (y + LINE_HEIGHT >= scrollTop && y <= scrollBottom) {
                if (line.centered()) {
                    graphics.drawCenteredString(this.font, line.text(), this.width / 2, y, line.color());
                } else {
                    graphics.drawString(
                            this.font, line.text(), panelLeft + 14, y, line.color(), false);
                }
            }
            y += LINE_HEIGHT;
        }
        graphics.disableScissor();

        // Scrollbar indicator when content overflows at high GUI scales
        if (maxScroll > 0) {
            int barX = panelLeft + panelWidth - 8;
            int trackHeight = scrollBottom - scrollTop;
            int thumbHeight = Math.max(16, (trackHeight * trackHeight) / (trackHeight + maxScroll));
            int thumbY =
                    scrollTop
                            + (int)
                                    (((double) scrollOffset / maxScroll)
                                            * (trackHeight - thumbHeight));
            graphics.fill(barX, scrollTop, barX + 3, scrollBottom, 0x44FFFFFF);
            graphics.fill(barX, thumbY, barX + 3, thumbY + thumbHeight, 0xCCCBD5E0);
        }

        // Anchored character name prompt directly above the EditBox
        int promptY = this.nameInput.getY() - 21;
        graphics.drawCenteredString(
                this.font,
                Component.literal("Choose Your Character Name")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                this.width / 2,
                promptY,
                0xFFFFFF);
        graphics.drawCenteredString(
                this.font,
                Component.literal("Shown in chat and above your head.")
                        .withStyle(ChatFormatting.GRAY),
                this.width / 2,
                promptY + 10,
                0xCCCCCC);

        // Validation error directly under the EditBox
        if (this.errorMessage != null && !this.errorMessage.isBlank()) {
            graphics.drawCenteredString(
                    this.font,
                    Component.literal(this.errorMessage).withStyle(ChatFormatting.RED),
                    this.width / 2,
                    this.nameInput.getY() + 21,
                    0xFF5555);
        }
    }
}
