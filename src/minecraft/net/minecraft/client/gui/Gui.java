package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

public class Gui
{
    public static final ResourceLocation optionsBackground = new ResourceLocation("textures/gui/options_background.png");
    public static final ResourceLocation statIcons = new ResourceLocation("textures/gui/container/stats_icons.png");
    public static final ResourceLocation icons = new ResourceLocation("textures/gui/icons.png");
    protected float zLevel;

    protected void drawHorizontalLine(int startX, int endX, int y, int color)
    {
        if (endX < startX)
        {
            int originalStartX = startX;
            startX = endX;
            endX = originalStartX;
        }

        drawRect(startX, y, endX + 1, y + 1, color);
    }

    protected void drawVerticalLine(int x, int startY, int endY, int color)
    {
        if (endY < startY)
        {
            int originalStartY = startY;
            startY = endY;
            endY = originalStartY;
        }

        drawRect(x, startY + 1, x + 1, endY, color);
    }

    public static void drawRect(int left, int top, int right, int bottom, int color)
    {
        if (left < right)
        {
            int originalLeft = left;
            left = right;
            right = originalLeft;
        }

        if (top < bottom)
        {
            int originalTop = top;
            top = bottom;
            bottom = originalTop;
        }

        float colorAlpha = (color >> 24 & 0xFF) / 255.0F;
        float colorRed = (color >> 16 & 0xFF) / 255.0F;
        float colorGreen = (color >> 8 & 0xFF) / 255.0F;
        float colorBlue = (color & 0xFF) / 255.0F;
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(colorRed, colorGreen, colorBlue, colorAlpha);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION);
        worldRenderer.pos(left, bottom, 0.0).endVertex();
        worldRenderer.pos(right, bottom, 0.0).endVertex();
        worldRenderer.pos(right, top, 0.0).endVertex();
        worldRenderer.pos(left, top, 0.0).endVertex();
        instance.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    protected void drawGradientRect(int left, int top, int right, int bottom, int startColor, int endColor)
    {
        float alpha = (startColor >> 24 & 0xFF) / 255.0F;
        float red = (startColor >> 16 & 0xFF) / 255.0F;
        float green = (startColor >> 8 & 0xFF) / 255.0F;
        float blue = (startColor & 0xFF) / 255.0F;
        float endAlpha = (endColor >> 24 & 0xFF) / 255.0F;
        float endRed = (endColor >> 16 & 0xFF) / 255.0F;
        float endGreen = (endColor >> 8 & 0xFF) / 255.0F;
        float endBlue = (endColor & 0xFF) / 255.0F;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(7425);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_COLOR);
        worldRenderer.pos(right, top, this.zLevel).color(red, green, blue, alpha).endVertex();
        worldRenderer.pos(left, top, this.zLevel).color(red, green, blue, alpha).endVertex();
        worldRenderer.pos(left, bottom, this.zLevel).color(endRed, endGreen, endBlue, endAlpha).endVertex();
        worldRenderer.pos(right, bottom, this.zLevel).color(endRed, endGreen, endBlue, endAlpha).endVertex();
        instance.draw();
        GlStateManager.shadeModel(7424);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
    }

    public void drawCenteredString(FontRenderer fontRendererIn, String text, int x, int y, int color)
    {
        fontRendererIn.drawStringWithShadow(text, x - fontRendererIn.getStringWidth(text) / 2, y, color);
    }

    public void drawString(FontRenderer fontRendererIn, String text, int x, int y, int color)
    {
        fontRendererIn.drawStringWithShadow(text, x, y, color);
    }

    public void drawTexturedModalRect(int x, int y, int textureX, int textureY, int width, int height)
    {
        float uScale = 0.00390625F;
        float vScale = 0.00390625F;
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(x + 0, y + height, this.zLevel)
        .tex((textureX + 0) * uScale, (textureY + height) * vScale)
        .endVertex();
        worldRenderer.pos(x + width, y + height, this.zLevel)
        .tex((textureX + width) * uScale, (textureY + height) * vScale)
        .endVertex();
        worldRenderer.pos(x + width, y + 0, this.zLevel)
        .tex((textureX + width) * uScale, (textureY + 0) * vScale)
        .endVertex();
        worldRenderer.pos(x + 0, y + 0, this.zLevel)
        .tex((textureX + 0) * uScale, (textureY + 0) * vScale)
        .endVertex();
        instance.draw();
    }

    public void drawTexturedModalRect(float xCoord, float yCoord, int minU, int minV, int maxU, int maxV)
    {
        float uScale = 0.00390625F;
        float vScale = 0.00390625F;
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(xCoord + 0.0F, yCoord + maxV, this.zLevel)
        .tex((minU + 0) * uScale, (minV + maxV) * vScale)
        .endVertex();
        worldRenderer.pos(xCoord + maxU, yCoord + maxV, this.zLevel)
        .tex((minU + maxU) * uScale, (minV + maxV) * vScale)
        .endVertex();
        worldRenderer.pos(xCoord + maxU, yCoord + 0.0F, this.zLevel)
        .tex((minU + maxU) * uScale, (minV + 0) * vScale)
        .endVertex();
        worldRenderer.pos(xCoord + 0.0F, yCoord + 0.0F, this.zLevel)
        .tex((minU + 0) * uScale, (minV + 0) * vScale)
        .endVertex();
        instance.draw();
    }

    public void drawTexturedModalRect(int xCoord, int yCoord, TextureAtlasSprite textureSprite, int widthIn, int heightIn)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(xCoord + 0, yCoord + heightIn, this.zLevel)
        .tex(textureSprite.getMinU(), textureSprite.getMaxV())
        .endVertex();
        worldRenderer.pos(xCoord + widthIn, yCoord + heightIn, this.zLevel)
        .tex(textureSprite.getMaxU(), textureSprite.getMaxV())
        .endVertex();
        worldRenderer.pos(xCoord + widthIn, yCoord + 0, this.zLevel)
        .tex(textureSprite.getMaxU(), textureSprite.getMinV())
        .endVertex();
        worldRenderer.pos(xCoord + 0, yCoord + 0, this.zLevel)
        .tex(textureSprite.getMinU(), textureSprite.getMinV())
        .endVertex();
        instance.draw();
    }

    public static void drawModalRectWithCustomSizedTexture(
        int x, int y, float u, float v, int width, int height, float textureWidth, float textureHeight
    )
    {
        float uScale = 1.0F / textureWidth;
        float vScale = 1.0F / textureHeight;
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(x, y + height, 0.0).tex(u * uScale, (v + height) * vScale).endVertex();
        worldRenderer.pos(x + width, y + height, 0.0)
        .tex((u + width) * uScale, (v + height) * vScale)
        .endVertex();
        worldRenderer.pos(x + width, y, 0.0).tex((u + width) * uScale, v * vScale).endVertex();
        worldRenderer.pos(x, y, 0.0).tex(u * uScale, v * vScale).endVertex();
        instance.draw();
    }

    /**
     * Draw part of a texture with alpha blending, the way 26.3 draws its menu backgrounds, separators and sprites.
     * A rectangle larger than the region repeats the texture, which is how the backgrounds tile.
     *
     * Parameters:
     *     Mandatory:
     *         - texture (ResourceLocation): The texture to draw.
     *         - x (int): Left edge on the screen.
     *         - y (int): Top edge on the screen.
     *         - u (float): Left edge in the texture, in pixels of textureWidth.
     *         - v (float): Top edge in the texture, in pixels of textureHeight.
     *         - width (int): Width on the screen and in the texture.
     *         - height (int): Height on the screen and in the texture.
     *         - textureWidth (float): Width the whole texture counts as, whatever its file size.
     *         - textureHeight (float): Height the whole texture counts as.
     */
    public static void drawTexture(
        ResourceLocation texture, int x, int y, float u, float v, int width, int height, float textureWidth, float textureHeight
    )
    {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        drawModalRectWithCustomSizedTexture(x, y, u, v, width, height, textureWidth, textureHeight);
        GlStateManager.disableBlend();
    }

    public static void drawScaledCustomSizeModalRect(
        int x,
        int y,
        float u,
        float v,
        int uWidth,
        int vHeight,
        int width,
        int height,
        float tileWidth,
        float tileHeight
    )
    {
        float uScale = 1.0F / tileWidth;
        float vScale = 1.0F / tileHeight;
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(x, y + height, 0.0).tex(u * uScale, (v + vHeight) * vScale).endVertex();
        worldRenderer.pos(x + width, y + height, 0.0)
        .tex((u + uWidth) * uScale, (v + vHeight) * vScale)
        .endVertex();
        worldRenderer.pos(x + width, y, 0.0).tex((u + uWidth) * uScale, v * vScale).endVertex();
        worldRenderer.pos(x, y, 0.0).tex(u * uScale, v * vScale).endVertex();
        instance.draw();
    }
}
