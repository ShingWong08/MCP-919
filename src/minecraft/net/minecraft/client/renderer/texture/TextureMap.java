package net.minecraft.client.renderer.texture;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.Callable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.StitcherException;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.client.resources.data.TextureMetadataSection;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class TextureMap extends AbstractTexture implements ITickableTextureObject
{
    private static final Logger logger = LogManager.getLogger();
    public static final ResourceLocation LOCATION_MISSING_TEXTURE = new ResourceLocation("missingno");
    public static final ResourceLocation locationBlocksTexture = new ResourceLocation("textures/atlas/blocks.png");
    private final List<TextureAtlasSprite> listAnimatedSprites = Lists.newArrayList();
    private final Map<String, TextureAtlasSprite> mapRegisteredSprites = Maps.newHashMap();
    private final Map<String, TextureAtlasSprite> mapUploadedSprites = Maps.newHashMap();
    private final String basePath;
    private final IIconCreator iconCreator;
    private int mipmapLevels;
    private final TextureAtlasSprite missingImage = new TextureAtlasSprite("missingno");

    public TextureMap(String basePathIn)
    {
        this(basePathIn, null);
    }

    public TextureMap(String basePathIn, IIconCreator iconCreatorIn)
    {
        this.basePath = basePathIn;
        this.iconCreator = iconCreatorIn;
    }

    private void initMissingImage()
    {
        int[] missingTextureData = TextureUtil.missingTextureData;
        this.missingImage.setIconWidth(16);
        this.missingImage.setIconHeight(16);
        int[][] aint1 = new int[this.mipmapLevels + 1][];
        aint1[0] = missingTextureData;
        this.missingImage.setFramesTextureData(Lists.newArrayList(new int[][][] {aint1}));
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) throws IOException
    {
        if (this.iconCreator != null)
        {
            this.loadSprites(resourceManager, this.iconCreator);
        }
    }

    public void loadSprites(IResourceManager resourceManager, IIconCreator iconCreatorIn)
    {
        this.mapRegisteredSprites.clear();
        iconCreatorIn.registerSprites(this);
        this.initMissingImage();
        this.deleteGlTexture();
        this.loadTextureAtlas(resourceManager);
    }

    public void loadTextureAtlas(IResourceManager resourceManager)
    {
        int glMaximumTextureSize = Minecraft.getGLMaximumTextureSize();
        Stitcher stitcher = new Stitcher(glMaximumTextureSize, glMaximumTextureSize, true, 0, this.mipmapLevels);
        this.mapUploadedSprites.clear();
        this.listAnimatedSprites.clear();
        int smallestSpriteSize = Integer.MAX_VALUE;
        int mipSizeLimit = 1 << this.mipmapLevels;

        for (Entry<String, TextureAtlasSprite> entry : this.mapRegisteredSprites.entrySet())
        {
            TextureAtlasSprite value = entry.getValue();
            ResourceLocation resourceLocation = new ResourceLocation(value.getIconName());
            ResourceLocation spriteFileLocation = this.completeResourceLocation(resourceLocation, 0);

            try
            {
                IResource resource = resourceManager.getResource(spriteFileLocation);
                BufferedImage[] bufferedImages = new BufferedImage[1 + this.mipmapLevels];
                bufferedImages[0] = TextureUtil.readBufferedImage(resource.getInputStream());
                TextureMetadataSection metadata = resource.getMetadata("texture");

                if (metadata != null)
                {
                    List<Integer> listMipmaps = metadata.getListMipmaps();

                    if (!listMipmaps.isEmpty())
                    {
                        int width = bufferedImages[0].getWidth();
                        int height = bufferedImages[0].getHeight();

                        if (MathHelper.roundUpToPowerOfTwo(width) != width || MathHelper.roundUpToPowerOfTwo(height) != height)
                        {
                            throw new RuntimeException("Unable to load extra miplevels, source-texture is not power of two");
                        }
                    }

                    for (int mipLevel : listMipmaps)
                    {
                        if (mipLevel > 0 && mipLevel < bufferedImages.length - 1 && bufferedImages[mipLevel] == null)
                        {
                            ResourceLocation mipmapLocation = this.completeResourceLocation(resourceLocation, mipLevel);

                            try
                            {
                                bufferedImages[mipLevel] = TextureUtil.readBufferedImage(resourceManager.getResource(mipmapLocation).getInputStream());
                            }
                            catch (IOException ioException)
                            {
                                logger.error("Unable to load miplevel {} from: {}", mipLevel, mipmapLocation, ioException);
                            }
                        }
                    }
                }

                AnimationMetadataSection animationMetadata = resource.getMetadata("animation");
                value.loadSprite(bufferedImages, animationMetadata);
            }
            catch (RuntimeException runtimeException)
            {
                logger.error("Unable to parse metadata from " + spriteFileLocation, runtimeException);
                continue;
            }
            catch (IOException spriteLoadException)
            {
                logger.error("Using missing texture, unable to load " + spriteFileLocation, spriteLoadException);
                continue;
            }

            smallestSpriteSize = Math.min(smallestSpriteSize, Math.min(value.getIconWidth(), value.getIconHeight()));
            int spriteMipSize = Math.min(Integer.lowestOneBit(value.getIconWidth()), Integer.lowestOneBit(value.getIconHeight()));

            if (spriteMipSize < mipSizeLimit)
            {
                logger.warn(
                    "Texture {} with size {}x{} limits mip level from {} to {}",
                    spriteFileLocation,
                    value.getIconWidth(),
                    value.getIconHeight(),
                    MathHelper.calculateLogBaseTwo(mipSizeLimit),
                    MathHelper.calculateLogBaseTwo(spriteMipSize)
                );
                mipSizeLimit = spriteMipSize;
            }

            stitcher.addSprite(value);
        }

        int minPowerOfTwo = Math.min(smallestSpriteSize, mipSizeLimit);
        int mipmapLevels = MathHelper.calculateLogBaseTwo(minPowerOfTwo);

        if (mipmapLevels < this.mipmapLevels)
        {
            logger.warn("{}: dropping miplevel from {} to {}, because of minimum power of two: {}", this.basePath, this.mipmapLevels, mipmapLevels, minPowerOfTwo);
            this.mipmapLevels = mipmapLevels;
        }

        for (final TextureAtlasSprite textureAtlasSprite : this.mapRegisteredSprites.values())
        {
            try
            {
                textureAtlasSprite.generateMipmaps(this.mipmapLevels);
            }
            catch (Throwable mipmapError)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(mipmapError, "Applying mipmap");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Sprite being mipmapped");
                crashReportCategory.addCrashSectionCallable("Sprite name", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return textureAtlasSprite.getIconName();
                    }
                });
                crashReportCategory.addCrashSectionCallable("Sprite size", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return textureAtlasSprite.getIconWidth() + " x " + textureAtlasSprite.getIconHeight();
                    }
                });
                crashReportCategory.addCrashSectionCallable("Sprite frames", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return textureAtlasSprite.getFrameCount() + " frames";
                    }
                });
                crashReportCategory.addCrashSection("Mipmap levels", this.mipmapLevels);
                throw new ReportedException(crashReport);
            }
        }

        this.missingImage.generateMipmaps(this.mipmapLevels);
        stitcher.addSprite(this.missingImage);

        try
        {
            stitcher.doStitch();
        }
        catch (StitcherException stitcherException)
        {
            throw stitcherException;
        }

        logger.info("Created: {}x{} {}-atlas", stitcher.getCurrentWidth(), stitcher.getCurrentHeight(), this.basePath);
        TextureUtil.allocateTextureImpl(this.getGlTextureId(), this.mipmapLevels, stitcher.getCurrentWidth(), stitcher.getCurrentHeight());
        Map<String, TextureAtlasSprite> map = Maps.newHashMap(this.mapRegisteredSprites);

        for (TextureAtlasSprite stitchedSprite : stitcher.getStichSlots())
        {
            String iconName = stitchedSprite.getIconName();
            map.remove(iconName);
            this.mapUploadedSprites.put(iconName, stitchedSprite);

            try
            {
                TextureUtil.uploadTextureMipmap(
                    stitchedSprite.getFrameTextureData(0),
                    stitchedSprite.getIconWidth(),
                    stitchedSprite.getIconHeight(),
                    stitchedSprite.getOriginX(),
                    stitchedSprite.getOriginY(),
                    false,
                    false
                );
            }
            catch (Throwable throwable)
            {
                CrashReport stitchCrashReport = CrashReport.makeCrashReport(throwable, "Stitching texture atlas");
                CrashReportCategory stitchCategory = stitchCrashReport.makeCategory("Texture being stitched together");
                stitchCategory.addCrashSection("Atlas path", this.basePath);
                stitchCategory.addCrashSection("Sprite", stitchedSprite);
                throw new ReportedException(stitchCrashReport);
            }

            if (stitchedSprite.hasAnimationMetadata())
            {
                this.listAnimatedSprites.add(stitchedSprite);
            }
        }

        for (TextureAtlasSprite unstitchedSprite : map.values())
        {
            unstitchedSprite.copyFrom(this.missingImage);
        }
    }

    private ResourceLocation completeResourceLocation(ResourceLocation location, int mipLevel)
    {
        return mipLevel == 0
               ? new ResourceLocation(location.getResourceDomain(), String.format("%s/%s%s", this.basePath, location.getResourcePath(), ".png"))
               : new ResourceLocation(
                   location.getResourceDomain(), String.format("%s/mipmaps/%s.%d%s", this.basePath, location.getResourcePath(), mipLevel, ".png")
               );
    }

    public TextureAtlasSprite getAtlasSprite(String iconName)
    {
        TextureAtlasSprite textureAtlasSprite = this.mapUploadedSprites.get(iconName);

        if (textureAtlasSprite == null)
        {
            textureAtlasSprite = this.missingImage;
        }

        return textureAtlasSprite;
    }

    public void updateAnimations()
    {
        TextureUtil.bindTexture(this.getGlTextureId());

        for (TextureAtlasSprite textureAtlasSprite : this.listAnimatedSprites)
        {
            textureAtlasSprite.updateAnimation();
        }
    }

    public TextureAtlasSprite registerSprite(ResourceLocation location)
    {
        if (location == null)
        {
            throw new IllegalArgumentException("Location cannot be null!");
        }

        TextureAtlasSprite textureAtlasSprite = this.mapRegisteredSprites.get(location);

        if (textureAtlasSprite == null)
        {
            textureAtlasSprite = TextureAtlasSprite.makeAtlasSprite(location);
            this.mapRegisteredSprites.put(location.toString(), textureAtlasSprite);
        }

        return textureAtlasSprite;
    }

    @Override
    public void tick()
    {
        this.updateAnimations();
    }

    public void setMipmapLevels(int mipmapLevelsIn)
    {
        this.mipmapLevels = mipmapLevelsIn;
    }

    public TextureAtlasSprite getMissingSprite()
    {
        return this.missingImage;
    }
}
