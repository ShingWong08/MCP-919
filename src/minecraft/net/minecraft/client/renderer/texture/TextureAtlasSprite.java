package net.minecraft.client.renderer.texture;

import com.google.common.collect.Lists;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.Callable;
import net.minecraft.client.resources.data.AnimationFrame;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;

public class TextureAtlasSprite
{
    private final String iconName;
    protected List<int[][]> framesTextureData = Lists.newArrayList();
    protected int[][] interpolatedFrameData;
    private AnimationMetadataSection animationMetadata;
    protected boolean rotated;
    protected int originX;
    protected int originY;
    protected int width;
    protected int height;
    private float minU;
    private float maxU;
    private float minV;
    private float maxV;
    protected int frameCounter;
    protected int tickCounter;
    private static String locationNameClock = "builtin/clock";
    private static String locationNameCompass = "builtin/compass";

    protected TextureAtlasSprite(String spriteName)
    {
        this.iconName = spriteName;
    }

    protected static TextureAtlasSprite makeAtlasSprite(ResourceLocation spriteResourceLocation)
    {
        String iconName = spriteResourceLocation.toString();

        if (locationNameClock.equals(iconName))
        {
            return new TextureClock(iconName);
        }
        else
        {
            return locationNameCompass.equals(iconName) ? new TextureCompass(iconName) : new TextureAtlasSprite(iconName);
        }
    }

    public static void setLocationNameClock(String clockName)
    {
        locationNameClock = clockName;
    }

    public static void setLocationNameCompass(String compassName)
    {
        locationNameCompass = compassName;
    }

    public void initSprite(int inX, int inY, int originInX, int originInY, boolean rotatedIn)
    {
        this.originX = originInX;
        this.originY = originInY;
        this.rotated = rotatedIn;
        float paddingU = (float)(0.01F / inX);
        float paddingV = (float)(0.01F / inY);
        this.minU = originInX / (float)inX + paddingU;
        this.maxU = (originInX + this.width) / (float)inX - paddingU;
        this.minV = (float)originInY / inY + paddingV;
        this.maxV = (float)(originInY + this.height) / inY - paddingV;
    }

    public void copyFrom(TextureAtlasSprite atlasSpirit)
    {
        this.originX = atlasSpirit.originX;
        this.originY = atlasSpirit.originY;
        this.width = atlasSpirit.width;
        this.height = atlasSpirit.height;
        this.rotated = atlasSpirit.rotated;
        this.minU = atlasSpirit.minU;
        this.maxU = atlasSpirit.maxU;
        this.minV = atlasSpirit.minV;
        this.maxV = atlasSpirit.maxV;
    }

    public int getOriginX()
    {
        return this.originX;
    }

    public int getOriginY()
    {
        return this.originY;
    }

    public int getIconWidth()
    {
        return this.width;
    }

    public int getIconHeight()
    {
        return this.height;
    }

    public float getMinU()
    {
        return this.minU;
    }

    public float getMaxU()
    {
        return this.maxU;
    }

    public float getInterpolatedU(double u)
    {
        float spanU = this.maxU - this.minU;
        return this.minU + spanU * (float)u / 16.0F;
    }

    public float getMinV()
    {
        return this.minV;
    }

    public float getMaxV()
    {
        return this.maxV;
    }

    public float getInterpolatedV(double v)
    {
        float spanV = this.maxV - this.minV;
        return this.minV + spanV * ((float)v / 16.0F);
    }

    public String getIconName()
    {
        return this.iconName;
    }

    public void updateAnimation()
    {
        this.tickCounter++;

        if (this.tickCounter >= this.animationMetadata.getFrameTimeSingle(this.frameCounter))
        {
            int frameIndex = this.animationMetadata.getFrameIndex(this.frameCounter);
            int frameCount = this.animationMetadata.getFrameCount() == 0 ? this.framesTextureData.size() : this.animationMetadata.getFrameCount();
            this.frameCounter = (this.frameCounter + 1) % frameCount;
            this.tickCounter = 0;
            int nextFrameIndex = this.animationMetadata.getFrameIndex(this.frameCounter);

            if (frameIndex != nextFrameIndex && nextFrameIndex >= 0 && nextFrameIndex < this.framesTextureData.size())
            {
                TextureUtil.uploadTextureMipmap(
                    this.framesTextureData.get(nextFrameIndex), this.width, this.height, this.originX, this.originY, false, false
                );
            }
        }
        else if (this.animationMetadata.isInterpolate())
        {
            this.updateAnimationInterpolated();
        }
    }

    private void updateAnimationInterpolated()
    {
        double currentFrameWeight = 1.0 - (double)this.tickCounter / this.animationMetadata.getFrameTimeSingle(this.frameCounter);
        int frameIndex = this.animationMetadata.getFrameIndex(this.frameCounter);
        int frameCount = this.animationMetadata.getFrameCount() == 0 ? this.framesTextureData.size() : this.animationMetadata.getFrameCount();
        int nextFrameIndex = this.animationMetadata.getFrameIndex((this.frameCounter + 1) % frameCount);

        if (frameIndex != nextFrameIndex && nextFrameIndex >= 0 && nextFrameIndex < this.framesTextureData.size())
        {
            int[][] aint = this.framesTextureData.get(frameIndex);
            int[][] aint1 = this.framesTextureData.get(nextFrameIndex);

            if (this.interpolatedFrameData == null || this.interpolatedFrameData.length != aint.length)
            {
                this.interpolatedFrameData = new int[aint.length][];
            }

            for (int index = 0; index < aint.length; index++)
            {
                if (this.interpolatedFrameData[index] == null)
                {
                    this.interpolatedFrameData[index] = new int[aint[index].length];
                }

                if (index < aint1.length && aint1[index].length == aint[index].length)
                {
                    for (int pixelIndex = 0; pixelIndex < aint[index].length; pixelIndex++)
                    {
                        int currentPixel = aint[index][pixelIndex];
                        int nextPixel = aint1[index][pixelIndex];
                        int blendedRed = (int)(((currentPixel & 0xFF0000) >> 16) * currentFrameWeight + ((nextPixel & 0xFF0000) >> 16) * (1.0 - currentFrameWeight));
                        int blendedGreen = (int)(((currentPixel & 0xFF00) >> 8) * currentFrameWeight + ((nextPixel & 0xFF00) >> 8) * (1.0 - currentFrameWeight));
                        int blendedBlue = (int)((currentPixel & 0xFF) * currentFrameWeight + (nextPixel & 0xFF) * (1.0 - currentFrameWeight));
                        this.interpolatedFrameData[index][pixelIndex] = currentPixel & 0xFF000000 | blendedRed << 16 | blendedGreen << 8 | blendedBlue;
                    }
                }
            }

            TextureUtil.uploadTextureMipmap(this.interpolatedFrameData, this.width, this.height, this.originX, this.originY, false, false);
        }
    }

    public int[][] getFrameTextureData(int index)
    {
        return this.framesTextureData.get(index);
    }

    public int getFrameCount()
    {
        return this.framesTextureData.size();
    }

    public void setIconWidth(int newWidth)
    {
        this.width = newWidth;
    }

    public void setIconHeight(int newHeight)
    {
        this.height = newHeight;
    }

    public void loadSprite(BufferedImage[] images, AnimationMetadataSection meta) throws IOException
    {
        this.resetSprite();
        int width = images[0].getWidth();
        int height = images[0].getHeight();
        this.width = width;
        this.height = height;
        int[][] aint = new int[images.length][];

        for (int index = 0; index < images.length; index++)
        {
            BufferedImage bufferedImage = images[index];

            if (bufferedImage != null)
            {
                if (index > 0 && (bufferedImage.getWidth() != width >> index || bufferedImage.getHeight() != height >> index))
                {
                    throw new RuntimeException(
                        String.format(
                            "Unable to load miplevel: %d, image is size: %dx%d, expected %dx%d",
                            index,
                            bufferedImage.getWidth(),
                            bufferedImage.getHeight(),
                            width >> index,
                            height >> index
                        )
                    );
                }

                aint[index] = new int[bufferedImage.getWidth() * bufferedImage.getHeight()];
                bufferedImage.getRGB(0, 0, bufferedImage.getWidth(), bufferedImage.getHeight(), aint[index], 0, bufferedImage.getWidth());
            }
        }

        if (meta == null)
        {
            if (height != width)
            {
                throw new RuntimeException("broken aspect ratio and not an animation");
            }

            this.framesTextureData.add(aint);
        }
        else
        {
            int frameCount = height / width;
            int rows = width;
            int columns = width;
            this.height = this.width;

            if (meta.getFrameCount() > 0)
            {
                for (int frameIndex : meta.getFrameIndexSet())
                {
                    if (frameIndex >= frameCount)
                    {
                        throw new RuntimeException("invalid frameindex " + frameIndex);
                    }

                    this.allocateFrameTextureData(frameIndex);
                    this.framesTextureData.set(frameIndex, getFrameTextureData(aint, rows, columns, frameIndex));
                }

                this.animationMetadata = meta;
            }
            else
            {
                List<AnimationFrame> list = Lists.newArrayList();

                for (int frameNumber = 0; frameNumber < frameCount; frameNumber++)
                {
                    this.framesTextureData.add(getFrameTextureData(aint, rows, columns, frameNumber));
                    list.add(new AnimationFrame(frameNumber, -1));
                }

                this.animationMetadata = new AnimationMetadataSection(
                    list, this.width, this.height, meta.getFrameTime(), meta.isInterpolate()
                );
            }
        }
    }

    public void generateMipmaps(int level)
    {
        List<int[][]> list = Lists.newArrayList();

        for (int index = 0; index < this.framesTextureData.size(); index++)
        {
            final int[][] aint = this.framesTextureData.get(index);

            if (aint != null)
            {
                try
                {
                    list.add(TextureUtil.generateMipmapData(level, this.width, aint));
                }
                catch (Throwable throwable)
                {
                    CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Generating mipmaps for frame");
                    CrashReportCategory crashReportCategory = crashReport.makeCategory("Frame being iterated");
                    crashReportCategory.addCrashSection("Frame index", index);
                    crashReportCategory.addCrashSectionCallable("Frame sizes", new Callable<String>()
                    {
                        public String call() throws Exception
                        {
                            StringBuilder stringBuilder = new StringBuilder();

                            for (int[] ints : aint)
                            {
                                if (stringBuilder.length() > 0)
                                {
                                    stringBuilder.append(", ");
                                }

                                stringBuilder.append(ints == null ? "null" : ints.length);
                            }

                            return stringBuilder.toString();
                        }
                    });
                    throw new ReportedException(crashReport);
                }
            }
        }

        this.setFramesTextureData(list);
    }

    private void allocateFrameTextureData(int index)
    {
        if (this.framesTextureData.size() <= index)
        {
            for (int slotIndex = this.framesTextureData.size(); slotIndex <= index; slotIndex++)
            {
                this.framesTextureData.add(null);
            }
        }
    }

    private static int[][] getFrameTextureData(int[][] data, int rows, int columns, int frameIndex)
    {
        int[][] aint = new int[data.length][];

        for (int index = 0; index < data.length; index++)
        {
            int[] ints = data[index];

            if (ints != null)
            {
                aint[index] = new int[(rows >> index) * (columns >> index)];
                System.arraycopy(ints, frameIndex * aint[index].length, aint[index], 0, aint[index].length);
            }
        }

        return aint;
    }

    public void clearFramesTextureData()
    {
        this.framesTextureData.clear();
    }

    public boolean hasAnimationMetadata()
    {
        return this.animationMetadata != null;
    }

    public void setFramesTextureData(List<int[][]> newFramesTextureData)
    {
        this.framesTextureData = newFramesTextureData;
    }

    private void resetSprite()
    {
        this.animationMetadata = null;
        this.setFramesTextureData(Lists.newArrayList());
        this.frameCounter = 0;
        this.tickCounter = 0;
    }

    @Override
    public String toString()
    {
        return "TextureAtlasSprite{name='"
               + this.iconName
               + '\''
               + ", frameCount="
               + this.framesTextureData.size()
               + ", rotated="
               + this.rotated
               + ", x="
               + this.originX
               + ", y="
               + this.originY
               + ", height="
               + this.height
               + ", width="
               + this.width
               + ", u0="
               + this.minU
               + ", u1="
               + this.maxU
               + ", v0="
               + this.minV
               + ", v1="
               + this.maxV
               + '}';
    }
}
