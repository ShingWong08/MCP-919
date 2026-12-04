package net.minecraft.client.renderer.entity;

import net.minecraft.client.model.ModelGuardian;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

public class RenderGuardian extends RenderLiving<EntityGuardian>
{
    private static final ResourceLocation GUARDIAN_TEXTURE = new ResourceLocation("textures/entity/guardian.png");
    private static final ResourceLocation GUARDIAN_ELDER_TEXTURE = new ResourceLocation("textures/entity/guardian_elder.png");
    private static final ResourceLocation GUARDIAN_BEAM_TEXTURE = new ResourceLocation("textures/entity/guardian_beam.png");

    /**
     * The ModelGuardian version number seen when the model was last built, used to rebuild the model if that version
     * changes.
     */
    int lastModelVersion = ((ModelGuardian)this.mainModel).getModelVersion();

    public RenderGuardian(RenderManager renderManagerIn)
    {
        super(renderManagerIn, new ModelGuardian(), 0.5F);
    }

    public boolean shouldRender(EntityGuardian livingEntity, ICamera camera, double camX, double camY, double camZ)
    {
        if (super.shouldRender(livingEntity, camera, camX, camY, camZ))
        {
            return true;
        }

        if (livingEntity.hasTargetedEntity())
        {
            EntityLivingBase targetedEntity = livingEntity.getTargetedEntity();

            if (targetedEntity != null)
            {
                Vec3 vec3 = this.getPosition(targetedEntity, targetedEntity.height * 0.5, 1.0F);
                Vec3 vec31 = this.getPosition(livingEntity, livingEntity.getEyeHeight(), 1.0F);

                if (camera.isBoundingBoxInFrustum(
                            AxisAlignedBB.fromBounds(
                                vec31.xCoord, vec31.yCoord, vec31.zCoord, vec3.xCoord, vec3.yCoord, vec3.zCoord
                            )
                        ))
                {
                    return true;
                }
            }
        }

        return false;
    }

    private Vec3 getPosition(EntityLivingBase entityLivingBaseIn, double heightOffset, float partialTicks)
    {
        double x = entityLivingBaseIn.lastTickPosX + (entityLivingBaseIn.posX - entityLivingBaseIn.lastTickPosX) * partialTicks;
        double y = heightOffset + entityLivingBaseIn.lastTickPosY + (entityLivingBaseIn.posY - entityLivingBaseIn.lastTickPosY) * partialTicks;
        double z = entityLivingBaseIn.lastTickPosZ + (entityLivingBaseIn.posZ - entityLivingBaseIn.lastTickPosZ) * partialTicks;
        return new Vec3(x, y, z);
    }

    public void doRender(EntityGuardian entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        if (this.lastModelVersion != ((ModelGuardian)this.mainModel).getModelVersion())
        {
            this.mainModel = new ModelGuardian();
            this.lastModelVersion = ((ModelGuardian)this.mainModel).getModelVersion();
        }

        super.doRender(entity, x, y, z, entityYaw, partialTicks);
        EntityLivingBase targetedEntity = entity.getTargetedEntity();

        if (targetedEntity != null)
        {
            float attackAnimationScale = entity.getAttackAnimationScale(partialTicks);
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            this.bindTexture(GUARDIAN_BEAM_TEXTURE);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 10497.0F);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 10497.0F);
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.disableBlend();
            GlStateManager.depthMask(true);
            float fullBright = 240.0F;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, fullBright, fullBright);
            GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
            float animationTime = (float)entity.worldObj.getTotalWorldTime() + partialTicks;
            float textureScroll = animationTime * 0.5F % 1.0F;
            float eyeHeight = entity.getEyeHeight();
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)x, (float)y + eyeHeight, (float)z);
            Vec3 vec3 = this.getPosition(targetedEntity, targetedEntity.height * 0.5, partialTicks);
            Vec3 vec31 = this.getPosition(entity, eyeHeight, partialTicks);
            Vec3 vec32 = vec3.subtract(vec31);
            double beamLength = vec32.lengthVector() + 1.0;
            vec32 = vec32.normalize();
            float beamPitch = (float)Math.acos(vec32.yCoord);
            float beamYaw = (float)Math.atan2(vec32.zCoord, vec32.xCoord);
            GlStateManager.rotate(((float)(Math.PI / 2) + -beamYaw) * (180.0F / (float)Math.PI), 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(beamPitch * (180.0F / (float)Math.PI), 1.0F, 0.0F, 0.0F);
            int beamLayer = 1;
            double beamRotation = animationTime * 0.05 * (1.0 - (beamLayer & 1) * 2.5);
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            float attackScaleSquared = attackAnimationScale * attackAnimationScale;
            int red = 64 + (int)(attackScaleSquared * 240.0F);
            int green = 32 + (int)(attackScaleSquared * 192.0F);
            int blue = 128 - (int)(attackScaleSquared * 64.0F);
            double beamRadius = beamLayer * 0.2;
            double capRadius = beamRadius * 1.41;
            double capBottomLeftX = 0.0 + Math.cos(beamRotation + (Math.PI * 3.0 / 4.0)) * capRadius;
            double capBottomLeftZ = 0.0 + Math.sin(beamRotation + (Math.PI * 3.0 / 4.0)) * capRadius;
            double capBottomRightX = 0.0 + Math.cos(beamRotation + (Math.PI / 4)) * capRadius;
            double capBottomRightZ = 0.0 + Math.sin(beamRotation + (Math.PI / 4)) * capRadius;
            double capTopLeftX = 0.0 + Math.cos(beamRotation + (Math.PI * 5.0 / 4.0)) * capRadius;
            double capTopLeftZ = 0.0 + Math.sin(beamRotation + (Math.PI * 5.0 / 4.0)) * capRadius;
            double capTopRightX = 0.0 + Math.cos(beamRotation + (Math.PI * 7.0 / 4.0)) * capRadius;
            double capTopRightZ = 0.0 + Math.sin(beamRotation + (Math.PI * 7.0 / 4.0)) * capRadius;
            double mainPlaneRightX = 0.0 + Math.cos(beamRotation + Math.PI) * beamRadius;
            double mainPlaneRightZ = 0.0 + Math.sin(beamRotation + Math.PI) * beamRadius;
            double mainPlaneLeftX = 0.0 + Math.cos(beamRotation + 0.0) * beamRadius;
            double mainPlaneLeftZ = 0.0 + Math.sin(beamRotation + 0.0) * beamRadius;
            double crossPlaneRightX = 0.0 + Math.cos(beamRotation + (Math.PI / 2)) * beamRadius;
            double crossPlaneRightZ = 0.0 + Math.sin(beamRotation + (Math.PI / 2)) * beamRadius;
            double crossPlaneLeftX = 0.0 + Math.cos(beamRotation + (Math.PI * 3.0 / 2.0)) * beamRadius;
            double crossPlaneLeftZ = 0.0 + Math.sin(beamRotation + (Math.PI * 3.0 / 2.0)) * beamRadius;
            double beamTopY = beamLength;
            double beamMinU = 0.0;
            double beamMaxU = 0.4999;
            double beamStartV = -1.0F + textureScroll;
            double beamEndV = beamLength * (0.5 / beamRadius) + beamStartV;
            worldRenderer.pos(mainPlaneRightX, beamTopY, mainPlaneRightZ).tex(0.4999, beamEndV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(mainPlaneRightX, 0.0, mainPlaneRightZ).tex(0.4999, beamStartV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(mainPlaneLeftX, 0.0, mainPlaneLeftZ).tex(0.0, beamStartV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(mainPlaneLeftX, beamTopY, mainPlaneLeftZ).tex(0.0, beamEndV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(crossPlaneRightX, beamTopY, crossPlaneRightZ).tex(0.4999, beamEndV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(crossPlaneRightX, 0.0, crossPlaneRightZ).tex(0.4999, beamStartV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(crossPlaneLeftX, 0.0, crossPlaneLeftZ).tex(0.0, beamStartV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(crossPlaneLeftX, beamTopY, crossPlaneLeftZ).tex(0.0, beamEndV).color(red, green, blue, 255).endVertex();
            double capOffsetV = 0.0;

            if (entity.ticksExisted % 2 == 0)
            {
                capOffsetV = 0.5;
            }

            worldRenderer.pos(capBottomLeftX, beamTopY, capBottomLeftZ).tex(0.5, capOffsetV + 0.5).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(capBottomRightX, beamTopY, capBottomRightZ).tex(1.0, capOffsetV + 0.5).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(capTopRightX, beamTopY, capTopRightZ).tex(1.0, capOffsetV).color(red, green, blue, 255).endVertex();
            worldRenderer.pos(capTopLeftX, beamTopY, capTopLeftZ).tex(0.5, capOffsetV).color(red, green, blue, 255).endVertex();
            instance.draw();
            GlStateManager.popMatrix();
        }
    }

    protected void preRenderCallback(EntityGuardian entitylivingbaseIn, float partialTickTime)
    {
        if (entitylivingbaseIn.isElder())
        {
            GlStateManager.scale(2.35F, 2.35F, 2.35F);
        }
    }

    protected ResourceLocation getEntityTexture(EntityGuardian entity)
    {
        return entity.isElder() ? GUARDIAN_ELDER_TEXTURE : GUARDIAN_TEXTURE;
    }
}
