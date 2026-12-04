package net.minecraft.client.gui;

import java.io.IOException;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.EnumDifficulty;

public class GuiOptions extends GuiScreen implements GuiYesNoCallback
{
    /**
     * 26.3 options layout: a 61 pixel header holds the title at y 12 and the field of view row at y 29; the grid of
     * 150 wide buttons, 8 apart across and 4 down, starts 30 pixels under the header unless the screen is too
     * short; Done sits in the middle of a 33 pixel footer.
     */
    private static final int HEADER_HEIGHT = 61;
    private static final int TITLE_TOP = 12;
    private static final int HEADER_ROW_TOP = 29;
    private static final int GRID_MARGIN_TOP = 30;
    private static final int FOOTER_HEIGHT = 33;
    private static final int BUTTON_BACKGROUND_PICTURE = 111;
    /** The 26.3 grid in its order, less Accessibility and Credits, which 1.8.9 lacks; Snooper takes Telemetry's place. */
    private static final GridButton[] GRID_BUTTONS =
    {
        new GridButton(110, "options.skinCustomisation"),
        new GridButton(106, "options.sounds"),
        new GridButton(101, "options.video"),
        new GridButton(100, "options.controls"),
        new GridButton(102, "options.language"),
        new GridButton(103, "options.chat.title"),
        new GridButton(105, "options.resourcepack"),
        new GridButton(104, "options.snooper.view"),
        new GridButton(BUTTON_BACKGROUND_PICTURE, "options.backgroundPicture", "Background Picture...")
    };
    private final GuiScreen lastScreen;
    private final GameSettings game_settings_1;
    private GuiButton difficultyButton;
    private GuiLockIconButton lockButton;
    protected String title = "Options";

    public GuiOptions(GuiScreen parentScreen, GameSettings gameSettingsObj)
    {
        this.lastScreen = parentScreen;
        this.game_settings_1 = gameSettingsObj;
    }

    /**
     * Lay the buttons out as 26.3 does. In a world the header row pairs the field of view with the difficulty;
     * out of one the field of view stands alone in the middle, since 1.8.9 has no online options to pair it with.
     */
    @Override
    public void initGui()
    {
        this.title = I18n.format("options.title");
        boolean hasDifficulty = this.mc.theWorld != null;
        int fieldOfViewLeft = hasDifficulty ? this.width / 2 - 154 : this.width / 2 - 75;
        this.buttonList.add(new GuiOptionSlider(GameSettings.Options.FOV.returnEnumOrdinal(), fieldOfViewLeft, HEADER_ROW_TOP, GameSettings.Options.FOV));

        if (hasDifficulty)
        {
            EnumDifficulty difficulty = this.mc.theWorld.getDifficulty();
            this.difficultyButton = new GuiButton(108, this.width / 2 + 4, HEADER_ROW_TOP, 150, 20, this.getDifficultyText(difficulty));
            this.buttonList.add(this.difficultyButton);

            if (this.mc.isSingleplayer() && !this.mc.theWorld.getWorldInfo().isHardcoreModeEnabled())
            {
                this.difficultyButton.setWidth(this.difficultyButton.getButtonWidth() - 20);
                this.lockButton = new GuiLockIconButton(
                    109, this.difficultyButton.xPosition + this.difficultyButton.getButtonWidth(), this.difficultyButton.yPosition
                );
                this.buttonList.add(this.lockButton);
                this.lockButton.setLocked(this.mc.theWorld.getWorldInfo().isDifficultyLocked());
                this.lockButton.enabled = !this.lockButton.isLocked();
                this.difficultyButton.enabled = !this.lockButton.isLocked();
            }
            else
            {
                this.difficultyButton.enabled = false;
            }
        }

        int gridHeight = (GRID_BUTTONS.length + 1) / 2 * 24;
        int gridTop = Math.min(HEADER_HEIGHT + GRID_MARGIN_TOP, this.height - FOOTER_HEIGHT - gridHeight);

        for (int index = 0; index < GRID_BUTTONS.length; index++)
        {
            GridButton button = GRID_BUTTONS[index];
            boolean isCenteredLast = GRID_BUTTONS.length % 2 == 1 && index == GRID_BUTTONS.length - 1;
            int left = isCenteredLast ? this.width / 2 - 75 : this.width / 2 - 154 + index % 2 * 158;
            this.buttonList.add(new GuiButton(button.id(), left, gridTop + index / 2 * 24, 150, 20, button.label()));
        }

        this.buttonList.add(new GuiButton(200, this.width / 2 - 100, this.height - FOOTER_HEIGHT + 6, I18n.format("gui.done")));
    }

    public String getDifficultyText(EnumDifficulty difficulty)
    {
        IChatComponent chatComponent = new ChatComponentText("");
        chatComponent.appendSibling(new ChatComponentTranslation("options.difficulty"));
        chatComponent.appendText(": ");
        chatComponent.appendSibling(new ChatComponentTranslation(difficulty.getDifficultyResourceKey()));
        return chatComponent.getFormattedText();
    }

    @Override
    public void confirmClicked(boolean result, int id)
    {
        this.mc.displayGuiScreen(this);

        if (id == 109 && result && this.mc.theWorld != null)
        {
            this.mc.theWorld.getWorldInfo().setDifficultyLocked(true);
            this.lockButton.setLocked(true);
            this.lockButton.enabled = false;
            this.difficultyButton.enabled = false;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.enabled)
        {
            if (button.id == 108)
            {
                this.mc
                .theWorld
                .getWorldInfo()
                .setDifficulty(EnumDifficulty.getDifficultyEnum(this.mc.theWorld.getDifficulty().getDifficultyId() + 1));
                this.difficultyButton.displayString = this.getDifficultyText(this.mc.theWorld.getDifficulty());
            }

            if (button.id == 109)
            {
                this.mc
                .displayGuiScreen(
                    new GuiYesNo(
                        this,
                        new ChatComponentTranslation("difficulty.lock.title").getFormattedText(),
                        new ChatComponentTranslation(
                            "difficulty.lock.question",
                            new ChatComponentTranslation(this.mc.theWorld.getWorldInfo().getDifficulty().getDifficultyResourceKey())
                        )
                        .getFormattedText(),
                        109
                    )
                );
            }

            if (button.id == 110)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiCustomizeSkin(this));
            }

            if (button.id == 101)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiVideoSettings(this, this.game_settings_1));
            }

            if (button.id == 100)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiControls(this, this.game_settings_1));
            }

            if (button.id == 102)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiLanguage(this, this.game_settings_1, this.mc.getLanguageManager()));
            }

            if (button.id == 103)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new ScreenChatOptions(this, this.game_settings_1));
            }

            if (button.id == 104)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiSnooper(this, this.game_settings_1));
            }

            if (button.id == 200)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(this.lastScreen);
            }

            if (button.id == 105)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiScreenResourcePacks(this));
            }

            if (button.id == 106)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiScreenOptionsSounds(this, this.game_settings_1));
            }

            if (button.id == BUTTON_BACKGROUND_PICTURE)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiBackgroundPicture(this));
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj, this.title, this.width / 2, TITLE_TOP, 16777215);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /**
     * One button of the options grid.
     *
     * Parameters:
     *     Mandatory:
     *         - id (int): The button id actionPerformed acts on.
     *         - translationKey (String): The language key of its label.
     *         - fallbackLabel (String): Label shown when the active language file lacks translationKey, or null.
     */
    private record GridButton(int id, String translationKey, String fallbackLabel)
    {
        private GridButton(int id, String translationKey)
        {
            this(id, translationKey, null);
        }

        /**
         * Localized label for this button, falling back to fallbackLabel when translationKey is missing.
         *
         * Returns:
         *     String: The text shown on the button.
         */
        private String label()
        {
            String translated = I18n.format(this.translationKey);
            return this.fallbackLabel != null && translated.equals(this.translationKey) ? this.fallbackLabel : translated;
        }
    }
}
