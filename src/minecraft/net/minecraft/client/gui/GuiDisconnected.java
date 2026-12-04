package net.minecraft.client.gui;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IChatComponent;

public class GuiDisconnected extends GuiScreen
{
    private String reason;
    private IChatComponent message;
    private List<String> multilineMessage;
    private final GuiScreen parentScreen;
    private int textHeight;

    public GuiDisconnected(GuiScreen screen, String reasonLocalizationKey, IChatComponent chatComp)
    {
        this.parentScreen = screen;
        this.reason = I18n.format(reasonLocalizationKey);
        this.message = chatComp;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
    }

    @Override
    public void initGui()
    {
        this.buttonList.clear();
        this.multilineMessage = this.fontRendererObj.listFormattedStringToWidth(this.message.getFormattedText(), this.width - 50);
        this.textHeight = this.multilineMessage.size() * this.fontRendererObj.FONT_HEIGHT;
        this.buttonList
        .add(
            new GuiButton(
                0,
                this.width / 2 - 100,
                this.height / 2 + this.textHeight / 2 + this.fontRendererObj.FONT_HEIGHT,
                I18n.format("gui.toMenu")
            )
        );
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.id == 0)
        {
            this.mc.displayGuiScreen(this.parentScreen);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(
            this.fontRendererObj,
            this.reason,
            this.width / 2,
            this.height / 2 - this.textHeight / 2 - this.fontRendererObj.FONT_HEIGHT * 2,
            11184810
        );
        int y = this.height / 2 - this.textHeight / 2;

        if (this.multilineMessage != null)
        {
            for (String text : this.multilineMessage)
            {
                this.drawCenteredString(this.fontRendererObj, text, this.width / 2, y, 16777215);
                y += this.fontRendererObj.FONT_HEIGHT;
            }
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
