package net.minecraft.client.resources;

import com.google.gson.JsonParseException;
import java.io.IOException;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.data.PackMetadataSection;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ResourcePackListEntryDefault extends ResourcePackListEntry
{
    private static final Logger logger = LogManager.getLogger();
    private final IResourcePack resourcePack = this.mc.getResourcePackRepository().rprDefaultResourcePack;
    private final ResourceLocation resourcePackIcon;

    public ResourcePackListEntryDefault(GuiScreenResourcePacks resourcePacksGUIIn)
    {
        super(resourcePacksGUIIn);
        DynamicTexture dynamicTexture;

        try
        {
            dynamicTexture = new DynamicTexture(this.resourcePack.getPackImage());
        }
        catch (IOException ioException)
        {
            dynamicTexture = TextureUtil.missingTexture;
        }

        this.resourcePackIcon = this.mc.getTextureManager().getDynamicTextureLocation("texturepackicon", dynamicTexture);
    }

    @Override
    protected int getResourcePackFormat()
    {
        return 1;
    }

    @Override
    protected String getResourcePackDescription()
    {
        try
        {
            PackMetadataSection packMetadata = this.resourcePack.getPackMetadata(this.mc.getResourcePackRepository().rprMetadataSerializer, "pack");

            if (packMetadata != null)
            {
                return packMetadata.getPackDescription().getFormattedText();
            }
        }
        catch (JsonParseException jsonParseException)
        {
            logger.error("Couldn't load metadata info", jsonParseException);
        }
        catch (IOException ioException)
        {
            logger.error("Couldn't load metadata info", ioException);
        }

        return EnumChatFormatting.RED + "Missing " + "pack.mcmeta" + " :(";
    }

    @Override
    protected boolean canMoveRight()
    {
        return false;
    }

    @Override
    protected boolean canMoveLeft()
    {
        return false;
    }

    @Override
    protected boolean canMoveUp()
    {
        return false;
    }

    @Override
    protected boolean canMoveDown()
    {
        return false;
    }

    @Override
    protected String getResourcePackName()
    {
        return "Default";
    }

    @Override
    protected void bindResourcePackIcon()
    {
        this.mc.getTextureManager().bindTexture(this.resourcePackIcon);
    }

    @Override
    protected boolean showHoverOverlay()
    {
        return false;
    }
}
