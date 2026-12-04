package net.minecraft.client.particle;

import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityFlameFX extends EntityFX
{
    private float flameScale;

    protected EntityFlameFX(World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeedIn, double ySpeedIn, double zSpeedIn)
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        this.motionX = this.motionX * 0.01F + xSpeedIn;
        this.motionY = this.motionY * 0.01F + ySpeedIn;
        this.motionZ = this.motionZ * 0.01F + zSpeedIn;
        this.posX = this.posX + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.05F;
        this.posY = this.posY + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.05F;
        this.posZ = this.posZ + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.05F;
        this.flameScale = this.particleScale;
        this.particleRed = this.particleGreen = this.particleBlue = 1.0F;
        this.particleMaxAge = (int)(8.0 / (Math.random() * 0.8 + 0.2)) + 4;
        this.noClip = true;
        this.setParticleTextureIndex(48);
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
        float ageProgress = (this.particleAge + partialTicks) / this.particleMaxAge;
        this.particleScale = this.flameScale * (1.0F - ageProgress * ageProgress * 0.5F);
        super.renderParticle(worldRendererIn, entityIn, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
    }

    @Override
    public int getBrightnessForRender(float partialTicks)
    {
        float ageProgress = (this.particleAge + partialTicks) / this.particleMaxAge;
        ageProgress = MathHelper.clamp_float(ageProgress, 0.0F, 1.0F);
        int brightness = super.getBrightnessForRender(partialTicks);
        int blockLight = brightness & 0xFF;
        int skyLight = brightness >> 16 & 0xFF;
        blockLight += (int)(ageProgress * 15.0F * 16.0F);

        if (blockLight > 240)
        {
            blockLight = 240;
        }

        return blockLight | skyLight << 16;
    }

    @Override
    public float getBrightness(float partialTicks)
    {
        float ageProgress = (this.particleAge + partialTicks) / this.particleMaxAge;
        ageProgress = MathHelper.clamp_float(ageProgress, 0.0F, 1.0F);
        float brightness = super.getBrightness(partialTicks);
        return brightness * ageProgress + (1.0F - ageProgress);
    }

    @Override
    public void onUpdate()
    {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;

        if (this.particleAge++ >= this.particleMaxAge)
        {
            this.setDead();
        }

        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.96F;
        this.motionY *= 0.96F;
        this.motionZ *= 0.96F;

        if (this.onGround)
        {
            this.motionX *= 0.7F;
            this.motionZ *= 0.7F;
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
            return new EntityFlameFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        }
    }
}
