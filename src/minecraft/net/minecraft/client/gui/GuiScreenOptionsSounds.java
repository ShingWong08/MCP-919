package net.minecraft.client.gui;

import java.io.IOException;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;

public class GuiScreenOptionsSounds extends GuiScreen
{
    private final GuiScreen parent;
    private final GameSettings game_settings_4;
    protected String title = "Options";
    private String offDisplayString;

    public GuiScreenOptionsSounds(GuiScreen parentIn, GameSettings settingsIn)
    {
        this.parent = parentIn;
        this.game_settings_4 = settingsIn;
    }

    @Override
    public void initGui()
    {
        int buttonIndex = 0;
        this.title = I18n.format("options.sounds.title");
        this.offDisplayString = I18n.format("options.off");
        this.buttonList
        .add(
            new GuiScreenOptionsSounds.Button(
                SoundCategory.MASTER.getCategoryId(),
                this.width / 2 - 155 + buttonIndex % 2 * 160,
                this.height / 6 - 12 + 24 * (buttonIndex >> 1),
                SoundCategory.MASTER,
                true
            )
        );
        buttonIndex += 2;

        for (SoundCategory soundCategory : SoundCategory.values())
        {
            if (soundCategory != SoundCategory.MASTER)
            {
                this.buttonList
                .add(
                    new GuiScreenOptionsSounds.Button(
                        soundCategory.getCategoryId(),
                        this.width / 2 - 155 + buttonIndex % 2 * 160,
                        this.height / 6 - 12 + 24 * (buttonIndex >> 1),
                        soundCategory,
                        false
                    )
                );
                buttonIndex++;
            }
        }

        this.buttonList.add(new GuiButton(200, this.width / 2 - 100, this.height / 6 + 168, I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.enabled && button.id == 200)
        {
            this.mc.gameSettings.saveOptions();
            this.mc.displayGuiScreen(this.parent);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj, this.title, this.width / 2, 15, 16777215);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    protected String getSoundVolume(SoundCategory soundCategory)
    {
        float soundLevel = this.game_settings_4.getSoundLevel(soundCategory);
        return soundLevel == 0.0F ? this.offDisplayString : (int)(soundLevel * 100.0F) + "%";
    }

    /**
     * Numeric input box (0-100%) for one sound volume category.
     */
    class Button extends GuiNumericField
    {
        private final SoundCategory category;
        private final String categoryName;

        public Button(int buttonId, int x, int y, SoundCategory soundCategory, boolean isFullWidth)
        {
            super(buttonId, x, y, isFullWidth ? 310 : 150, 20);
            this.category = soundCategory;
            this.categoryName = I18n.format("soundCategory." + soundCategory.getCategoryName());
            this.refreshDisplay();
        }

        @Override
        protected String getFieldLabel()
        {
            return this.categoryName;
        }

        @Override
        protected String getDisplayValue()
        {
            return GuiScreenOptionsSounds.this.getSoundVolume(this.category);
        }

        @Override
        protected String getUnitSuffix()
        {
            return "%";
        }

        @Override
        protected float getEditableNumber()
        {
            return (int)(GuiScreenOptionsSounds.this.game_settings_4.getSoundLevel(this.category) * 100.0F);
        }

        @Override
        protected float getMinDisplayValue()
        {
            return 0.0F;
        }

        @Override
        protected float getMaxDisplayValue()
        {
            return 100.0F;
        }

        @Override
        protected float getArrowStep()
        {
            return 5.0F;
        }

        @Override
        protected boolean allowDecimal()
        {
            return false;
        }

        /**
         * Update the category volume, persist options.txt, and play a click preview at the new volume.
         *
         * Parameters:
         *     Mandatory:
         *         - value (float): Clamped percentage in [0, 100].
         */
        @Override
        protected void applyValue(float value)
        {
            float normalizedVolume = scaledIntToUnit(Math.round(value), 100);
            GuiScreenOptionsSounds.this.mc.gameSettings.setSoundLevel(this.category, normalizedVolume);
            GuiScreenOptionsSounds.this.mc.gameSettings.saveOptions();
            GuiScreenOptionsSounds.this.mc
                .getSoundHandler()
                .playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
        }

        @Override
        public void playPressSound(SoundHandler soundHandlerIn)
        {
        }
    }
}
