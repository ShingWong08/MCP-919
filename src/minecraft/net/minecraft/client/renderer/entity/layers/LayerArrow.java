package net.minecraft.client.renderer.entity.layers;

import java.util.Random;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.MathHelper;

public class LayerArrow implements LayerRenderer<EntityLivingBase>
{
    private final RendererLivingEntity renderer;

    public LayerArrow(RendererLivingEntity rendererIn)
    {
        this.renderer = rendererIn;
    }

    @Override
    public void doRenderLayer(
        EntityLivingBase entitylivingbaseIn,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        float scale
    )
    {
        int arrowCountInEntity = entitylivingbaseIn.getArrowCountInEntity();

        if (arrowCountInEntity > 0)
        {
            Entity entity = new EntityArrow(entitylivingbaseIn.worldObj, entitylivingbaseIn.posX, entitylivingbaseIn.posY, entitylivingbaseIn.posZ);
            Random random = new Random(entitylivingbaseIn.getEntityId());
            RenderHelper.disableStandardItemLighting();

            for (int index = 0; index < arrowCountInEntity; index++)
            {
                GlStateManager.pushMatrix();
                ModelRenderer randomModelBox = this.renderer.getMainModel().getRandomModelBox(random);
                ModelBox modelBox = randomModelBox.cubeList.get(random.nextInt(randomModelBox.cubeList.size()));
                randomModelBox.postRender(0.0625F);
                float randomX = random.nextFloat();
                float randomY = random.nextFloat();
                float randomZ = random.nextFloat();
                float x = (modelBox.posX1 + (modelBox.posX2 - modelBox.posX1) * randomX) / 16.0F;
                float y = (modelBox.posY1 + (modelBox.posY2 - modelBox.posY1) * randomY) / 16.0F;
                float z = (modelBox.posZ1 + (modelBox.posZ2 - modelBox.posZ1) * randomZ) / 16.0F;
                GlStateManager.translate(x, y, z);
                randomX = randomX * 2.0F - 1.0F;
                randomY = randomY * 2.0F - 1.0F;
                randomZ = randomZ * 2.0F - 1.0F;
                randomX *= -1.0F;
                randomY *= -1.0F;
                randomZ *= -1.0F;
                float horizontalLength = MathHelper.sqrt_float(randomX * randomX + randomZ * randomZ);
                entity.prevRotationYaw = entity.rotationYaw = (float)(Math.atan2(randomX, randomZ) * 180.0 / (float) Math.PI);
                entity.prevRotationPitch = entity.rotationPitch = (float)(Math.atan2(randomY, horizontalLength) * 180.0 / (float) Math.PI);
                double renderOffsetX = 0.0;
                double renderOffsetY = 0.0;
                double renderOffsetZ = 0.0;
                this.renderer.getRenderManager().renderEntityWithPosYaw(entity, renderOffsetX, renderOffsetY, renderOffsetZ, 0.0F, partialTicks);
                GlStateManager.popMatrix();
            }

            RenderHelper.enableStandardItemLighting();
        }
    }

    @Override
    public boolean shouldCombineTextures()
    {
        return false;
    }
}
