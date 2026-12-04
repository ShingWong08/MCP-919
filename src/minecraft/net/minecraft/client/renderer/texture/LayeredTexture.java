package net.minecraft.client.renderer.texture;

import com.google.common.collect.Lists;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LayeredTexture extends AbstractTexture
{
    private static final Logger logger = LogManager.getLogger();
    public final List<String> layeredTextureNames;

    public LayeredTexture(String... textureNames)
    {
        this.layeredTextureNames = Lists.newArrayList(textureNames);
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) throws IOException
    {
        this.deleteGlTexture();
        BufferedImage bufferedImage = null;

        try
        {
            for (String resourceName : this.layeredTextureNames)
            {
                if (resourceName != null)
                {
                    InputStream inputStream = resourceManager.getResource(new ResourceLocation(resourceName)).getInputStream();
                    BufferedImage layerImage = TextureUtil.readBufferedImage(inputStream);

                    if (bufferedImage == null)
                    {
                        bufferedImage = new BufferedImage(layerImage.getWidth(), layerImage.getHeight(), 2);
                    }

                    bufferedImage.getGraphics().drawImage(layerImage, 0, 0, null);
                }
            }
        }
        catch (IOException ioException)
        {
            logger.error("Couldn't load layered image", ioException);
            return;
        }

        TextureUtil.uploadTextureImage(this.getGlTextureId(), bufferedImage);
    }
}
