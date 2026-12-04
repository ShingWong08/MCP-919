package net.minecraft.client.renderer.entity.layers;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.util.MathHelper;

public class LayerCape implements LayerRenderer<AbstractClientPlayer>
{
    private final RenderPlayer playerRenderer;

    public LayerCape(RenderPlayer playerRendererIn)
    {
        this.playerRenderer = playerRendererIn;
    }

    public void doRenderLayer(
        AbstractClientPlayer entitylivingbaseIn,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        float scale
    )
    {
        if (entitylivingbaseIn.hasPlayerInfo()
                && !entitylivingbaseIn.isInvisible()
                && entitylivingbaseIn.isWearing(EnumPlayerModelParts.CAPE)
                && entitylivingbaseIn.getLocationCape() != null)
        {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            this.playerRenderer.bindTexture(entitylivingbaseIn.getLocationCape());
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F, 0.0F, 0.125F);
            double capeOffsetX = entitylivingbaseIn.prevChasingPosX
                        + (entitylivingbaseIn.chasingPosX - entitylivingbaseIn.prevChasingPosX) * partialTicks
                        - (entitylivingbaseIn.prevPosX + (entitylivingbaseIn.posX - entitylivingbaseIn.prevPosX) * partialTicks);
            double capeOffsetY = entitylivingbaseIn.prevChasingPosY
                        + (entitylivingbaseIn.chasingPosY - entitylivingbaseIn.prevChasingPosY) * partialTicks
                        - (entitylivingbaseIn.prevPosY + (entitylivingbaseIn.posY - entitylivingbaseIn.prevPosY) * partialTicks);
            double capeOffsetZ = entitylivingbaseIn.prevChasingPosZ
                        + (entitylivingbaseIn.chasingPosZ - entitylivingbaseIn.prevChasingPosZ) * partialTicks
                        - (entitylivingbaseIn.prevPosZ + (entitylivingbaseIn.posZ - entitylivingbaseIn.prevPosZ) * partialTicks);
            float bodyYaw = entitylivingbaseIn.prevRenderYawOffset + (entitylivingbaseIn.renderYawOffset - entitylivingbaseIn.prevRenderYawOffset) * partialTicks;
            double backwardX = MathHelper.sin(bodyYaw * (float) Math.PI / 180.0F);
            double backwardZ = -MathHelper.cos(bodyYaw * (float) Math.PI / 180.0F);
            float verticalSwing = (float)capeOffsetY * 10.0F;
            verticalSwing = MathHelper.clamp_float(verticalSwing, -6.0F, 32.0F);
            float backwardSwing = (float)(capeOffsetX * backwardX + capeOffsetZ * backwardZ) * 100.0F;
            float sidewaysSwing = (float)(capeOffsetX * backwardZ - capeOffsetZ * backwardX) * 100.0F;

            if (backwardSwing < 0.0F)
            {
                backwardSwing = 0.0F;
            }

            float cameraYaw = entitylivingbaseIn.prevCameraYaw + (entitylivingbaseIn.cameraYaw - entitylivingbaseIn.prevCameraYaw) * partialTicks;
            verticalSwing += MathHelper.sin((entitylivingbaseIn.prevDistanceWalkedModified + (entitylivingbaseIn.distanceWalkedModified - entitylivingbaseIn.prevDistanceWalkedModified) * partialTicks) * 6.0F) * 32.0F * cameraYaw;

            if (entitylivingbaseIn.isSneaking())
            {
                verticalSwing += 25.0F;
            }

            GlStateManager.rotate(6.0F + backwardSwing / 2.0F + verticalSwing, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(sidewaysSwing / 2.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.rotate(-sidewaysSwing / 2.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
            this.playerRenderer.getMainModel().renderCape(0.0625F);
            GlStateManager.popMatrix();
        }
    }

    @Override
    public boolean shouldCombineTextures()
    {
        return false;
    }
}
