package net.minecraft.client.particle;

import java.util.Random;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntitySpellParticleFX extends EntityFX
{
    private static final Random RANDOM = new Random();
    private int baseSpellTextureIndex = 128;

    protected EntitySpellParticleFX(
        World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeed, double ySpeed, double zSpeed
    )
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, 0.5 - RANDOM.nextDouble(), ySpeed, 0.5 - RANDOM.nextDouble());
        this.motionY *= 0.2F;

        if (xSpeed == 0.0 && zSpeed == 0.0)
        {
            this.motionX *= 0.1F;
            this.motionZ *= 0.1F;
        }

        this.particleScale *= 0.75F;
        this.particleMaxAge = (int)(8.0 / (Math.random() * 0.8 + 0.2));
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
        float ageProgress = (this.particleAge + partialTicks) / this.particleMaxAge * 32.0F;
        ageProgress = MathHelper.clamp_float(ageProgress, 0.0F, 1.0F);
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

        this.setParticleTextureIndex(this.baseSpellTextureIndex + (7 - this.particleAge * 8 / this.particleMaxAge));
        this.motionY += 0.004;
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

    public void setBaseSpellTextureIndex(int baseSpellTextureIndexIn)
    {
        this.baseSpellTextureIndex = baseSpellTextureIndexIn;
    }

    public static class AmbientMobFactory implements IParticleFactory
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
            EntityFX entityFX = new EntitySpellParticleFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
            entityFX.setAlphaF(0.15F);
            entityFX.setRBGColorF((float)xSpeedIn, (float)ySpeedIn, (float)zSpeedIn);
            return entityFX;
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
            return new EntitySpellParticleFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        }
    }

    public static class InstantFactory implements IParticleFactory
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
            EntityFX entityFX = new EntitySpellParticleFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
            ((EntitySpellParticleFX)entityFX).setBaseSpellTextureIndex(144);
            return entityFX;
        }
    }

    public static class MobFactory implements IParticleFactory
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
            EntityFX entityFX = new EntitySpellParticleFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
            entityFX.setRBGColorF((float)xSpeedIn, (float)ySpeedIn, (float)zSpeedIn);
            return entityFX;
        }
    }

    public static class WitchFactory implements IParticleFactory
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
            EntityFX entityFX = new EntitySpellParticleFX(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
            ((EntitySpellParticleFX)entityFX).setBaseSpellTextureIndex(144);
            float colorBrightness = worldIn.rand.nextFloat() * 0.5F + 0.35F;
            entityFX.setRBGColorF(1.0F * colorBrightness, 0.0F * colorBrightness, 1.0F * colorBrightness);
            return entityFX;
        }
    }
}
