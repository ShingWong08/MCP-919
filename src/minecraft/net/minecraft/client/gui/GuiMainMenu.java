package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.demo.DemoWorldServer;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.WorldInfo;
import org.apache.commons.io.Charsets;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL;

public class GuiMainMenu extends GuiScreen implements GuiYesNoCallback
{
    /**
     * Unused static atomic counter starting at zero that nothing reads or increments.
     */
    private static final AtomicInteger unusedCounter = new AtomicInteger(0);
    private static final Logger logger = LogManager.getLogger();
    private static final Random RANDOM = new Random();
    /** 26.3 shows "Minceraft" instead of the logo once in ten thousand title screens. */
    private static final float MINCERAFT_CHANCE = 1.0E-4F;
    static final ResourceLocation MINECRAFT_LOGO = new ResourceLocation("textures/gui/title/minecraft.png");
    private static final ResourceLocation MINCERAFT_LOGO = new ResourceLocation("textures/gui/title/minceraft.png");
    private static final ResourceLocation EDITION = new ResourceLocation("textures/gui/title/edition.png");
    private float updateCounter;
    private String splashText;
    private GuiButton buttonResetDemo;

    /**
     * Unused boolean that starts true and is never read or written anywhere in the game.
     */
    private boolean unusedFlag = true;
    private final Object threadLock = new Object();
    private String openGLWarning1;
    private String openGLWarning2;
    private String openGLWarningLink;
    private static final ResourceLocation splashTexts = new ResourceLocation("texts/splashes.txt");
    public static final String MORE_INFO_TEXT = "Please click " + EnumChatFormatting.UNDERLINE + "here" + EnumChatFormatting.RESET + " for more information.";

    /** Width of openGLWarning2 */
    private int openGLWarning2Width;

    /** Width of openGLWarning1 */
    private int openGLWarning1Width;

    /** Left x coordinate of the OpenGL warning */
    private int openGLWarningX1;

    /** Top y coordinate of the OpenGL warning */
    private int openGLWarningY1;

    /** Right x coordinate of the OpenGL warning */
    private int openGLWarningX2;

    /** Bottom y coordinate of the OpenGL warning */
    private int openGLWarningY2;

    public GuiMainMenu()
    {
        this.openGLWarning2 = MORE_INFO_TEXT;
        this.splashText = "missingno";
        BufferedReader bufferedReader = null;

        try
        {
            List<String> list = Lists.newArrayList();
            bufferedReader = new BufferedReader(
                new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(splashTexts).getInputStream(), Charsets.UTF_8)
            );
            String string;

            while ((string = bufferedReader.readLine()) != null)
            {
                string = string.trim();

                if (!string.isEmpty())
                {
                    list.add(string);
                }
            }

            if (!list.isEmpty())
            {
                do
                {
                    this.splashText = list.get(RANDOM.nextInt(list.size()));
                }
                while (this.splashText.hashCode() == 125780783);
            }
        }
        catch (IOException ioException)
        {
        }
        finally
        {
            if (bufferedReader != null)
            {
                try
                {
                    bufferedReader.close();
                }
                catch (IOException closeException)
                {
                }
            }
        }

        this.updateCounter = RANDOM.nextFloat();
        this.openGLWarning1 = "";

        if (!GL.getCapabilities().OpenGL20 && !OpenGlHelper.areShadersSupported())
        {
            this.openGLWarning1 = I18n.format("title.oldgl1");
            this.openGLWarning2 = I18n.format("title.oldgl2");
            this.openGLWarningLink = "https://help.mojang.com/customer/portal/articles/325948?ref=game";
        }
    }

    @Override
    public boolean doesGuiPauseGame()
    {
        return false;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
    }

    @Override
    public void initGui()
    {
        Calendar instance = Calendar.getInstance();
        instance.setTime(new Date());

        if (instance.get(2) + 1 == 12 && instance.get(5) == 24)
        {
            this.splashText = "Merry X-mas!";
        }
        else if (instance.get(2) + 1 == 1 && instance.get(5) == 1)
        {
            this.splashText = "Happy new year!";
        }
        else if (instance.get(2) + 1 == 10 && instance.get(5) == 31)
        {
            this.splashText = "OOoooOOOoooo! Spooky!";
        }

        int rowHeight = 24;
        int yIn = this.height / 4 + 48;

        if (this.mc.isDemo())
        {
            this.addDemoButtons(yIn, 24);
        }
        else
        {
            this.addSingleplayerMultiplayerButtons(yIn, 24);
        }

        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, yIn + 48 + 12, 98, 20, I18n.format("menu.options")));
        this.buttonList.add(new GuiButton(4, this.width / 2 + 2, yIn + 48 + 12, 98, 20, I18n.format("menu.quit")));
        this.buttonList.add(new GuiButtonLanguage(5, this.width / 2 - 124, yIn + 48 + 12));

        synchronized (this.threadLock)
        {
            this.openGLWarning1Width = this.fontRendererObj.getStringWidth(this.openGLWarning1);
            this.openGLWarning2Width = this.fontRendererObj.getStringWidth(this.openGLWarning2);
            int warningWidth = Math.max(this.openGLWarning1Width, this.openGLWarning2Width);
            this.openGLWarningX1 = (this.width - warningWidth) / 2;
            this.openGLWarningY1 = this.buttonList.get(0).yPosition - 24;
            this.openGLWarningX2 = this.openGLWarningX1 + warningWidth;
            this.openGLWarningY2 = this.openGLWarningY1 + 24;
        }
    }

    private void addSingleplayerMultiplayerButtons(int yIn, int rowHeightIn)
    {
        this.buttonList.add(new GuiButton(1, this.width / 2 - 100, yIn, I18n.format("menu.singleplayer")));
        this.buttonList.add(new GuiButton(2, this.width / 2 - 100, yIn + rowHeightIn * 1, I18n.format("menu.multiplayer")));
    }

    private void addDemoButtons(int yIn, int rowHeightIn)
    {
        this.buttonList.add(new GuiButton(11, this.width / 2 - 100, yIn, I18n.format("menu.playdemo")));
        this.buttonList
        .add(this.buttonResetDemo = new GuiButton(12, this.width / 2 - 100, yIn + rowHeightIn * 1, I18n.format("menu.resetdemo")));
        ISaveFormat saveLoader = this.mc.getSaveLoader();
        WorldInfo worldInfo = saveLoader.getWorldInfo("Demo_World");

        if (worldInfo == null)
        {
            this.buttonResetDemo.enabled = false;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.id == 0)
        {
            this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings));
        }

        if (button.id == 5)
        {
            this.mc.displayGuiScreen(new GuiLanguage(this, this.mc.gameSettings, this.mc.getLanguageManager()));
        }

        if (button.id == 1)
        {
            this.mc.displayGuiScreen(new GuiSelectWorld(this));
        }

        if (button.id == 2)
        {
            this.mc.displayGuiScreen(new GuiMultiplayer(this));
        }

        if (button.id == 4)
        {
            this.mc.shutdown();
        }

        if (button.id == 11)
        {
            this.mc.launchIntegratedServer("Demo_World", "Demo_World", DemoWorldServer.demoWorldSettings);
        }

        if (button.id == 12)
        {
            ISaveFormat saveLoader = this.mc.getSaveLoader();
            WorldInfo worldInfo = saveLoader.getWorldInfo("Demo_World");

            if (worldInfo != null)
            {
                GuiYesNo guiYesNo = GuiSelectWorld.makeDeleteWorldYesNo(this, worldInfo.getWorldName(), 12);
                this.mc.displayGuiScreen(guiYesNo);
            }
        }
    }

    @Override
    public void confirmClicked(boolean result, int id)
    {
        if (result && id == 12)
        {
            ISaveFormat saveLoader = this.mc.getSaveLoader();
            saveLoader.flushCache();
            saveLoader.deleteWorldDirectory("Demo_World");
            this.mc.displayGuiScreen(this);
        }
        else if (id == 13)
        {
            if (result)
            {
                try
                {
                    Class<?> oclass = Class.forName("java.awt.Desktop");
                    Object object = oclass.getMethod("getDesktop").invoke(null);
                    oclass.getMethod("browse", URI.class).invoke(object, new URI(this.openGLWarningLink));
                }
                catch (Throwable throwable)
                {
                    logger.error("Couldn't open link", throwable);
                }
            }

            this.mc.displayGuiScreen(this);
        }
    }

    /**
     * Draw the 26.3 logo, a 256 by 44 picture with "Java Edition" overlapping its bottom, centred on the screen.
     *
     * Parameters:
     *     Mandatory:
     *         - logo (ResourceLocation): MINECRAFT_LOGO, or MINCERAFT_LOGO for the rare misspelling.
     *         - screenWidth (int): Screen width in GUI pixels.
     *         - top (int): Top edge of the logo; the title screen puts it at 30.
     */
    static void drawLogo(ResourceLocation logo, int screenWidth, int top)
    {
        drawTexture(logo, screenWidth / 2 - 128, top, 0, 0, 256, 44, 256, 64);
        drawTexture(EDITION, screenWidth / 2 - 64, top + 37, 0, 0, 128, 14, 128, 16);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        // 26.3 leaves the title panorama sharp: no blur and no menu texture over it.
        drawPanorama(this.mc);
        drawLogo(this.updateCounter < MINCERAFT_CHANCE ? MINCERAFT_LOGO : MINECRAFT_LOGO, this.width, 30);
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.width / 2 + 123, 69.0F, 0.0F);
        GlStateManager.rotate(-20.0F, 0.0F, 0.0F, 1.0F);
        float x = 1.8F - MathHelper.abs(MathHelper.sin((float)(Minecraft.getSystemTime() % 1000L) / 1000.0F * (float) Math.PI * 2.0F) * 0.1F);
        x = x * 100.0F / (this.fontRendererObj.getStringWidth(this.splashText) + 32);
        GlStateManager.scale(x, x, x);
        this.drawCenteredString(this.fontRendererObj, this.splashText, 0, -8, -256);
        GlStateManager.popMatrix();
        String text = "Minecraft 1.8.9";

        if (this.mc.isDemo())
        {
            text = text + " Demo";
        }

        this.drawString(this.fontRendererObj, text, 2, this.height - 10, -1);
        String copyrightText = "Copyright Mojang AB. Do not distribute!";
        this.drawString(this.fontRendererObj, copyrightText, this.width - this.fontRendererObj.getStringWidth(copyrightText) - 2, this.height - 10, -1);

        if (this.openGLWarning1 != null && this.openGLWarning1.length() > 0)
        {
            drawRect(this.openGLWarningX1 - 2, this.openGLWarningY1 - 2, this.openGLWarningX2 + 2, this.openGLWarningY2 - 1, 1428160512);
            this.drawString(this.fontRendererObj, this.openGLWarning1, this.openGLWarningX1, this.openGLWarningY1, -1);
            this.drawString(
                this.fontRendererObj, this.openGLWarning2, (this.width - this.openGLWarning2Width) / 2, this.buttonList.get(0).yPosition - 12, -1
            );
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        super.mouseClicked(mouseX, mouseY, mouseButton);

        synchronized (this.threadLock)
        {
            if (this.openGLWarning1.length() > 0
                    && mouseX >= this.openGLWarningX1
                    && mouseX <= this.openGLWarningX2
                    && mouseY >= this.openGLWarningY1
                    && mouseY <= this.openGLWarningY2)
            {
                GuiConfirmOpenLink guiConfirmOpenLink = new GuiConfirmOpenLink(this, this.openGLWarningLink, 13, true);
                guiConfirmOpenLink.disableSecurityWarning();
                this.mc.displayGuiScreen(guiConfirmOpenLink);
            }
        }
    }
}
