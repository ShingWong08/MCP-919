package net.minecraft.client.entity;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.ImageBufferDownload;
import net.minecraft.client.renderer.ThreadDownloadImageData;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StringUtils;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

public abstract class AbstractClientPlayer extends EntityPlayer
{
    private NetworkPlayerInfo playerInfo;

    public AbstractClientPlayer(World worldIn, GameProfile playerProfile)
    {
        super(worldIn, playerProfile);
    }

    @Override
    public boolean isSpectator()
    {
        NetworkPlayerInfo playerInfo = Minecraft.getMinecraft().getNetHandler().getPlayerInfo(this.getGameProfile().id());
        return playerInfo != null && playerInfo.getGameType() == WorldSettings.GameType.SPECTATOR;
    }

    public boolean hasPlayerInfo()
    {
        return this.getPlayerInfo() != null;
    }

    protected NetworkPlayerInfo getPlayerInfo()
    {
        if (this.playerInfo == null)
        {
            this.playerInfo = Minecraft.getMinecraft().getNetHandler().getPlayerInfo(this.getUniqueID());
        }

        return this.playerInfo;
    }

    public boolean hasSkin()
    {
        NetworkPlayerInfo playerInfo = this.getPlayerInfo();
        return playerInfo != null && playerInfo.hasLocationSkin();
    }

    public ResourceLocation getLocationSkin()
    {
        NetworkPlayerInfo playerInfo = this.getPlayerInfo();
        return playerInfo == null ? DefaultPlayerSkin.getDefaultSkin(this.getUniqueID()) : playerInfo.getLocationSkin();
    }

    public ResourceLocation getLocationCape()
    {
        NetworkPlayerInfo playerInfo = this.getPlayerInfo();
        return playerInfo == null ? null : playerInfo.getLocationCape();
    }

    public static ThreadDownloadImageData getDownloadImageSkin(ResourceLocation resourceLocationIn, String username)
    {
        TextureManager textureManager = Minecraft.getMinecraft().getTextureManager();
        ITextureObject texture = textureManager.getTexture(resourceLocationIn);

        if (texture == null)
        {
            texture = new ThreadDownloadImageData(
                null,
                String.format("http://skins.minecraft.net/MinecraftSkins/%s.png", StringUtils.stripControlCodes(username)),
                DefaultPlayerSkin.getDefaultSkin(getOfflineUUID(username)),
                new ImageBufferDownload()
            );
            textureManager.loadTexture(resourceLocationIn, texture);
        }

        return (ThreadDownloadImageData)texture;
    }

    public static ResourceLocation getLocationSkin(String username)
    {
        return new ResourceLocation("skins/" + StringUtils.stripControlCodes(username));
    }

    public String getSkinType()
    {
        NetworkPlayerInfo playerInfo = this.getPlayerInfo();
        return playerInfo == null ? DefaultPlayerSkin.getSkinType(this.getUniqueID()) : playerInfo.getSkinType();
    }

    public float getFovModifier()
    {
        float fovModifier = 1.0F;

        if (this.capabilities.isFlying)
        {
            fovModifier *= 1.1F;
        }

        IAttributeInstance entityAttribute = this.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        fovModifier = (float)(fovModifier * ((entityAttribute.getAttributeValue() / this.capabilities.getWalkSpeed() + 1.0) / 2.0));

        if (this.capabilities.getWalkSpeed() == 0.0F || Float.isNaN(fovModifier) || Float.isInfinite(fovModifier))
        {
            fovModifier = 1.0F;
        }

        if (this.isUsingItem() && this.getItemInUse().getItem() == Items.bow)
        {
            int itemInUseDuration = this.getItemInUseDuration();
            float bowPullProgress = itemInUseDuration / 20.0F;

            if (bowPullProgress > 1.0F)
            {
                bowPullProgress = 1.0F;
            }
            else
            {
                bowPullProgress *= bowPullProgress;
            }

            fovModifier *= 1.0F - bowPullProgress * 0.15F;
        }

        return fovModifier;
    }
}
