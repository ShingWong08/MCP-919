package net.minecraft.client.gui;

import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.ibm.icu.text.Bidi;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.lwjgl.opengl.GL11;

public class FontRenderer implements IResourceManagerReloadListener
{
    private static final ResourceLocation[] unicodePageLocations = new ResourceLocation[256];
    private int[] charWidth = new int[256];
    public int FONT_HEIGHT = 9;
    public Random fontRandom = new Random();
    private byte[] glyphWidth = new byte[65536];
    private int[] colorCode = new int[32];
    private final ResourceLocation locationFontTexture;
    private final TextureManager renderEngine;
    private float posX;
    private float posY;
    private boolean unicodeFlag;
    private boolean bidiFlag;
    private float red;
    private float blue;
    private float green;
    private float alpha;
    private int textColor;
    private boolean randomStyle;
    private boolean boldStyle;
    private boolean italicStyle;
    private boolean underlineStyle;
    private boolean strikethroughStyle;

    public FontRenderer(GameSettings gameSettingsIn, ResourceLocation location, TextureManager textureManagerIn, boolean unicode)
    {
        this.locationFontTexture = location;
        this.renderEngine = textureManagerIn;
        this.unicodeFlag = unicode;
        textureManagerIn.bindTexture(this.locationFontTexture);

        for (int index = 0; index < 32; index++)
        {
            int brightness = (index >> 3 & 1) * 85;
            int colorRed = (index >> 2 & 1) * 170 + brightness;
            int colorGreen = (index >> 1 & 1) * 170 + brightness;
            int colorBlue = (index >> 0 & 1) * 170 + brightness;

            if (index == 6)
            {
                colorRed += 85;
            }

            if (gameSettingsIn.anaglyph)
            {
                int anaglyphRed = (colorRed * 30 + colorGreen * 59 + colorBlue * 11) / 100;
                int anaglyphGreen = (colorRed * 30 + colorGreen * 70) / 100;
                int anaglyphBlue = (colorRed * 30 + colorBlue * 70) / 100;
                colorRed = anaglyphRed;
                colorGreen = anaglyphGreen;
                colorBlue = anaglyphBlue;
            }

            if (index >= 16)
            {
                colorRed /= 4;
                colorGreen /= 4;
                colorBlue /= 4;
            }

            this.colorCode[index] = (colorRed & 0xFF) << 16 | (colorGreen & 0xFF) << 8 | colorBlue & 0xFF;
        }

        this.readGlyphSizes();
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager)
    {
        this.readFontTexture();
    }

    private void readFontTexture()
    {
        BufferedImage bufferedImage;

        try
        {
            bufferedImage = TextureUtil.readBufferedImage(Minecraft.getMinecraft().getResourceManager().getResource(this.locationFontTexture).getInputStream());
        }
        catch (IOException ioException)
        {
            throw new RuntimeException(ioException);
        }

        int width = bufferedImage.getWidth();
        int height = bufferedImage.getHeight();
        int[] ints = new int[width * height];
        bufferedImage.getRGB(0, 0, width, height, ints, 0, width);
        int cellHeight = height / 16;
        int cellWidth = width / 16;
        int charSpacing = 1;
        float widthScale = 8.0F / cellWidth;

        for (int index = 0; index < 256; index++)
        {
            int charColumn = index % 16;
            int charRow = index / 16;

            if (index == 32)
            {
                this.charWidth[index] = 3 + charSpacing;
            }

            int pixelColumn;

            for (pixelColumn = cellWidth - 1; pixelColumn >= 0; pixelColumn--)
            {
                int pixelX = charColumn * cellWidth + pixelColumn;
                boolean isColumnEmpty = true;

                for (int pixelRow = 0; pixelRow < cellHeight && isColumnEmpty; pixelRow++)
                {
                    int pixelRowOffset = (charRow * cellWidth + pixelRow) * width;

                    if ((ints[pixelX + pixelRowOffset] >> 24 & 0xFF) != 0)
                    {
                        isColumnEmpty = false;
                    }
                }

                if (!isColumnEmpty)
                {
                    break;
                }
            }

            this.charWidth[index] = (int)(0.5 + ++pixelColumn * widthScale) + charSpacing;
        }
    }

    private void readGlyphSizes()
    {
        InputStream inputStream = null;

        try
        {
            inputStream = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation("font/glyph_sizes.bin")).getInputStream();
            inputStream.read(this.glyphWidth);
        }
        catch (IOException ioException)
        {
            throw new RuntimeException(ioException);
        }
        finally
        {
            IOUtils.closeQuietly(inputStream);
        }
    }

    private float renderChar(char ch, boolean italic)
    {
        if (ch == ' ')
        {
            return 4.0F;
        }

        int defaultCharIndex = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000"
                .indexOf(ch);
        return defaultCharIndex != -1 && !this.unicodeFlag ? this.renderDefaultChar(defaultCharIndex, italic) : this.renderUnicodeChar(ch, italic);
    }

    private float renderDefaultChar(int ch, boolean italic)
    {
        int textureX = ch % 16 * 8;
        int textureY = ch / 16 * 8;
        int italicOffset = italic ? 1 : 0;
        this.renderEngine.bindTexture(this.locationFontTexture);
        int charPixelWidth = this.charWidth[ch];
        float renderWidth = charPixelWidth - 0.01F;
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        GL11.glTexCoord2f(textureX / 128.0F, textureY / 128.0F);
        GL11.glVertex3f(this.posX + italicOffset, this.posY, 0.0F);
        GL11.glTexCoord2f(textureX / 128.0F, (textureY + 7.99F) / 128.0F);
        GL11.glVertex3f(this.posX - italicOffset, this.posY + 7.99F, 0.0F);
        GL11.glTexCoord2f((textureX + renderWidth - 1.0F) / 128.0F, textureY / 128.0F);
        GL11.glVertex3f(this.posX + renderWidth - 1.0F + italicOffset, this.posY, 0.0F);
        GL11.glTexCoord2f((textureX + renderWidth - 1.0F) / 128.0F, (textureY + 7.99F) / 128.0F);
        GL11.glVertex3f(this.posX + renderWidth - 1.0F - italicOffset, this.posY + 7.99F, 0.0F);
        GL11.glEnd();
        return charPixelWidth;
    }

    private ResourceLocation getUnicodePageLocation(int page)
    {
        if (unicodePageLocations[page] == null)
        {
            unicodePageLocations[page] = new ResourceLocation(String.format("textures/font/unicode_page_%02x.png", page));
        }

        return unicodePageLocations[page];
    }

    private void loadGlyphTexture(int page)
    {
        this.renderEngine.bindTexture(this.getUnicodePageLocation(page));
    }

    private float renderUnicodeChar(char ch, boolean italic)
    {
        if (this.glyphWidth[ch] == 0)
        {
            return 0.0F;
        }

        int page = ch / 256;
        this.loadGlyphTexture(page);
        int startColumn = this.glyphWidth[ch] >>> 4;
        int endColumn = this.glyphWidth[ch] & 15;
        float startX = startColumn;
        float endX = endColumn + 1;
        float textureX = ch % 16 * 16 + startX;
        float textureY = (ch & 255) / 16 * 16;
        float glyphTextureWidth = endX - startX - 0.02F;
        float italicOffset = italic ? 1.0F : 0.0F;
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        GL11.glTexCoord2f(textureX / 256.0F, textureY / 256.0F);
        GL11.glVertex3f(this.posX + italicOffset, this.posY, 0.0F);
        GL11.glTexCoord2f(textureX / 256.0F, (textureY + 15.98F) / 256.0F);
        GL11.glVertex3f(this.posX - italicOffset, this.posY + 7.99F, 0.0F);
        GL11.glTexCoord2f((textureX + glyphTextureWidth) / 256.0F, textureY / 256.0F);
        GL11.glVertex3f(this.posX + glyphTextureWidth / 2.0F + italicOffset, this.posY, 0.0F);
        GL11.glTexCoord2f((textureX + glyphTextureWidth) / 256.0F, (textureY + 15.98F) / 256.0F);
        GL11.glVertex3f(this.posX + glyphTextureWidth / 2.0F - italicOffset, this.posY + 7.99F, 0.0F);
        GL11.glEnd();
        return (endX - startX) / 2.0F + 1.0F;
    }

    public int drawStringWithShadow(String text, float x, float y, int color)
    {
        return this.drawString(text, x, y, color, true);
    }

    public int drawString(String text, int x, int y, int color)
    {
        return this.drawString(text, x, y, color, false);
    }

    public int drawString(String text, float x, float y, int color, boolean dropShadow)
    {
        GlStateManager.enableAlpha();
        this.resetStyles();
        int endX;

        if (dropShadow)
        {
            endX = this.renderString(text, x + 1.0F, y + 1.0F, color, true);
            endX = Math.max(endX, this.renderString(text, x, y, color, false));
        }
        else
        {
            endX = this.renderString(text, x, y, color, false);
        }

        return endX;
    }

    private String bidiReorder(String text)
    {
        try
        {
            Bidi bidi = new Bidi(new ArabicShaping(8).shape(text), 127);
            bidi.setReorderingMode(0);
            return bidi.writeReordered(2);
        }
        catch (ArabicShapingException arabicShapingException)
        {
            return text;
        }
    }

    private void resetStyles()
    {
        this.randomStyle = false;
        this.boldStyle = false;
        this.italicStyle = false;
        this.underlineStyle = false;
        this.strikethroughStyle = false;
    }

    private void renderStringAtPos(String text, boolean shadow)
    {
        for (int index = 0; index < text.length(); index++)
        {
            char character = text.charAt(index);

            if (character == 167 && index + 1 < text.length())
            {
                int formatCodeIndex = "0123456789abcdefklmnor".indexOf(text.toLowerCase(Locale.ENGLISH).charAt(index + 1));

                if (formatCodeIndex < 16)
                {
                    this.randomStyle = false;
                    this.boldStyle = false;
                    this.strikethroughStyle = false;
                    this.underlineStyle = false;
                    this.italicStyle = false;

                    if (formatCodeIndex < 0 || formatCodeIndex > 15)
                    {
                        formatCodeIndex = 15;
                    }

                    if (shadow)
                    {
                        formatCodeIndex += 16;
                    }

                    int textColor = this.colorCode[formatCodeIndex];
                    this.textColor = textColor;
                    GlStateManager.color((textColor >> 16) / 255.0F, (textColor >> 8 & 0xFF) / 255.0F, (textColor & 0xFF) / 255.0F, this.alpha);
                }
                else if (formatCodeIndex == 16)
                {
                    this.randomStyle = true;
                }
                else if (formatCodeIndex == 17)
                {
                    this.boldStyle = true;
                }
                else if (formatCodeIndex == 18)
                {
                    this.strikethroughStyle = true;
                }
                else if (formatCodeIndex == 19)
                {
                    this.underlineStyle = true;
                }
                else if (formatCodeIndex == 20)
                {
                    this.italicStyle = true;
                }
                else if (formatCodeIndex == 21)
                {
                    this.randomStyle = false;
                    this.boldStyle = false;
                    this.strikethroughStyle = false;
                    this.underlineStyle = false;
                    this.italicStyle = false;
                    GlStateManager.color(this.red, this.blue, this.green, this.alpha);
                }

                index++;
            }
            else
            {
                int defaultCharIndex = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000"
                        .indexOf(character);

                if (this.randomStyle && defaultCharIndex != -1)
                {
                    int charWidth = this.getCharWidth(character);
                    char randomCharacter;

                    do
                    {
                        defaultCharIndex = this.fontRandom
                            .nextInt(
                                "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000"
                                .length()
                            );
                        randomCharacter = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000"
                             .charAt(defaultCharIndex);
                    }
                    while (charWidth != this.getCharWidth(randomCharacter));

                    character = randomCharacter;
                }

                float shadowOffset = this.unicodeFlag ? 0.5F : 1.0F;
                boolean isUnicodeShadow = (character == 0 || defaultCharIndex == -1 || this.unicodeFlag) && shadow;

                if (isUnicodeShadow)
                {
                    this.posX -= shadowOffset;
                    this.posY -= shadowOffset;
                }

                float charAdvance = this.renderChar(character, this.italicStyle);

                if (isUnicodeShadow)
                {
                    this.posX += shadowOffset;
                    this.posY += shadowOffset;
                }

                if (this.boldStyle)
                {
                    this.posX += shadowOffset;

                    if (isUnicodeShadow)
                    {
                        this.posX -= shadowOffset;
                        this.posY -= shadowOffset;
                    }

                    this.renderChar(character, this.italicStyle);
                    this.posX -= shadowOffset;

                    if (isUnicodeShadow)
                    {
                        this.posX += shadowOffset;
                        this.posY += shadowOffset;
                    }

                    charAdvance++;
                }

                if (this.strikethroughStyle)
                {
                    Tessellator instance = Tessellator.getInstance();
                    WorldRenderer worldRenderer = instance.getWorldRenderer();
                    GlStateManager.disableTexture2D();
                    worldRenderer.begin(7, DefaultVertexFormats.POSITION);
                    worldRenderer.pos(this.posX, this.posY + this.FONT_HEIGHT / 2, 0.0).endVertex();
                    worldRenderer.pos(this.posX + charAdvance, this.posY + this.FONT_HEIGHT / 2, 0.0).endVertex();
                    worldRenderer.pos(this.posX + charAdvance, this.posY + this.FONT_HEIGHT / 2 - 1.0F, 0.0).endVertex();
                    worldRenderer.pos(this.posX, this.posY + this.FONT_HEIGHT / 2 - 1.0F, 0.0).endVertex();
                    instance.draw();
                    GlStateManager.enableTexture2D();
                }

                if (this.underlineStyle)
                {
                    Tessellator underlineTessellator = Tessellator.getInstance();
                    WorldRenderer underlineRenderer = underlineTessellator.getWorldRenderer();
                    GlStateManager.disableTexture2D();
                    underlineRenderer.begin(7, DefaultVertexFormats.POSITION);
                    int underlineOffset = this.underlineStyle ? -1 : 0;
                    underlineRenderer.pos(this.posX + underlineOffset, this.posY + this.FONT_HEIGHT, 0.0).endVertex();
                    underlineRenderer.pos(this.posX + charAdvance, this.posY + this.FONT_HEIGHT, 0.0).endVertex();
                    underlineRenderer.pos(this.posX + charAdvance, this.posY + this.FONT_HEIGHT - 1.0F, 0.0).endVertex();
                    underlineRenderer.pos(this.posX + underlineOffset, this.posY + this.FONT_HEIGHT - 1.0F, 0.0).endVertex();
                    underlineTessellator.draw();
                    GlStateManager.enableTexture2D();
                }

                this.posX += (int)charAdvance;
            }
        }
    }

    private int renderStringAligned(String text, int x, int y, int width, int color, boolean dropShadow)
    {
        if (this.bidiFlag)
        {
            int stringWidth = this.getStringWidth(this.bidiReorder(text));
            x = x + width - stringWidth;
        }

        return this.renderString(text, x, y, color, dropShadow);
    }

    private int renderString(String text, float x, float y, int color, boolean dropShadow)
    {
        if (text == null)
        {
            return 0;
        }

        if (this.bidiFlag)
        {
            text = this.bidiReorder(text);
        }

        if ((color & -67108864) == 0)
        {
            color |= -16777216;
        }

        if (dropShadow)
        {
            color = (color & 16579836) >> 2 | color & 0xFF000000;
        }

        this.red = (color >> 16 & 0xFF) / 255.0F;
        this.blue = (color >> 8 & 0xFF) / 255.0F;
        this.green = (color & 0xFF) / 255.0F;
        this.alpha = (color >> 24 & 0xFF) / 255.0F;
        GlStateManager.color(this.red, this.blue, this.green, this.alpha);
        this.posX = x;
        this.posY = y;
        this.renderStringAtPos(text, dropShadow);
        return (int)this.posX;
    }

    public int getStringWidth(String text)
    {
        if (text == null)
        {
            return 0;
        }

        int totalWidth = 0;
        boolean isBold = false;

        for (int index = 0; index < text.length(); index++)
        {
            char character = text.charAt(index);
            int charWidth = this.getCharWidth(character);

            if (charWidth < 0 && index < text.length() - 1)
            {
                character = text.charAt(++index);

                if (character == 'l' || character == 'L')
                {
                    isBold = true;
                }
                else if (character == 'r' || character == 'R')
                {
                    isBold = false;
                }

                charWidth = 0;
            }

            totalWidth += charWidth;

            if (isBold && charWidth > 0)
            {
                totalWidth++;
            }
        }

        return totalWidth;
    }

    public int getCharWidth(char character)
    {
        if (character == 167)
        {
            return -1;
        }

        if (character == ' ')
        {
            return 4;
        }

        int defaultCharIndex = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000"
                .indexOf(character);

        if (character > 0 && defaultCharIndex != -1 && !this.unicodeFlag)
        {
            return this.charWidth[defaultCharIndex];
        }

        if (this.glyphWidth[character] != 0)
        {
            int startColumn = this.glyphWidth[character] >>> 4;
            int endColumn = this.glyphWidth[character] & 15;

            if (endColumn > 7)
            {
                endColumn = 15;
                startColumn = 0;
            }

            endColumn++;
            return (endColumn - startColumn) / 2 + 1;
        }
        else
        {
            return 0;
        }
    }

    public String trimStringToWidth(String text, int width)
    {
        return this.trimStringToWidth(text, width, false);
    }

    public String trimStringToWidth(String text, int width, boolean reverse)
    {
        StringBuilder stringBuilder = new StringBuilder();
        int currentWidth = 0;
        int startIndex = reverse ? text.length() - 1 : 0;
        int step = reverse ? -1 : 1;
        boolean isFormatCodeNext = false;
        boolean isBold = false;

        for (int index = startIndex; index >= 0 && index < text.length() && currentWidth < width; index += step)
        {
            char character = text.charAt(index);
            int charWidth = this.getCharWidth(character);

            if (isFormatCodeNext)
            {
                isFormatCodeNext = false;

                if (character == 'l' || character == 'L')
                {
                    isBold = true;
                }
                else if (character == 'r' || character == 'R')
                {
                    isBold = false;
                }
            }
            else if (charWidth < 0)
            {
                isFormatCodeNext = true;
            }
            else
            {
                currentWidth += charWidth;

                if (isBold)
                {
                    currentWidth++;
                }
            }

            if (currentWidth > width)
            {
                break;
            }

            if (reverse)
            {
                stringBuilder.insert(0, character);
            }
            else
            {
                stringBuilder.append(character);
            }
        }

        return stringBuilder.toString();
    }

    private String trimStringNewline(String text)
    {
        while (text != null && text.endsWith("\n"))
        {
            text = text.substring(0, text.length() - 1);
        }

        return text;
    }

    public void drawSplitString(String str, int x, int y, int wrapWidth, int textColor)
    {
        this.resetStyles();
        this.textColor = textColor;
        str = this.trimStringNewline(str);
        this.renderSplitString(str, x, y, wrapWidth, false);
    }

    private void renderSplitString(String str, int x, int y, int wrapWidth, boolean addShadow)
    {
        for (String text : this.listFormattedStringToWidth(str, wrapWidth))
        {
            this.renderStringAligned(text, x, y, wrapWidth, this.textColor, addShadow);
            y += this.FONT_HEIGHT;
        }
    }

    public int splitStringWidth(String str, int maxLength)
    {
        return this.FONT_HEIGHT * this.listFormattedStringToWidth(str, maxLength).size();
    }

    public void setUnicodeFlag(boolean unicodeFlagIn)
    {
        this.unicodeFlag = unicodeFlagIn;
    }

    public boolean getUnicodeFlag()
    {
        return this.unicodeFlag;
    }

    public void setBidiFlag(boolean bidiFlagIn)
    {
        this.bidiFlag = bidiFlagIn;
    }

    public List<String> listFormattedStringToWidth(String str, int wrapWidth)
    {
        return Arrays.asList(this.wrapFormattedStringToWidth(str, wrapWidth).split("\n"));
    }

    String wrapFormattedStringToWidth(String str, int wrapWidth)
    {
        int lineLength = this.sizeStringToWidth(str, wrapWidth);

        if (str.length() <= lineLength)
        {
            return str;
        }

        String text = str.substring(0, lineLength);
        char breakChar = str.charAt(lineLength);
        boolean isWhitespaceBreak = breakChar == ' ' || breakChar == '\n';
        String remainingText = getFormatFromString(text) + str.substring(lineLength + (isWhitespaceBreak ? 1 : 0));
        return text + "\n" + this.wrapFormattedStringToWidth(remainingText, wrapWidth);
    }

    private int sizeStringToWidth(String str, int wrapWidth)
    {
        int textLength = str.length();
        int lineWidth = 0;
        int charIndex = 0;
        int lastSpaceIndex = -1;
        boolean isBold = false;

        while (charIndex < textLength)
        {
            char character = str.charAt(charIndex);

            switch (character)
            {
                case '\n':
                    charIndex--;
                    break;

                case ' ':
                    lastSpaceIndex = charIndex;

                default:
                    lineWidth += this.getCharWidth(character);

                    if (isBold)
                    {
                        lineWidth++;
                    }

                    break;

                case '\u00a7':
                    if (charIndex < textLength - 1)
                    {
                        char colorChar = str.charAt(++charIndex);

                        if (colorChar == 'l' || colorChar == 'L')
                        {
                            isBold = true;
                        }
                        else if (colorChar == 'r' || colorChar == 'R' || isFormatColor(colorChar))
                        {
                            isBold = false;
                        }
                    }
            }

            if (character == '\n')
            {
                lastSpaceIndex = ++charIndex;
                break;
            }

            if (lineWidth > wrapWidth)
            {
                break;
            }

            charIndex++;
        }

        return charIndex != textLength && lastSpaceIndex != -1 && lastSpaceIndex < charIndex ? lastSpaceIndex : charIndex;
    }

    private static boolean isFormatColor(char colorChar)
    {
        return colorChar >= '0' && colorChar <= '9' || colorChar >= 'a' && colorChar <= 'f' || colorChar >= 'A' && colorChar <= 'F';
    }

    private static boolean isFormatSpecial(char formatChar)
    {
        return formatChar >= 'k' && formatChar <= 'o' || formatChar >= 'K' && formatChar <= 'O' || formatChar == 'r' || formatChar == 'R';
    }

    public static String getFormatFromString(String text)
    {
        String string = "";
        int sectionIndex = -1;
        int textLength = text.length();

        while ((sectionIndex = text.indexOf(167, sectionIndex + 1)) != -1)
        {
            if (sectionIndex < textLength - 1)
            {
                char colorChar = text.charAt(sectionIndex + 1);

                if (isFormatColor(colorChar))
                {
                    string = "\u00a7" + colorChar;
                }
                else if (isFormatSpecial(colorChar))
                {
                    string = string + "\u00a7" + colorChar;
                }
            }
        }

        return string;
    }

    public boolean getBidiFlag()
    {
        return this.bidiFlag;
    }

    public int getColorCode(char character)
    {
        return this.colorCode["0123456789abcdef".indexOf(character)];
    }
}
