package net.minecraft.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.MinecraftError;

public class LoadingScreenRenderer implements IProgressUpdate
{
    private String message = "";
    private Minecraft mc;
    private String currentlyDisplayedText = "";
    private long systemTime = Minecraft.getSystemTime();
    private boolean loadingSuccess;
    private ScaledResolution scaledResolution;

    public LoadingScreenRenderer(Minecraft mcIn)
    {
        this.mc = mcIn;
        this.scaledResolution = new ScaledResolution(mcIn);
    }

    @Override
    public void resetProgressAndMessage(String message)
    {
        this.loadingSuccess = false;
        this.displayString(message);
    }

    @Override
    public void displaySavingString(String message)
    {
        this.loadingSuccess = true;
        this.displayString(message);
    }

    private void displayString(String message)
    {
        this.currentlyDisplayedText = message;

        if (!this.mc.running)
        {
            if (!this.loadingSuccess)
            {
                throw new MinecraftError();
            }
        }
        else
        {
            GlStateManager.clear(256);
            GlStateManager.matrixMode(5889);
            GlStateManager.loadIdentity();

            if (OpenGlHelper.isFramebufferEnabled())
            {
                int scaleFactor = this.scaledResolution.getScaleFactor();
                GlStateManager.ortho(0.0, this.scaledResolution.getScaledWidth() * scaleFactor, this.scaledResolution.getScaledHeight() * scaleFactor, 0.0, 100.0, 300.0);
            }
            else
            {
                ScaledResolution scaledResolution = new ScaledResolution(this.mc);
                GlStateManager.ortho(0.0, scaledResolution.getScaledWidth_double(), scaledResolution.getScaledHeight_double(), 0.0, 100.0, 300.0);
            }

            GlStateManager.matrixMode(5888);
            GlStateManager.loadIdentity();
            GlStateManager.translate(0.0F, 0.0F, -200.0F);
        }
    }

    @Override
    public void displayLoadingString(String message)
    {
        if (!this.mc.running)
        {
            if (!this.loadingSuccess)
            {
                throw new MinecraftError();
            }
        }
        else
        {
            this.systemTime = 0L;
            this.message = message;
            this.setLoadingProgress(-1);
            this.systemTime = 0L;
        }
    }

    @Override
    public void setLoadingProgress(int progress)
    {
        if (!this.mc.running)
        {
            if (!this.loadingSuccess)
            {
                throw new MinecraftError();
            }
        }
        else
        {
            long systemTime = Minecraft.getSystemTime();

            if (systemTime - this.systemTime >= 100L)
            {
                this.systemTime = systemTime;
                ScaledResolution scaledResolution = new ScaledResolution(this.mc);
                int scaledWidth = scaledResolution.getScaledWidth();
                int scaledHeight = scaledResolution.getScaledHeight();
                // Draw into the game's own framebuffer: the menu blur works on it, and it follows the window size.
                Framebuffer framebuffer = this.mc.getFramebuffer();
                framebuffer.framebufferClear();
                framebuffer.bindFramebuffer(true);
                GlStateManager.matrixMode(5889);
                GlStateManager.loadIdentity();
                GlStateManager.ortho(0.0, scaledResolution.getScaledWidth_double(), scaledResolution.getScaledHeight_double(), 0.0, 100.0, 300.0);
                GlStateManager.matrixMode(5888);
                GlStateManager.loadIdentity();
                GlStateManager.translate(0.0F, 0.0F, -200.0F);
                // 26.3 loads a world over the blurred panorama, whether or not another world is still open.
                GuiScreen.drawPanorama(this.mc);
                GuiScreen.drawMenuBackground(this.mc, scaledWidth, scaledHeight);
                Tessellator instance = Tessellator.getInstance();
                WorldRenderer worldRenderer = instance.getWorldRenderer();

                if (progress >= 0)
                {
                    int barWidth = 100;
                    int barHeight = 2;
                    int x = scaledWidth / 2 - barWidth / 2;
                    int y = scaledHeight / 2 + 16;
                    GlStateManager.disableTexture2D();
                    worldRenderer.begin(7, DefaultVertexFormats.POSITION_COLOR);
                    worldRenderer.pos(x, y, 0.0).color(128, 128, 128, 255).endVertex();
                    worldRenderer.pos(x, y + barHeight, 0.0).color(128, 128, 128, 255).endVertex();
                    worldRenderer.pos(x + barWidth, y + barHeight, 0.0).color(128, 128, 128, 255).endVertex();
                    worldRenderer.pos(x + barWidth, y, 0.0).color(128, 128, 128, 255).endVertex();
                    worldRenderer.pos(x, y, 0.0).color(128, 255, 128, 255).endVertex();
                    worldRenderer.pos(x, y + barHeight, 0.0).color(128, 255, 128, 255).endVertex();
                    worldRenderer.pos(x + progress, y + barHeight, 0.0).color(128, 255, 128, 255).endVertex();
                    worldRenderer.pos(x + progress, y, 0.0).color(128, 255, 128, 255).endVertex();
                    instance.draw();
                    GlStateManager.enableTexture2D();
                }

                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                this.mc
                .fontRendererObj
                .drawStringWithShadow(this.currentlyDisplayedText, (scaledWidth - this.mc.fontRendererObj.getStringWidth(this.currentlyDisplayedText)) / 2, scaledHeight / 2 - 4 - 16, 16777215);
                this.mc
                .fontRendererObj
                .drawStringWithShadow(this.message, (scaledWidth - this.mc.fontRendererObj.getStringWidth(this.message)) / 2, scaledHeight / 2 - 4 + 8, 16777215);
                framebuffer.unbindFramebuffer();
                framebuffer.framebufferRender(this.mc.displayWidth, this.mc.displayHeight);
                this.mc.updateDisplay();
                Thread.yield();
            }
        }
    }

    @Override
    public void setDoneWorking()
    {
    }
}
