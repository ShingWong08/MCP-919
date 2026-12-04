package net.minecraft.client.particle;

import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

public class EntityPortalFX extends EntityFX
{
    private float portalParticleScale;
    private double portalPosX;
    private double portalPosY;
    private double portalPosZ;

    protected EntityPortalFX(
        World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeedIn, double ySpeedIn, double zSpeedIn
    )
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        this.motionX = xSpeedIn;
        this.motionY = ySpeedIn;
        this.motionZ = zSpeedIn;
        this.portalPosX = this.posX = xCoordIn;
        this.portalPosY = this.posY = yCoordIn;
        this.portalPosZ = this.posZ = zCoordIn;
        float colorBrightness = this.rand.nextFloat() * 0.6F + 0.4F;
        this.portalParticleScale = this.particleScale = this.rand.nextFloat() * 0.2F + 0.5F;
        this.particleRed = this.particleGreen = this.particleBlue = 1.0F * colorBrightness;
        this.particleGreen *= 0.3F;
        this.particleRed *= 0.9F;
        this.particleMaxAge = (int)(Math.random() * 10.0) + 40;
        this.noClip = true;
        this.setParticleTextureIndex((int)(Math.random() * 8.0));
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
        float scaleProgress = (this.particleAge + partialTicks) / this.particleMaxAge;
        scaleProgress = 1.0F - scaleProgress;
        scaleProgress *= scaleProgress;
        scaleProgress = 1.0F - scaleProgress;
        this.particleScale = this.portalParticleScale * scaleProgress;
        super.renderParticle(worldRendererIn, entityIn, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
    }

    @Override
    public int getBrightnessForRender(float partialTicks)
    {
        int brightness = super.getBrightnessForRender(partialTicks);
        float ageProgress = (float)this.particleAge / this.particleMaxAge;
        ageProgress *= ageProgress;
        ageProgress *= ageProgress;
        int blockLight = brightness & 0xFF;
        int skyLight = brightness >> 16 & 0xFF;
        skyLight += (int)(ageProgress * 15.0F * 16.0F);

        if (skyLight > 240)
        {
            skyLight = 240;
        }

        return blockLight | skyLight << 16;
    }

    @Override
    public float getBrightness(float partialTicks)
    {
        float brightness = super.getBrightness(partialTicks);
        float ageProgress = (float)this.particleAge / this.particleMaxAge;
        ageProgress = ageProgress * ageProgress * ageProgress * ageProgress;
        return brightness * (1.0F - ageProgress) + ageProgress;
    }

    @Override
    public void onUpdate()
    {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        float motionFactor = (float)this.particleAge / this.particleMaxAge;
        float ageProgress = motionFactor;
        motionFactor = -motionFactor + motionFactor * motionFactor * 2.0F;
        motionFactor = 1.0F - motionFactor;
        this.posX = this.portalPosX + this.motionX * motionFactor;
        this.posY = this.portalPosY + this.motionY * motionFactor + (1.0F - ageProgress);
        this.posZ = this.portalPosZ + this.motionZ * motionFactor;

        if (this.particleAge++ >= this.particleMaxAge)
        {
            this.setDead();
        }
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
            return new EntityPortalFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        }
    }
}
