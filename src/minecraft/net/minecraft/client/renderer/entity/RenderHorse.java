package net.minecraft.client.renderer.entity;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelHorse;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.LayeredTexture;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.util.ResourceLocation;

public class RenderHorse extends RenderLiving<EntityHorse>
{
    private static final Map<String, ResourceLocation> LAYERED_LOCATION_CACHE = Maps.newHashMap();
    private static final ResourceLocation whiteHorseTextures = new ResourceLocation("textures/entity/horse/horse_white.png");
    private static final ResourceLocation muleTextures = new ResourceLocation("textures/entity/horse/mule.png");
    private static final ResourceLocation donkeyTextures = new ResourceLocation("textures/entity/horse/donkey.png");
    private static final ResourceLocation zombieHorseTextures = new ResourceLocation("textures/entity/horse/horse_zombie.png");
    private static final ResourceLocation skeletonHorseTextures = new ResourceLocation("textures/entity/horse/horse_skeleton.png");

    public RenderHorse(RenderManager rendermanagerIn, ModelHorse model, float shadowSizeIn)
    {
        super(rendermanagerIn, model, shadowSizeIn);
    }

    protected void preRenderCallback(EntityHorse entitylivingbaseIn, float partialTickTime)
    {
        float x = 1.0F;
        int horseType = entitylivingbaseIn.getHorseType();

        if (horseType == 1)
        {
            x *= 0.87F;
        }
        else if (horseType == 2)
        {
            x *= 0.92F;
        }

        GlStateManager.scale(x, x, x);
        super.preRenderCallback(entitylivingbaseIn, partialTickTime);
    }

    protected ResourceLocation getEntityTexture(EntityHorse entity)
    {
        if (!entity.hasLayeredTextures())
        {
            switch (entity.getHorseType())
            {
                case 0:
                default:
                    return whiteHorseTextures;

                case 1:
                    return donkeyTextures;

                case 2:
                    return muleTextures;

                case 3:
                    return zombieHorseTextures;

                case 4:
                    return skeletonHorseTextures;
            }
        }
        else
        {
            return this.getOrCreateLayeredTexture(entity);
        }
    }

    /**
     * Returns the cached texture location for the horse's layered variant texture, creating and registering the layered
     * texture on first use.
     */
    private ResourceLocation getOrCreateLayeredTexture(EntityHorse horse)
    {
        String horseTexture = horse.getHorseTexture();

        if (!horse.areTexturesValid())
        {
            return null;
        }

        ResourceLocation resourceLocation = LAYERED_LOCATION_CACHE.get(horseTexture);

        if (resourceLocation == null)
        {
            resourceLocation = new ResourceLocation(horseTexture);
            Minecraft.getMinecraft().getTextureManager().loadTexture(resourceLocation, new LayeredTexture(horse.getVariantTexturePaths()));
            LAYERED_LOCATION_CACHE.put(horseTexture, resourceLocation);
        }

        return resourceLocation;
    }
}
