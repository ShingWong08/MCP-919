package net.minecraft.client.renderer.entity;

import net.minecraft.client.model.ModelCreeper;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.layers.LayerCreeperCharge;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class RenderCreeper extends RenderLiving<EntityCreeper>
{
    private static final ResourceLocation creeperTextures = new ResourceLocation("textures/entity/creeper/creeper.png");

    public RenderCreeper(RenderManager renderManagerIn)
    {
        super(renderManagerIn, new ModelCreeper(), 0.5F);
        this.addLayer(new LayerCreeperCharge(this));
    }

    protected void preRenderCallback(EntityCreeper entitylivingbaseIn, float partialTickTime)
    {
        float creeperFlashIntensity = entitylivingbaseIn.getCreeperFlashIntensity(partialTickTime);
        float wobbleFactor = 1.0F + MathHelper.sin(creeperFlashIntensity * 100.0F) * creeperFlashIntensity * 0.01F;
        creeperFlashIntensity = MathHelper.clamp_float(creeperFlashIntensity, 0.0F, 1.0F);
        creeperFlashIntensity *= creeperFlashIntensity;
        creeperFlashIntensity *= creeperFlashIntensity;
        float x = (1.0F + creeperFlashIntensity * 0.4F) * wobbleFactor;
        float y = (1.0F + creeperFlashIntensity * 0.1F) / wobbleFactor;
        GlStateManager.scale(x, y, x);
    }

    protected int getColorMultiplier(EntityCreeper entitylivingbaseIn, float lightBrightness, float partialTickTime)
    {
        float creeperFlashIntensity = entitylivingbaseIn.getCreeperFlashIntensity(partialTickTime);

        if ((int)(creeperFlashIntensity * 10.0F) % 2 == 0)
        {
            return 0;
        }

        int flashAlpha = (int)(creeperFlashIntensity * 0.2F * 255.0F);
        flashAlpha = MathHelper.clamp_int(flashAlpha, 0, 255);
        return flashAlpha << 24 | 16777215;
    }

    protected ResourceLocation getEntityTexture(EntityCreeper entity)
    {
        return creeperTextures;
    }
}
