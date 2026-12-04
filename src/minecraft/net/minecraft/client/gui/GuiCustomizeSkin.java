package net.minecraft.client.gui;

import java.io.IOException;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EnumPlayerModelParts;

public class GuiCustomizeSkin extends GuiScreen
{
    private final GuiScreen parentScreen;
    private String title;

    public GuiCustomizeSkin(GuiScreen parentScreenIn)
    {
        this.parentScreen = parentScreenIn;
    }

    @Override
    public void initGui()
    {
        int buttonIndex = 0;
        this.title = I18n.format("options.skinCustomisation.title");

        for (EnumPlayerModelParts playerModelParts : EnumPlayerModelParts.values())
        {
            this.buttonList
            .add(
                new GuiCustomizeSkin.ButtonPart(
                    playerModelParts.getPartId(),
                    this.width / 2 - 155 + buttonIndex % 2 * 160,
                    this.height / 6 + 24 * (buttonIndex >> 1),
                    150,
                    20,
                    playerModelParts
                )
            );
            buttonIndex++;
        }

        if (buttonIndex % 2 == 1)
        {
            buttonIndex++;
        }

        this.buttonList.add(new GuiButton(200, this.width / 2 - 100, this.height / 6 + 24 * (buttonIndex >> 1), I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.enabled)
        {
            if (button.id == 200)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(this.parentScreen);
            }
            else if (button instanceof GuiCustomizeSkin.ButtonPart)
            {
                EnumPlayerModelParts playerModelParts = ((GuiCustomizeSkin.ButtonPart)button).playerModelParts;
                this.mc.gameSettings.switchModelPartEnabled(playerModelParts);
                button.displayString = this.getMessage(playerModelParts);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj, this.title, this.width / 2, 20, 16777215);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private String getMessage(EnumPlayerModelParts playerModelParts)
    {
        String string;

        if (this.mc.gameSettings.getModelParts().contains(playerModelParts))
        {
            string = I18n.format("options.on");
        }
        else
        {
            string = I18n.format("options.off");
        }

        return playerModelParts.getName().getFormattedText() + ": " + string;
    }

    class ButtonPart extends GuiButton
    {
        private final EnumPlayerModelParts playerModelParts;

        private ButtonPart(int buttonId, int x, int y, int widthIn, int heightIn, EnumPlayerModelParts playerModelParts)
        {
            super(buttonId, x, y, widthIn, heightIn, GuiCustomizeSkin.this.getMessage(playerModelParts));
            this.playerModelParts = playerModelParts;
        }
    }
}
