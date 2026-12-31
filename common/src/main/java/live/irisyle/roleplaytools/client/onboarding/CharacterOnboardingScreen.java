package live.irisyle.roleplaytools.client.onboarding;

import dev.architectury.networking.NetworkManager;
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
import org.lwjgl.glfw.GLFW;

/**
 * Forced modal popup shown to players joining a multiplayer server until they choose a valid
 * character name.
 *
 * <p>Displays the configured server lore, informs the player that their character name will appear
 * in chat and above their head, and lists the default roleplay commands ({@code /me}, {@code /ooc},
 * {@code /character name}).
 */
public final class CharacterOnboardingScreen extends Screen {

    private final ShowOnboardingPopupPayload data;
    private EditBox nameInput;
    private Button confirmButton;
    private String errorMessage;

    public CharacterOnboardingScreen(ShowOnboardingPopupPayload data) {
        super(Component.literal("Welcome to " + data.serverName()));
        this.data = data;
        this.errorMessage = data.errorMessage() == null ? "" : data.errorMessage();
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(this.width - 28, 420);
        int panelLeft = (this.width - panelWidth) / 2;
        int inputWidth = Math.min(panelWidth - 32, 260);
        int inputX = (this.width - inputWidth) / 2;

        // Place the input near the lower-middle of the screen so lore has comfortable room above.
        int inputY = Math.max(130, this.height / 2 + 12);

        String previousText = this.nameInput != null ? this.nameInput.getValue() : "";
        this.nameInput =
                new EditBox(
                        this.font,
                        inputX,
                        inputY,
                        inputWidth,
                        20,
                        Component.literal("Character Name"));
        this.nameInput.setMaxLength(Math.max(1, data.maxNameLength()));
        this.nameInput.setHint(
                Component.literal("Enter your character name...").withStyle(ChatFormatting.DARK_GRAY));
        this.nameInput.setValue(previousText);
        this.nameInput.setResponder(text -> this.errorMessage = "");
        this.addRenderableWidget(this.nameInput);
        this.setInitialFocus(this.nameInput);

        this.confirmButton =
                this.addRenderableWidget(
                        Button.builder(
                                        Component.literal("Confirm Character Name")
                                                .withStyle(ChatFormatting.GREEN),
                                        button -> submitName())
                                .bounds(inputX, inputY + 28, inputWidth, 20)
                                .build());

        // Allow players to cleanly disconnect if they prefer not to finish onboarding.
        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Disconnect").withStyle(ChatFormatting.RED),
                                button -> disconnectFromServer())
                        .bounds(panelLeft + 10, this.height - 30, 90, 20)
                        .build());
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

        this.confirmButton.active = false;
        NetworkManager.sendToServer(new SubmitCharacterNamePayload(result.normalizedName()));
    }

    private void disconnectFromServer() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.disconnect();
        }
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
        // Forced popup: players must choose a character name or disconnect.
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        int panelWidth = Math.min(this.width - 28, 420);
        int panelLeft = (this.width - panelWidth) / 2;
        int panelTop = 18;
        int panelBottom = this.height - 36;

        // Draw crisp card container on top of the blurred world backdrop.
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelBottom, 0xDD12141A);
        graphics.renderOutline(panelLeft, panelTop, panelWidth, panelBottom - panelTop, 0xFF4A5568);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int panelWidth = Math.min(this.width - 28, 420);
        int panelLeft = (this.width - panelWidth) / 2;
        int panelTop = 18;
        int panelBottom = this.height - 36;
        int textWidth = panelWidth - 28;
        int cursorY = panelTop + 12;

        // Header
        graphics.drawCenteredString(
                this.font,
                Component.literal("Welcome to " + data.serverName() + "!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                this.width / 2,
                cursorY,
                0xFFFFFF);
        cursorY += 18;

        // Server Lore
        int loreMaxY = this.nameInput.getY() - 34;
        for (String loreLine : data.serverLore()) {
            if (cursorY >= loreMaxY) {
                break;
            }
            Component parsed = ChatFormatter.parseStyledText(loreLine);
            List<FormattedCharSequence> wrapped = this.font.split(parsed, textWidth);
            for (FormattedCharSequence line : wrapped) {
                if (cursorY >= loreMaxY) {
                    break;
                }
                graphics.drawCenteredString(this.font, line, this.width / 2, cursorY, 0xE2E8F0);
                cursorY += 10;
            }
            cursorY += 4;
        }

        // Character name explanation right above the input field
        int promptY = this.nameInput.getY() - 26;
        graphics.drawCenteredString(
                this.font,
                Component.literal("Choose Your Character Name")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                this.width / 2,
                promptY,
                0xFFFFFF);
        graphics.drawCenteredString(
                this.font,
                Component.literal(
                                "This is how you will show up in chat and above your head.")
                        .withStyle(ChatFormatting.GRAY),
                this.width / 2,
                promptY + 12,
                0xCCCCCC);

        // Validation error (if any)
        int guideStartY = this.confirmButton.getY() + 26;
        if (this.errorMessage != null && !this.errorMessage.isBlank()) {
            graphics.drawCenteredString(
                    this.font,
                    Component.literal(this.errorMessage).withStyle(ChatFormatting.RED),
                    this.width / 2,
                    guideStartY,
                    0xFF5555);
            guideStartY += 14;
        }

        // Default Command Guide below the confirm button
        if (data.showCommandGuide() && !data.commandGuideLines().isEmpty()) {
            int guideY = guideStartY + 4;
            if (guideY + 12 < panelBottom - 8) {
                graphics.drawCenteredString(
                        this.font,
                        Component.literal("Default Commands")
                                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                        this.width / 2,
                        guideY,
                        0xFFFFFF);
                guideY += 12;

                for (String guideLine : data.commandGuideLines()) {
                    if (guideY >= panelBottom - 10) {
                        break;
                    }
                    Component parsed = ChatFormatter.parseStyledText(guideLine);
                    for (FormattedCharSequence wrapped : this.font.split(parsed, textWidth)) {
                        if (guideY >= panelBottom - 10) {
                            break;
                        }
                        graphics.drawString(
                                this.font, wrapped, panelLeft + 14, guideY, 0xCBD5E0, false);
                        guideY += 10;
                    }
                }
            }
        }
    }
}
