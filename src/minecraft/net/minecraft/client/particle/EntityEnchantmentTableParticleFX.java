package net.minecraft.client.particle;

import net.minecraft.world.World;

public class EntityEnchantmentTableParticleFX extends EntityFX
{
    private float oSize;
    private double coordX;
    private double coordY;
    private double coordZ;

    protected EntityEnchantmentTableParticleFX(
        World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeedIn, double ySpeedIn, double zSpeedIn
    )
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        this.motionX = xSpeedIn;
        this.motionY = ySpeedIn;
        this.motionZ = zSpeedIn;
        this.coordX = xCoordIn;
        this.coordY = yCoordIn;
        this.coordZ = zCoordIn;
        this.posX = this.prevPosX = xCoordIn + xSpeedIn;
        this.posY = this.prevPosY = yCoordIn + ySpeedIn;
        this.posZ = this.prevPosZ = zCoordIn + zSpeedIn;
        float colorBrightness = this.rand.nextFloat() * 0.6F + 0.4F;
        this.oSize = this.particleScale = this.rand.nextFloat() * 0.5F + 0.2F;
        this.particleRed = this.particleGreen = this.particleBlue = 1.0F * colorBrightness;
        this.particleGreen *= 0.9F;
        this.particleRed *= 0.9F;
        this.particleMaxAge = (int)(Math.random() * 10.0) + 30;
        this.noClip = true;
        this.setParticleTextureIndex((int)(Math.random() * 26.0 + 1.0 + 224.0));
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
        ageProgress *= ageProgress;
        ageProgress *= ageProgress;
        return brightness * (1.0F - ageProgress) + ageProgress;
    }

    @Override
    public void onUpdate()
    {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        float lifeRemaining = (float)this.particleAge / this.particleMaxAge;
        lifeRemaining = 1.0F - lifeRemaining;
        float descentFactor = 1.0F - lifeRemaining;
        descentFactor *= descentFactor;
        descentFactor *= descentFactor;
        this.posX = this.coordX + this.motionX * lifeRemaining;
        this.posY = this.coordY + this.motionY * lifeRemaining - descentFactor * 1.2F;
        this.posZ = this.coordZ + this.motionZ * lifeRemaining;

        if (this.particleAge++ >= this.particleMaxAge)
        {
            this.setDead();
        }
    }

    public static class EnchantmentTable implements IParticleFactory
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
            return new EntityEnchantmentTableParticleFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        }
    }
}
