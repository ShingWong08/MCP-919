package net.minecraft.client.renderer.texture;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.TextureMetadataSection;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SimpleTexture extends AbstractTexture
{
    private static final Logger logger = LogManager.getLogger();
    protected final ResourceLocation textureLocation;

    public SimpleTexture(ResourceLocation textureResourceLocation)
    {
        this.textureLocation = textureResourceLocation;
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) throws IOException
    {
        this.deleteGlTexture();
        InputStream inputStream = null;

        try
        {
            IResource resource = resourceManager.getResource(this.textureLocation);
            inputStream = resource.getInputStream();
            BufferedImage bufferedImage = TextureUtil.readBufferedImage(inputStream);
            boolean blur = false;
            boolean clamp = false;

            if (resource.hasMetadata())
            {
                try
                {
                    TextureMetadataSection metadata = resource.getMetadata("texture");

                    if (metadata != null)
                    {
                        blur = metadata.getTextureBlur();
                        clamp = metadata.getTextureClamp();
                    }
                }
                catch (RuntimeException runtimeException)
                {
                    logger.warn("Failed reading metadata of: " + this.textureLocation, runtimeException);
                }
            }

            TextureUtil.uploadTextureImageAllocate(this.getGlTextureId(), bufferedImage, blur, clamp);
        }
        finally
        {
            if (inputStream != null)
            {
                inputStream.close();
            }
        }
    }
}
