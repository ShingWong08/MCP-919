package net.minecraft.client.renderer.entity;

import net.minecraft.client.model.ModelIronGolem;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.layers.LayerIronGolemFlower;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.util.ResourceLocation;

public class RenderIronGolem extends RenderLiving<EntityIronGolem>
{
    private static final ResourceLocation ironGolemTextures = new ResourceLocation("textures/entity/iron_golem.png");

    public RenderIronGolem(RenderManager renderManagerIn)
    {
        super(renderManagerIn, new ModelIronGolem(), 0.5F);
        this.addLayer(new LayerIronGolemFlower(this));
    }

    protected ResourceLocation getEntityTexture(EntityIronGolem entity)
    {
        return ironGolemTextures;
    }

    protected void rotateCorpse(EntityIronGolem bat, float ageInTicks, float rotationYaw, float partialTicks)
    {
        super.rotateCorpse(bat, ageInTicks, rotationYaw, partialTicks);

        if (!(bat.limbSwingAmount < 0.01))
        {
            float swingPeriod = 13.0F;
            float limbSwingPhase = bat.limbSwing - bat.limbSwingAmount * (1.0F - partialTicks) + 6.0F;
            float triangleWave = (Math.abs(limbSwingPhase % swingPeriod - swingPeriod * 0.5F) - swingPeriod * 0.25F) / (swingPeriod * 0.25F);
            GlStateManager.rotate(6.5F * triangleWave, 0.0F, 0.0F, 1.0F);
        }
    }
}
