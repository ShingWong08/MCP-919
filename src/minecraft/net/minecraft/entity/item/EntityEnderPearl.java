package net.minecraft.entity.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEndermite;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

public class EntityEnderPearl extends EntityThrowable
{
    private EntityLivingBase perlThrower;

    public EntityEnderPearl(World worldIn)
    {
        super(worldIn);
    }

    public EntityEnderPearl(World worldIn, EntityLivingBase throwerIn)
    {
        super(worldIn, throwerIn);
        this.perlThrower = throwerIn;
    }

    public EntityEnderPearl(World worldIn, double x, double y, double z)
    {
        super(worldIn, x, y, z);
    }

    @Override
    protected void onImpact(MovingObjectPosition result)
    {
        EntityLivingBase thrower = this.getThrower();

        if (result.entityHit != null)
        {
            if (result.entityHit == this.perlThrower)
            {
                return;
            }

            result.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, thrower), 0.0F);
        }

        for (int index = 0; index < 32; index++)
        {
            this.worldObj
            .spawnParticle(
                EnumParticleTypes.PORTAL,
                this.posX,
                this.posY + this.rand.nextDouble() * 2.0,
                this.posZ,
                this.rand.nextGaussian(),
                0.0,
                this.rand.nextGaussian()
            );
        }

        if (!this.worldObj.isRemote)
        {
            if (thrower instanceof EntityPlayerMP)
            {
                EntityPlayerMP entityPlayerMP = (EntityPlayerMP)thrower;

                if (entityPlayerMP.playerNetServerHandler.getNetworkManager().isChannelOpen()
                        && entityPlayerMP.worldObj == this.worldObj
                        && !entityPlayerMP.isPlayerSleeping())
                {
                    if (this.rand.nextFloat() < 0.05F && this.worldObj.getGameRules().getBoolean("doMobSpawning"))
                    {
                        EntityEndermite entityEndermite = new EntityEndermite(this.worldObj);
                        entityEndermite.setSpawnedByPlayer(true);
                        entityEndermite.setLocationAndAngles(
                            thrower.posX,
                            thrower.posY,
                            thrower.posZ,
                            thrower.rotationYaw,
                            thrower.rotationPitch
                        );
                        this.worldObj.spawnEntityInWorld(entityEndermite);
                    }

                    if (thrower.isRiding())
                    {
                        thrower.mountEntity(null);
                    }

                    thrower.setPositionAndUpdate(this.posX, this.posY, this.posZ);
                    thrower.fallDistance = 0.0F;
                    thrower.attackEntityFrom(DamageSource.fall, 5.0F);
                }
            }
            else if (thrower != null)
            {
                thrower.setPositionAndUpdate(this.posX, this.posY, this.posZ);
                thrower.fallDistance = 0.0F;
            }

            this.setDead();
        }
    }

    @Override
    public void onUpdate()
    {
        EntityLivingBase thrower = this.getThrower();

        if (thrower != null && thrower instanceof EntityPlayer && !thrower.isEntityAlive())
        {
            this.setDead();
        }
        else
        {
            super.onUpdate();
        }
    }
}
