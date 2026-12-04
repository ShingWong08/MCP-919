package net.minecraft.client.renderer.texture;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.block.material.MapColor;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LayeredColorMaskTexture extends AbstractTexture
{
    private static final Logger LOG = LogManager.getLogger();
    private final ResourceLocation textureLocation;
    private final List<String> listTextures;
    private final List<EnumDyeColor> listDyeColors;

    public LayeredColorMaskTexture(ResourceLocation textureLocationIn, List<String> list, List<EnumDyeColor> dyeColorsIn)
    {
        this.textureLocation = textureLocationIn;
        this.listTextures = list;
        this.listDyeColors = dyeColorsIn;
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) throws IOException
    {
        this.deleteGlTexture();
        BufferedImage bufferedImage;

        try
        {
            BufferedImage baseImage = TextureUtil.readBufferedImage(resourceManager.getResource(this.textureLocation).getInputStream());
            int type = baseImage.getType();

            if (type == 0)
            {
                type = 6;
            }

            bufferedImage = new BufferedImage(baseImage.getWidth(), baseImage.getHeight(), type);
            Graphics graphics = bufferedImage.getGraphics();
            graphics.drawImage(baseImage, 0, 0, null);

            for (int index = 0; index < 17 && index < this.listTextures.size() && index < this.listDyeColors.size(); index++)
            {
                String resourceName = this.listTextures.get(index);
                MapColor mapColor = this.listDyeColors.get(index).getMapColor();

                if (resourceName != null)
                {
                    InputStream inputStream = resourceManager.getResource(new ResourceLocation(resourceName)).getInputStream();
                    BufferedImage maskImage = TextureUtil.readBufferedImage(inputStream);

                    if (maskImage.getWidth() == bufferedImage.getWidth()
                            && maskImage.getHeight() == bufferedImage.getHeight()
                            && maskImage.getType() == 6)
                    {
                        for (int pixelY = 0; pixelY < maskImage.getHeight(); pixelY++)
                        {
                            for (int pixelX = 0; pixelX < maskImage.getWidth(); pixelX++)
                            {
                                int rgb = maskImage.getRGB(pixelX, pixelY);

                                if ((rgb & 0xFF000000) != 0)
                                {
                                    int maskAlpha = (rgb & 0xFF0000) << 8 & 0xFF000000;
                                    int baseRgb = baseImage.getRGB(pixelX, pixelY);
                                    int tintedRgb = MathHelper.multiplyColor(baseRgb, mapColor.colorValue) & 16777215;
                                    maskImage.setRGB(pixelX, pixelY, maskAlpha | tintedRgb);
                                }
                            }
                        }

                        bufferedImage.getGraphics().drawImage(maskImage, 0, 0, null);
                    }
                }
            }
        }
        catch (IOException ioException)
        {
            LOG.error("Couldn't load layered image", ioException);
            return;
        }

        TextureUtil.uploadTextureImage(this.getGlTextureId(), bufferedImage);
    }
}
