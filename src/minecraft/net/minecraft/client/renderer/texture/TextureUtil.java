package net.minecraft.client.renderer.texture;

import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;
import java.nio.IntBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL12;

public class TextureUtil
{
    private static final Logger logger = LogManager.getLogger();
    private static final IntBuffer dataBuffer = GLAllocation.createDirectIntBuffer(4194304);
    public static final DynamicTexture missingTexture = new DynamicTexture(16, 16);
    public static final int[] missingTextureData = missingTexture.getTextureData();
    private static final int[] mipmapBuffer;

    public static int glGenTextures()
    {
        return GlStateManager.generateTexture();
    }

    public static void deleteTexture(int textureId)
    {
        GlStateManager.deleteTexture(textureId);
    }

    public static int uploadTextureImage(int textureId, BufferedImage texture)
    {
        return uploadTextureImageAllocate(textureId, texture, false, false);
    }

    public static void uploadTexture(int textureId, int[] ints, int width, int height)
    {
        bindTexture(textureId);
        uploadTextureSub(0, ints, width, height, 0, 0, false, false, false);
    }

    public static int[][] generateMipmapData(int mipmapLevels, int width, int[][] intsArray)
    {
        int[][] aint = new int[mipmapLevels + 1][];
        aint[0] = intsArray[0];

        if (mipmapLevels > 0)
        {
            boolean hasTransparentPixel = false;

            for (int index = 0; index < intsArray.length; index++)
            {
                if (intsArray[0][index] >> 24 == 0)
                {
                    hasTransparentPixel = true;
                    break;
                }
            }

            for (int mipLevel = 1; mipLevel <= mipmapLevels; mipLevel++)
            {
                if (intsArray[mipLevel] != null)
                {
                    aint[mipLevel] = intsArray[mipLevel];
                }
                else
                {
                    int[] ints = aint[mipLevel - 1];
                    int[] levelData = new int[ints.length >> 2];
                    int levelWidth = width >> mipLevel;
                    int levelHeight = levelData.length / levelWidth;
                    int sourceWidth = levelWidth << 1;

                    for (int pixelX = 0; pixelX < levelWidth; pixelX++)
                    {
                        for (int pixelY = 0; pixelY < levelHeight; pixelY++)
                        {
                            int sourceIndex = 2 * (pixelX + pixelY * sourceWidth);
                            levelData[pixelX + pixelY * levelWidth] = blendColors(ints[sourceIndex + 0], ints[sourceIndex + 1], ints[sourceIndex + 0 + sourceWidth], ints[sourceIndex + 1 + sourceWidth], hasTransparentPixel);
                        }
                    }

                    aint[mipLevel] = levelData;
                }
            }
        }

        return aint;
    }

    private static int blendColors(int topLeftColor, int topRightColor, int bottomLeftColor, int bottomRightColor, boolean hasTransparency)
    {
        if (!hasTransparency)
        {
            int blendedAlpha = blendColorComponent(topLeftColor, topRightColor, bottomLeftColor, bottomRightColor, 24);
            int blendedRed = blendColorComponent(topLeftColor, topRightColor, bottomLeftColor, bottomRightColor, 16);
            int blendedGreen = blendColorComponent(topLeftColor, topRightColor, bottomLeftColor, bottomRightColor, 8);
            int blendedBlue = blendColorComponent(topLeftColor, topRightColor, bottomLeftColor, bottomRightColor, 0);
            return blendedAlpha << 24 | blendedRed << 16 | blendedGreen << 8 | blendedBlue;
        }

        mipmapBuffer[0] = topLeftColor;
        mipmapBuffer[1] = topRightColor;
        mipmapBuffer[2] = bottomLeftColor;
        mipmapBuffer[3] = bottomRightColor;
        float linearAlpha = 0.0F;
        float linearRed = 0.0F;
        float linearGreen = 0.0F;
        float linearBlue = 0.0F;

        for (int index = 0; index < 4; index++)
        {
            if (mipmapBuffer[index] >> 24 != 0)
            {
                linearAlpha += (float)Math.pow((mipmapBuffer[index] >> 24 & 0xFF) / 255.0F, 2.2);
                linearRed += (float)Math.pow((mipmapBuffer[index] >> 16 & 0xFF) / 255.0F, 2.2);
                linearGreen += (float)Math.pow((mipmapBuffer[index] >> 8 & 0xFF) / 255.0F, 2.2);
                linearBlue += (float)Math.pow((mipmapBuffer[index] >> 0 & 0xFF) / 255.0F, 2.2);
            }
        }

        linearAlpha /= 4.0F;
        linearRed /= 4.0F;
        linearGreen /= 4.0F;
        linearBlue /= 4.0F;
        int alpha = (int)(Math.pow(linearAlpha, 0.45454545454545453) * 255.0);
        int red = (int)(Math.pow(linearRed, 0.45454545454545453) * 255.0);
        int green = (int)(Math.pow(linearGreen, 0.45454545454545453) * 255.0);
        int blue = (int)(Math.pow(linearBlue, 0.45454545454545453) * 255.0);

        if (alpha < 96)
        {
            alpha = 0;
        }

        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    private static int blendColorComponent(int topLeftColor, int topRightColor, int bottomLeftColor, int bottomRightColor, int componentShift)
    {
        float topLeftLinear = (float)Math.pow((topLeftColor >> componentShift & 0xFF) / 255.0F, 2.2);
        float topRightLinear = (float)Math.pow((topRightColor >> componentShift & 0xFF) / 255.0F, 2.2);
        float bottomLeftLinear = (float)Math.pow((bottomLeftColor >> componentShift & 0xFF) / 255.0F, 2.2);
        float bottomRightLinear = (float)Math.pow((bottomRightColor >> componentShift & 0xFF) / 255.0F, 2.2);
        float averageComponent = (float)Math.pow((topLeftLinear + topRightLinear + bottomLeftLinear + bottomRightLinear) * 0.25, 0.45454545454545453);
        return (int)(averageComponent * 255.0);
    }

    public static void uploadTextureMipmap(
        int[][] intsArray, int width, int height, int originX, int originY, boolean blur, boolean clamp
    )
    {
        for (int index = 0; index < intsArray.length; index++)
        {
            int[] ints = intsArray[index];
            uploadTextureSub(index, ints, width >> index, height >> index, originX >> index, originY >> index, blur, clamp, intsArray.length > 1);
        }
    }

    private static void uploadTextureSub(
        int mipLevel,
        int[] ints,
        int width,
        int height,
        int originX,
        int originY,
        boolean blur,
        boolean clamp,
        boolean mipmap
    )
    {
        int maxRowsPerUpload = 4194304 / width;
        setTextureBlurMipmap(blur, mipmap);
        setTextureClamped(clamp);
        int uploadedPixels = 0;

        while (uploadedPixels < width * height)
        {
            int startRow = uploadedPixels / width;
            int rowCount = Math.min(maxRowsPerUpload, height - startRow);
            int chunkPixelCount = width * rowCount;
            copyToBufferPos(ints, uploadedPixels, chunkPixelCount);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, mipLevel, originX, originY + startRow, width, rowCount, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, dataBuffer);
            uploadedPixels += width * rowCount;
        }
    }

    public static int uploadTextureImageAllocate(int textureId, BufferedImage texture, boolean blur, boolean clamp)
    {
        allocateTexture(textureId, texture.getWidth(), texture.getHeight());
        return uploadTextureImageSub(textureId, texture, 0, 0, blur, clamp);
    }

    public static void allocateTexture(int textureId, int width, int height)
    {
        allocateTextureImpl(textureId, 0, width, height);
    }

    public static void allocateTextureImpl(int glTextureId, int mipmapLevels, int width, int height)
    {
        deleteTexture(glTextureId);
        bindTexture(glTextureId);

        if (mipmapLevels >= 0)
        {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, mipmapLevels);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MIN_LOD, 0.0F);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LOD, mipmapLevels);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_LOD_BIAS, 0.0F);
        }

        for (int index = 0; index <= mipmapLevels; index++)
        {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, index, GL11.GL_RGBA, width >> index, height >> index, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer)null);
        }
    }

    public static int uploadTextureImageSub(int textureId, BufferedImage bufferedImage, int originX, int originY, boolean blur, boolean clamp)
    {
        bindTexture(textureId);
        uploadTextureImageSubImpl(bufferedImage, originX, originY, blur, clamp);
        return textureId;
    }

    private static void uploadTextureImageSubImpl(BufferedImage bufferedImage, int originX, int originY, boolean blur, boolean clamp)
    {
        int width = bufferedImage.getWidth();
        int height = bufferedImage.getHeight();
        int maxRowsPerUpload = 4194304 / width;
        int[] ints = new int[maxRowsPerUpload * width];
        setTextureBlurred(blur);
        setTextureClamped(clamp);

        for (int index = 0; index < width * height; index += width * maxRowsPerUpload)
        {
            int startRow = index / width;
            int rowCount = Math.min(maxRowsPerUpload, height - startRow);
            int chunkPixelCount = width * rowCount;
            bufferedImage.getRGB(0, startRow, width, rowCount, ints, 0, width);
            copyToBuffer(ints, chunkPixelCount);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, originX, originY + startRow, width, rowCount, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, dataBuffer);
        }
    }

    private static void setTextureClamped(boolean clamp)
    {
        if (clamp)
        {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        }
        else
        {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        }
    }

    private static void setTextureBlurred(boolean blur)
    {
        setTextureBlurMipmap(blur, false);
    }

    private static void setTextureBlurMipmap(boolean blur, boolean mipmap)
    {
        if (blur)
        {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mipmap ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
        else
        {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mipmap ? GL11.GL_NEAREST_MIPMAP_LINEAR : GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        }
    }

    private static void copyToBuffer(int[] ints, int pixelCount)
    {
        copyToBufferPos(ints, 0, pixelCount);
    }

    private static void copyToBufferPos(int[] ints, int startIndex, int pixelCount)
    {
        int[] uploadData = ints;

        if (Minecraft.getMinecraft().gameSettings.anaglyph)
        {
            uploadData = updateAnaglyph(ints);
        }

        ((Buffer)dataBuffer).clear();
        dataBuffer.put(uploadData, startIndex, pixelCount);
        ((Buffer)dataBuffer).position(0).limit(pixelCount);
    }

    static void bindTexture(int texture)
    {
        GlStateManager.bindTexture(texture);
    }

    public static int[] readImageData(IResourceManager resourceManager, ResourceLocation imageLocation) throws IOException
    {
        BufferedImage bufferedImage = readBufferedImage(resourceManager.getResource(imageLocation).getInputStream());
        int width = bufferedImage.getWidth();
        int height = bufferedImage.getHeight();
        int[] ints = new int[width * height];
        bufferedImage.getRGB(0, 0, width, height, ints, 0, width);
        return ints;
    }

    /**
     * Read an image and close the stream. Gray PNGs (26.3 stores stone, bedrock, unknown_server.png
     * and many more that way) come back as sRGB ARGB: ImageIO decodes them into a linear gray color
     * space, so getRGB would return them far lighter than they are.
     *
     * Parameters:
     *     Mandatory:
     *         - imageStream (InputStream): The encoded image; closed afterwards.
     * Returns:
     *     BufferedImage: The image, or null when ImageIO has no reader for it.
     * Raises:
     *     IOException: The stream cannot be read.
     */
    public static BufferedImage readBufferedImage(InputStream imageStream) throws IOException
    {
        try
        {
            BufferedImage image = ImageIO.read(imageStream);
            return image == null || image.getColorModel().getColorSpace().getType() != ColorSpace.TYPE_GRAY ? image : grayToArgb(image);
        }
        finally
        {
            IOUtils.closeQuietly(imageStream);
        }
    }

    /**
     * Copy a gray image sample by sample into ARGB, taking the samples as the sRGB values the PNG holds.
     *
     * Parameters:
     *     Mandatory:
     *         - image (BufferedImage): A gray or gray and alpha image, 8 or 16 bits per sample.
     * Returns:
     *     BufferedImage: A TYPE_INT_ARGB copy.
     */
    private static BufferedImage grayToArgb(BufferedImage image)
    {
        Raster raster = image.getRaster();
        int maxSample = (1 << raster.getSampleModel().getSampleSize(0)) - 1;
        boolean hasAlpha = raster.getNumBands() == 2;
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = new int[width * height];

        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width; x++)
            {
                int gray = raster.getSample(x, y, 0) * 255 / maxSample;
                int alpha = hasAlpha ? raster.getSample(x, y, 1) * 255 / maxSample : 255;
                pixels[y * width + x] = alpha << 24 | gray * 0x010101;
            }
        }

        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }

    public static int[] updateAnaglyph(int[] ints)
    {
        int[] anaglyphData = new int[ints.length];

        for (int index = 0; index < ints.length; index++)
        {
            anaglyphData[index] = anaglyphColor(ints[index]);
        }

        return anaglyphData;
    }

    public static int anaglyphColor(int color)
    {
        int alpha = color >> 24 & 0xFF;
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        int anaglyphRed = (red * 30 + green * 59 + blue * 11) / 100;
        int anaglyphGreen = (red * 30 + green * 70) / 100;
        int anaglyphBlue = (red * 30 + blue * 70) / 100;
        return alpha << 24 | anaglyphRed << 16 | anaglyphGreen << 8 | anaglyphBlue;
    }

    public static void processPixelValues(int[] ints, int width, int height)
    {
        int[] rowBuffer = new int[width];
        int halfHeight = height / 2;

        for (int index = 0; index < halfHeight; index++)
        {
            System.arraycopy(ints, index * width, rowBuffer, 0, width);
            System.arraycopy(ints, (height - 1 - index) * width, ints, index * width, width);
            System.arraycopy(rowBuffer, 0, ints, (height - 1 - index) * width, width);
        }
    }

    static
    {
        int blackColor = -16777216;
        int magentaColor = -524040;
        int[] ints = new int[] {-524040, -524040, -524040, -524040, -524040, -524040, -524040, -524040};
        int[] blackRow = new int[] {-16777216, -16777216, -16777216, -16777216, -16777216, -16777216, -16777216, -16777216};
        int length = ints.length;

        for (int index = 0; index < 16; index++)
        {
            System.arraycopy(index < length ? ints : blackRow, 0, missingTextureData, 16 * index, length);
            System.arraycopy(index < length ? blackRow : ints, 0, missingTextureData, 16 * index + length, length);
        }

        missingTexture.updateDynamicTexture();
        mipmapBuffer = new int[4];
    }
}
