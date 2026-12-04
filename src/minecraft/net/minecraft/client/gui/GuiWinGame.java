package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Random;
import net.minecraft.client.audio.MusicTicker;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.Charsets;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiWinGame extends GuiScreen
{
    private static final Logger logger = LogManager.getLogger();
    private static final ResourceLocation VIGNETTE_TEXTURE = new ResourceLocation("textures/misc/vignette.png");
    private int time;
    private List<String> lines;
    private int totalScrollLength;
    private float scrollSpeed = 0.5F;

    @Override
    public void updateScreen()
    {
        MusicTicker musicTicker = this.mc.getMusicTicker();
        SoundHandler soundHandler = this.mc.getSoundHandler();

        if (this.time == 0)
        {
            musicTicker.stopMusic();
            musicTicker.playMusic(MusicTicker.MusicType.CREDITS);
            soundHandler.resumeSounds();
        }

        soundHandler.update();
        this.time++;
        float scrollEndTime = (this.totalScrollLength + this.height + this.height + 24) / this.scrollSpeed;

        if (this.time > scrollEndTime)
        {
            this.sendRespawnPacket();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (keyCode == 1)
        {
            this.sendRespawnPacket();
        }
    }

    private void sendRespawnPacket()
    {
        this.mc.thePlayer.sendQueue.addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.PERFORM_RESPAWN));
        this.mc.displayGuiScreen(null);
    }

    @Override
    public boolean doesGuiPauseGame()
    {
        return true;
    }

    @Override
    public void initGui()
    {
        if (this.lines == null)
        {
            this.lines = Lists.newArrayList();

            try
            {
                String str = "";
                String string = "" + EnumChatFormatting.WHITE + EnumChatFormatting.OBFUSCATED + EnumChatFormatting.GREEN + EnumChatFormatting.AQUA;
                int wrapWidth = 274;
                InputStream inputStream = this.mc.getResourceManager().getResource(new ResourceLocation("texts/end.txt")).getInputStream();
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, Charsets.UTF_8));
                Random random = new Random(8124371L);

                while ((str = bufferedReader.readLine()) != null)
                {
                    str = str.replaceAll("PLAYERNAME", this.mc.getSession().getUsername());

                    while (str.contains(string))
                    {
                        int markerIndex = str.indexOf(string);
                        String textBeforeMarker = str.substring(0, markerIndex);
                        String textAfterMarker = str.substring(markerIndex + string.length());
                        str = textBeforeMarker + EnumChatFormatting.WHITE + EnumChatFormatting.OBFUSCATED + "XXXXXXXX".substring(0, random.nextInt(4) + 3) + textAfterMarker;
                    }

                    this.lines.addAll(this.mc.fontRendererObj.listFormattedStringToWidth(str, wrapWidth));
                    this.lines.add("");
                }

                inputStream.close();

                for (int index = 0; index < 8; index++)
                {
                    this.lines.add("");
                }

                inputStream = this.mc.getResourceManager().getResource(new ResourceLocation("texts/credits.txt")).getInputStream();
                bufferedReader = new BufferedReader(new InputStreamReader(inputStream, Charsets.UTF_8));

                while ((str = bufferedReader.readLine()) != null)
                {
                    str = str.replaceAll("PLAYERNAME", this.mc.getSession().getUsername());
                    str = str.replaceAll("\t", "    ");
                    this.lines.addAll(this.mc.fontRendererObj.listFormattedStringToWidth(str, wrapWidth));
                    this.lines.add("");
                }

                inputStream.close();
                this.totalScrollLength = this.lines.size() * 12;
            }
            catch (Exception exception)
            {
                logger.error("Couldn't load credits", exception);
            }
        }
    }

    private void drawWinGameScreen(int mouseX, int mouseY, float partialTicks)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        this.mc.getTextureManager().bindTexture(Gui.optionsBackground);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        int width = this.width;
        float bottomScrollV = 0.0F - (this.time + partialTicks) * 0.5F * this.scrollSpeed;
        float topScrollV = this.height - (this.time + partialTicks) * 0.5F * this.scrollSpeed;
        float textureScale = 0.015625F;
        float red = (this.time + partialTicks - 0.0F) * 0.02F;
        float scrollEndTime = (this.totalScrollLength + this.height + this.height + 24) / this.scrollSpeed;
        float fadeOutBrightness = (scrollEndTime - 20.0F - (this.time + partialTicks)) * 0.005F;

        if (fadeOutBrightness < red)
        {
            red = fadeOutBrightness;
        }

        if (red > 1.0F)
        {
            red = 1.0F;
        }

        red *= red;
        red = red * 96.0F / 255.0F;
        worldRenderer.pos(0.0, this.height, this.zLevel).tex(0.0, bottomScrollV * textureScale).color(red, red, red, 1.0F).endVertex();
        worldRenderer.pos(width, this.height, this.zLevel).tex(width * textureScale, bottomScrollV * textureScale).color(red, red, red, 1.0F).endVertex();
        worldRenderer.pos(width, 0.0, this.zLevel).tex(width * textureScale, topScrollV * textureScale).color(red, red, red, 1.0F).endVertex();
        worldRenderer.pos(0.0, 0.0, this.zLevel).tex(0.0, topScrollV * textureScale).color(red, red, red, 1.0F).endVertex();
        instance.draw();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawWinGameScreen(mouseX, mouseY, partialTicks);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        int columnWidth = 274;
        int x = this.width / 2 - columnWidth / 2;
        int y = this.height + 50;
        float scrollOffsetY = -(this.time + partialTicks) * this.scrollSpeed;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, scrollOffsetY, 0.0F);
        GuiMainMenu.drawLogo(GuiMainMenu.MINECRAFT_LOGO, this.width, y);
        int lineY = y + 200;

        for (int index = 0; index < this.lines.size(); index++)
        {
            if (index == this.lines.size() - 1)
            {
                float lastLineOverflow = lineY + scrollOffsetY - (this.height / 2 - 6);

                if (lastLineOverflow < 0.0F)
                {
                    GlStateManager.translate(0.0F, -lastLineOverflow, 0.0F);
                }
            }

            if (lineY + scrollOffsetY + 12.0F + 8.0F > 0.0F && lineY + scrollOffsetY < this.height)
            {
                String text = this.lines.get(index);

                if (text.startsWith("[C]"))
                {
                    this.fontRendererObj.drawStringWithShadow(text.substring(3), x + (columnWidth - this.fontRendererObj.getStringWidth(text.substring(3))) / 2, lineY, 16777215);
                }
                else
                {
                    this.fontRendererObj.fontRandom.setSeed(index * 4238972211L + this.time / 4);
                    this.fontRendererObj.drawStringWithShadow(text, x, lineY, 16777215);
                }
            }

            lineY += 12;
        }

        GlStateManager.popMatrix();
        this.mc.getTextureManager().bindTexture(VIGNETTE_TEXTURE);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(0, 769);
        int width = this.width;
        int height = this.height;
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        worldRenderer.pos(0.0, height, this.zLevel).tex(0.0, 1.0).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
        worldRenderer.pos(width, height, this.zLevel).tex(1.0, 1.0).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
        worldRenderer.pos(width, 0.0, this.zLevel).tex(1.0, 0.0).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
        worldRenderer.pos(0.0, 0.0, this.zLevel).tex(0.0, 0.0).color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
        instance.draw();
        GlStateManager.disableBlend();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
