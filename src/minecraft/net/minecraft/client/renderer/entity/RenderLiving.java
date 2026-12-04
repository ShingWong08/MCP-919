package net.minecraft.client.renderer.entity;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLiving;

public abstract class RenderLiving<T extends EntityLiving> extends RendererLivingEntity<T>
{
    public RenderLiving(RenderManager rendermanagerIn, ModelBase modelbaseIn, float shadowsizeIn)
    {
        super(rendermanagerIn, modelbaseIn, shadowsizeIn);
    }

    protected boolean canRenderName(T entity)
    {
        return super.canRenderName(entity)
               && (entity.getAlwaysRenderNameTagForRender() || entity.hasCustomName() && entity == this.renderManager.pointedEntity);
    }

    public boolean shouldRender(T livingEntity, ICamera camera, double camX, double camY, double camZ)
    {
        if (super.shouldRender(livingEntity, camera, camX, camY, camZ))
        {
            return true;
        }
        else if (livingEntity.getLeashed() && livingEntity.getLeashedToEntity() != null)
        {
            Entity leashedToEntity = livingEntity.getLeashedToEntity();
            return camera.isBoundingBoxInFrustum(leashedToEntity.getEntityBoundingBox());
        }
        else
        {
            return false;
        }
    }

    public void doRender(T entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
        this.renderLeash(entity, x, y, z, entityYaw, partialTicks);
    }

    public void setLightmap(T entityLivingIn, float partialTicks)
    {
        int brightness = entityLivingIn.getBrightnessForRender(partialTicks);
        int blockLight = brightness % 65536;
        int skyLight = brightness / 65536;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, blockLight / 1.0F, skyLight / 1.0F);
    }

    private double interpolateValue(double start, double end, double pct)
    {
        return start + (end - start) * pct;
    }

    protected void renderLeash(T entityLivingIn, double x, double y, double z, float entityYaw, float partialTicks)
    {
        Entity leashedToEntity = entityLivingIn.getLeashedToEntity();

        if (leashedToEntity != null)
        {
            y -= (1.6 - entityLivingIn.height) * 0.5;
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            double holderYaw = this.interpolateValue(leashedToEntity.prevRotationYaw, leashedToEntity.rotationYaw, partialTicks * 0.5F) * (float)(Math.PI / 180.0);
            double holderPitch = this.interpolateValue(leashedToEntity.prevRotationPitch, leashedToEntity.rotationPitch, partialTicks * 0.5F) * (float)(Math.PI / 180.0);
            double directionX = Math.cos(holderYaw);
            double directionZ = Math.sin(holderYaw);
            double pitchSin = Math.sin(holderPitch);

            if (leashedToEntity instanceof EntityHanging)
            {
                directionX = 0.0;
                directionZ = 0.0;
                pitchSin = -1.0;
            }

            double pitchCos = Math.cos(holderPitch);
            double holderX = this.interpolateValue(leashedToEntity.prevPosX, leashedToEntity.posX, partialTicks) - directionX * 0.7 - directionZ * 0.5 * pitchCos;
            double holderY = this.interpolateValue(leashedToEntity.prevPosY + leashedToEntity.getEyeHeight() * 0.7, leashedToEntity.posY + leashedToEntity.getEyeHeight() * 0.7, partialTicks)
                        - pitchSin * 0.5
                        - 0.25;
            double holderZ = this.interpolateValue(leashedToEntity.prevPosZ, leashedToEntity.posZ, partialTicks) - directionZ * 0.7 + directionX * 0.5 * pitchCos;
            double bodyYaw = this.interpolateValue(entityLivingIn.prevRenderYawOffset, entityLivingIn.renderYawOffset, partialTicks) * (float)(Math.PI / 180.0) + (Math.PI / 2);
            directionX = Math.cos(bodyYaw) * entityLivingIn.width * 0.4;
            directionZ = Math.sin(bodyYaw) * entityLivingIn.width * 0.4;
            double entityX = this.interpolateValue(entityLivingIn.prevPosX, entityLivingIn.posX, partialTicks) + directionX;
            double entityY = this.interpolateValue(entityLivingIn.prevPosY, entityLivingIn.posY, partialTicks);
            double entityZ = this.interpolateValue(entityLivingIn.prevPosZ, entityLivingIn.posZ, partialTicks) + directionZ;
            x += directionX;
            z += directionZ;
            double deltaX = (float)(holderX - entityX);
            double deltaY = (float)(holderY - entityY);
            double deltaZ = (float)(holderZ - entityZ);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            int segmentCount = 24;
            double leashThickness = 0.025;
            worldRenderer.begin(5, DefaultVertexFormats.POSITION_COLOR);

            for (int index = 0; index <= 24; index++)
            {
                float red = 0.5F;
                float green = 0.4F;
                float blue = 0.3F;

                if (index % 2 == 0)
                {
                    red *= 0.7F;
                    green *= 0.7F;
                    blue *= 0.7F;
                }

                float segmentProgress = index / 24.0F;
                worldRenderer.pos(
                    x + deltaX * segmentProgress + 0.0, y + deltaY * (segmentProgress * segmentProgress + segmentProgress) * 0.5 + ((24.0F - index) / 18.0F + 0.125F), z + deltaZ * segmentProgress
                )
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(
                    x + deltaX * segmentProgress + 0.025, y + deltaY * (segmentProgress * segmentProgress + segmentProgress) * 0.5 + ((24.0F - index) / 18.0F + 0.125F) + 0.025, z + deltaZ * segmentProgress
                )
                .color(red, green, blue, 1.0F)
                .endVertex();
            }

            instance.draw();
            worldRenderer.begin(5, DefaultVertexFormats.POSITION_COLOR);

            for (int crossSegment = 0; crossSegment <= 24; crossSegment++)
            {
                float crossRed = 0.5F;
                float crossGreen = 0.4F;
                float crossBlue = 0.3F;

                if (crossSegment % 2 == 0)
                {
                    crossRed *= 0.7F;
                    crossGreen *= 0.7F;
                    crossBlue *= 0.7F;
                }

                float crossSegmentProgress = crossSegment / 24.0F;
                worldRenderer.pos(
                    x + deltaX * crossSegmentProgress + 0.0, y + deltaY * (crossSegmentProgress * crossSegmentProgress + crossSegmentProgress) * 0.5 + ((24.0F - crossSegment) / 18.0F + 0.125F) + 0.025, z + deltaZ * crossSegmentProgress
                )
                .color(crossRed, crossGreen, crossBlue, 1.0F)
                .endVertex();
                worldRenderer.pos(
                    x + deltaX * crossSegmentProgress + 0.025, y + deltaY * (crossSegmentProgress * crossSegmentProgress + crossSegmentProgress) * 0.5 + ((24.0F - crossSegment) / 18.0F + 0.125F), z + deltaZ * crossSegmentProgress + 0.025
                )
                .color(crossRed, crossGreen, crossBlue, 1.0F)
                .endVertex();
            }

            instance.draw();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.enableCull();
        }
    }
}
