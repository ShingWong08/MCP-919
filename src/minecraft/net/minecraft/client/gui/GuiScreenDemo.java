package net.minecraft.client.gui;

import java.io.IOException;
import java.net.URI;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiScreenDemo extends GuiScreen
{
    private static final Logger logger = LogManager.getLogger();
    private static final ResourceLocation DEMO_BACKGROUND_LOCATION = new ResourceLocation("textures/gui/demo_background.png");

    @Override
    public void initGui()
    {
        this.buttonList.clear();
        int buttonOffsetY = -16;
        this.buttonList.add(new GuiButton(1, this.width / 2 - 116, this.height / 2 + 62 + buttonOffsetY, 114, 20, I18n.format("demo.help.buy")));
        this.buttonList.add(new GuiButton(2, this.width / 2 + 2, this.height / 2 + 62 + buttonOffsetY, 114, 20, I18n.format("demo.help.later")));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        switch (button.id)
        {
            case 1:
                button.enabled = false;

                try
                {
                    Class<?> oclass = Class.forName("java.awt.Desktop");
                    Object object = oclass.getMethod("getDesktop").invoke(null);
                    oclass.getMethod("browse", URI.class).invoke(object, new URI("http://www.minecraft.net/store?source=demo"));
                }
                catch (Throwable throwable)
                {
                    logger.error("Couldn't open link", throwable);
                }

                break;

            case 2:
                this.mc.displayGuiScreen(null);
                this.mc.setIngameFocus();
        }
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
    }

    @Override
    public void drawDefaultBackground()
    {
        super.drawDefaultBackground();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(DEMO_BACKGROUND_LOCATION);
        int x = (this.width - 248) / 2;
        int y = (this.height - 166) / 2;
        this.drawTexturedModalRect(x, y, 0, 0, 248, 166);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        int x = (this.width - 248) / 2 + 10;
        int y = (this.height - 166) / 2 + 8;
        this.fontRendererObj.drawString(I18n.format("demo.help.title"), x, y, 2039583);
        y += 12;
        GameSettings gameSettings = this.mc.gameSettings;
        this.fontRendererObj
        .drawString(
            I18n.format(
                "demo.help.movementShort",
                GameSettings.getKeyDisplayString(gameSettings.keyBindForward.getKeyCode()),
                GameSettings.getKeyDisplayString(gameSettings.keyBindLeft.getKeyCode()),
                GameSettings.getKeyDisplayString(gameSettings.keyBindBack.getKeyCode()),
                GameSettings.getKeyDisplayString(gameSettings.keyBindRight.getKeyCode())
            ),
            x,
            y,
            5197647
        );
        this.fontRendererObj.drawString(I18n.format("demo.help.movementMouse"), x, y + 12, 5197647);
        this.fontRendererObj
        .drawString(I18n.format("demo.help.jump", GameSettings.getKeyDisplayString(gameSettings.keyBindJump.getKeyCode())), x, y + 24, 5197647);
        this.fontRendererObj
        .drawString(I18n.format("demo.help.inventory", GameSettings.getKeyDisplayString(gameSettings.keyBindInventory.getKeyCode())), x, y + 36, 5197647);
        this.fontRendererObj.drawSplitString(I18n.format("demo.help.fullWrapped"), x, y + 68, 218, 2039583);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
