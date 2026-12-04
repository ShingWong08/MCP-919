package net.minecraft.client.resources;

import com.google.common.collect.ImmutableSet;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Set;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

public class DefaultResourcePack implements IResourcePack
{
    public static final Set<String> defaultResourceDomains = ImmutableSet.of("minecraft", "realms");
    // The launcher's assets (sounds, languages) are stored under their own names in here,
    // e.g. objects/minecraft/sounds/random/click.ogg, instead of by hash.
    private static final String OBJECTS_FOLDER = "objects";
    // The default pack's metadata (its language list) is the one asset outside every domain.
    private static final String PACK_METADATA_NAME = "pack.mcmeta";
    private final Path objectsDir;

    /**
     * The game's own resources: those inside the client jar, then the launcher's assets by name.
     *
     * Parameters:
     *     Mandatory:
     *         - assetsDir (File): The assets folder, e.g. jars/assets.
     */
    public DefaultResourcePack(File assetsDir)
    {
        this.objectsDir = assetsDir.toPath().resolve(OBJECTS_FOLDER).toAbsolutePath().normalize();
    }

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException
    {
        InputStream resourceStream = this.getResourceStream(location);

        if (resourceStream != null)
        {
            return resourceStream;
        }
        else
        {
            InputStream inputStreamAssets = this.getInputStreamAssets(location);

            if (inputStreamAssets != null)
            {
                return inputStreamAssets;
            }
            else
            {
                throw new FileNotFoundException(location.getResourcePath());
            }
        }
    }

    /**
     * Open a launcher asset by its resource name.
     *
     * Parameters:
     *     Mandatory:
     *         - location (ResourceLocation): e.g. minecraft:sounds/random/click.ogg.
     * Returns:
     *     InputStream: The asset's contents, or null when there is no such asset.
     * Raises:
     *     IOException: The asset exists but cannot be opened.
     */
    public InputStream getInputStreamAssets(ResourceLocation location) throws IOException
    {
        Path assetFile = this.findAssetFile(location);
        return assetFile == null ? null : Files.newInputStream(assetFile);
    }

    /**
     * Find a launcher asset's file: minecraft:sounds/random/click.ogg is objects/minecraft/sounds/random/click.ogg.
     * Resource packs, which servers can send, choose these names, so a name that leads outside objects
     * (with "..", or an absolute path) or is not a valid path counts as missing.
     *
     * Parameters:
     *     Mandatory:
     *         - location (ResourceLocation): The resource's name.
     * Returns:
     *     Path: The asset file, or null when there is none.
     */
    private Path findAssetFile(ResourceLocation location)
    {
        Path assetFile;

        try
        {
            assetFile = this.objectsDir.resolve(location.getResourceDomain()).resolve(location.getResourcePath()).normalize();
        }
        catch (InvalidPathException invalidPathException)
        {
            // A name with characters no file can have, e.g. "a:b" or "*": no asset has it.
            return null;
        }

        return assetFile.startsWith(this.objectsDir) && Files.isRegularFile(assetFile) ? assetFile : null;
    }

    private InputStream getResourceStream(ResourceLocation location)
    {
        return DefaultResourcePack.class.getResourceAsStream("/assets/" + location.getResourceDomain() + "/" + location.getResourcePath());
    }

    @Override
    public boolean resourceExists(ResourceLocation location)
    {
        return this.getResourceStream(location) != null || this.findAssetFile(location) != null;
    }

    @Override
    public Set<String> getResourceDomains()
    {
        return defaultResourceDomains;
    }

    /**
     * Read one section of the assets' pack.mcmeta, e.g. "language".
     *
     * Parameters:
     *     Mandatory:
     *         - metadataSerializer (IMetadataSerializer): Parses the section.
     *         - metadataSectionName (String): The section's name.
     * Returns:
     *     T: The section, or null when there is no pack.mcmeta or it has no such section.
     * Raises:
     *     IOException: pack.mcmeta exists but cannot be opened.
     *     JsonParseException: pack.mcmeta is not valid JSON; the callers log it.
     */
    @Override
    public <T extends IMetadataSection> T getPackMetadata(IMetadataSerializer metadataSerializer, String metadataSectionName) throws IOException
    {
        Path packMetadataFile = this.objectsDir.resolve(PACK_METADATA_NAME);

        if (!Files.isRegularFile(packMetadataFile))
        {
            return null;
        }

        return AbstractResourcePack.readMetadata(metadataSerializer, Files.newInputStream(packMetadataFile), metadataSectionName);
    }

    @Override
    public BufferedImage getPackImage() throws IOException
    {
        return TextureUtil.readBufferedImage(DefaultResourcePack.class.getResourceAsStream("/" + new ResourceLocation("pack.png").getResourcePath()));
    }

    @Override
    public String getPackName()
    {
        return "Default";
    }
}
