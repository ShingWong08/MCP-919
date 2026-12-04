package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

public class EntityFootStepFX extends EntityFX
{
    private static final ResourceLocation FOOTPRINT_TEXTURE = new ResourceLocation("textures/particle/footprint.png");
    private int footstepAge;
    private int footstepMaxAge;
    private TextureManager currentFootSteps;

    protected EntityFootStepFX(TextureManager currentFootStepsIn, World worldIn, double xCoordIn, double yCoordIn, double zCoordIn)
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, 0.0, 0.0, 0.0);
        this.currentFootSteps = currentFootStepsIn;
        this.motionX = this.motionY = this.motionZ = 0.0;
        this.footstepMaxAge = 200;
    }

    @Override
    public void renderParticle(
        WorldRenderer worldRendererIn,
        Entity entityIn,
        float partialTicks,
        float rotationX,
        float rotationZ,
        float rotationYZ,
        float rotationXY,
        float rotationXZ
    )
    {
        float ageProgress = (this.footstepAge + partialTicks) / this.footstepMaxAge;
        ageProgress *= ageProgress;
        float alpha = 2.0F - ageProgress * 2.0F;

        if (alpha > 1.0F)
        {
            alpha = 1.0F;
        }

        alpha *= 0.2F;
        GlStateManager.disableLighting();
        float halfSize = 0.125F;
        float renderX = (float)(this.posX - interpPosX);
        float y = (float)(this.posY - interpPosY);
        float renderZ = (float)(this.posZ - interpPosZ);
        float lightBrightness = this.worldObj.getLightBrightness(new BlockPos(this));
        this.currentFootSteps.bindTexture(FOOTPRINT_TEXTURE);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        worldRendererIn.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        worldRendererIn.pos(renderX - 0.125F, y, renderZ + 0.125F).tex(0.0, 1.0).color(lightBrightness, lightBrightness, lightBrightness, alpha).endVertex();
        worldRendererIn.pos(renderX + 0.125F, y, renderZ + 0.125F).tex(1.0, 1.0).color(lightBrightness, lightBrightness, lightBrightness, alpha).endVertex();
        worldRendererIn.pos(renderX + 0.125F, y, renderZ - 0.125F).tex(1.0, 0.0).color(lightBrightness, lightBrightness, lightBrightness, alpha).endVertex();
        worldRendererIn.pos(renderX - 0.125F, y, renderZ - 0.125F).tex(0.0, 0.0).color(lightBrightness, lightBrightness, lightBrightness, alpha).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
    }

    @Override
    public void onUpdate()
    {
        this.footstepAge++;

        if (this.footstepAge == this.footstepMaxAge)
        {
            this.setDead();
        }
    }

    @Override
    public int getFXLayer()
    {
        return 3;
    }

    public static class Factory implements IParticleFactory
    {
        @Override
        public EntityFX getEntityFX(
            int particleID,
            World worldIn,
            double xCoordIn,
            double yCoordIn,
            double zCoordIn,
            double xSpeedIn,
            double ySpeedIn,
            double zSpeedIn,
            int... ints
        )
        {
            return new EntityFootStepFX(Minecraft.getMinecraft().getTextureManager(), worldIn, xCoordIn, yCoordIn, zCoordIn);
        }
    }
}
