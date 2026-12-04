package net.minecraft.client.particle;

import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public class EntityParticleEmitter extends EntityFX
{
    private Entity attachedEntity;
    private int age;
    private int lifetime;
    private EnumParticleTypes particleTypes;

    public EntityParticleEmitter(World worldIn, Entity entity, EnumParticleTypes particleTypesIn)
    {
        super(
            worldIn,
            entity.posX,
            entity.getEntityBoundingBox().minY + entity.height / 2.0F,
            entity.posZ,
            entity.motionX,
            entity.motionY,
            entity.motionZ
        );
        this.attachedEntity = entity;
        this.lifetime = 3;
        this.particleTypes = particleTypesIn;
        this.onUpdate();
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
    }

    @Override
    public void onUpdate()
    {
        for (int index = 0; index < 16; index++)
        {
            double xOffset = this.rand.nextFloat() * 2.0F - 1.0F;
            double yOffset = this.rand.nextFloat() * 2.0F - 1.0F;
            double zOffset = this.rand.nextFloat() * 2.0F - 1.0F;

            if (!(xOffset * xOffset + yOffset * yOffset + zOffset * zOffset > 1.0))
            {
                double xCoord = this.attachedEntity.posX + xOffset * this.attachedEntity.width / 4.0;
                double yCoord = this.attachedEntity.getEntityBoundingBox().minY
                            + this.attachedEntity.height / 2.0F
                            + yOffset * this.attachedEntity.height / 4.0;
                double zCoord = this.attachedEntity.posZ + zOffset * this.attachedEntity.width / 4.0;
                this.worldObj.spawnParticle(this.particleTypes, false, xCoord, yCoord, zCoord, xOffset, yOffset + 0.2, zOffset);
            }
        }

        this.age++;

        if (this.age >= this.lifetime)
        {
            this.setDead();
        }
    }

    @Override
    public int getFXLayer()
    {
        return 3;
    }
}
