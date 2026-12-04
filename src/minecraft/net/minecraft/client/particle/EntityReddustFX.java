package net.minecraft.client.particle;

import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityReddustFX extends EntityFX
{
    float reddustParticleScale;

    protected EntityReddustFX(
        World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, float red, float green, float blue
    )
    {
        this(worldIn, xCoordIn, yCoordIn, zCoordIn, 1.0F, red, green, blue);
    }

    protected EntityReddustFX(
        World worldIn,
        double xCoordIn,
        double yCoordIn,
        double zCoordIn,
        float scale,
        float red,
        float green,
        float blue
    )
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, 0.0, 0.0, 0.0);
        this.motionX *= 0.1F;
        this.motionY *= 0.1F;
        this.motionZ *= 0.1F;

        if (red == 0.0F)
        {
            red = 1.0F;
        }

        float colorBrightness = (float)Math.random() * 0.4F + 0.6F;
        this.particleRed = ((float)(Math.random() * 0.2F) + 0.8F) * red * colorBrightness;
        this.particleGreen = ((float)(Math.random() * 0.2F) + 0.8F) * green * colorBrightness;
        this.particleBlue = ((float)(Math.random() * 0.2F) + 0.8F) * blue * colorBrightness;
        this.particleScale *= 0.75F;
        this.particleScale *= scale;
        this.reddustParticleScale = this.particleScale;
        this.particleMaxAge = (int)(8.0 / (Math.random() * 0.8 + 0.2));
        this.particleMaxAge = (int)(this.particleMaxAge * scale);
        this.noClip = false;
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
        float scaleProgress = (this.particleAge + partialTicks) / this.particleMaxAge * 32.0F;
        scaleProgress = MathHelper.clamp_float(scaleProgress, 0.0F, 1.0F);
        this.particleScale = this.reddustParticleScale * scaleProgress;
        super.renderParticle(worldRendererIn, entityIn, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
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

        this.setParticleTextureIndex(7 - this.particleAge * 8 / this.particleMaxAge);
        this.moveEntity(this.motionX, this.motionY, this.motionZ);

        if (this.posY == this.prevPosY)
        {
            this.motionX *= 1.1;
            this.motionZ *= 1.1;
        }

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
            return new EntityReddustFX(worldIn, xCoordIn, yCoordIn, zCoordIn, (float)xSpeedIn, (float)ySpeedIn, (float)zSpeedIn);
        }
    }
}
