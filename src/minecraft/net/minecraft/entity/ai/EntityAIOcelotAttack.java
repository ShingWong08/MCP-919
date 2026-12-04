package net.minecraft.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

public class EntityAIOcelotAttack extends EntityAIBase
{
    World theWorld;
    EntityLiving theEntity;
    EntityLivingBase theVictim;
    int attackCountdown;

    public EntityAIOcelotAttack(EntityLiving theEntityIn)
    {
        this.theEntity = theEntityIn;
        this.theWorld = theEntityIn.worldObj;
        this.setMutexBits(3);
    }

    @Override
    public boolean shouldExecute()
    {
        EntityLivingBase attackTarget = this.theEntity.getAttackTarget();

        if (attackTarget == null)
        {
            return false;
        }

        this.theVictim = attackTarget;
        return true;
    }

    @Override
    public boolean continueExecuting()
    {
        if (!this.theVictim.isEntityAlive())
        {
            return false;
        }
        else
        {
            return this.theEntity.getDistanceSqToEntity(this.theVictim) > 225.0 ? false : !this.theEntity.getNavigator().noPath() || this.shouldExecute();
        }
    }

    @Override
    public void resetTask()
    {
        this.theVictim = null;
        this.theEntity.getNavigator().clearPathEntity();
    }

    @Override
    public void updateTask()
    {
        this.theEntity.getLookHelper().setLookPositionWithEntity(this.theVictim, 30.0F, 30.0F);
        double attackReachSq = this.theEntity.width * 2.0F * (this.theEntity.width * 2.0F);
        double distanceSq = this.theEntity
                    .getDistanceSq(this.theVictim.posX, this.theVictim.getEntityBoundingBox().minY, this.theVictim.posZ);
        double speedIn = 0.8;

        if (distanceSq > attackReachSq && distanceSq < 16.0)
        {
            speedIn = 1.33;
        }
        else if (distanceSq < 225.0)
        {
            speedIn = 0.6;
        }

        this.theEntity.getNavigator().tryMoveToEntityLiving(this.theVictim, speedIn);
        this.attackCountdown = Math.max(this.attackCountdown - 1, 0);

        if (!(distanceSq > attackReachSq))
        {
            if (this.attackCountdown <= 0)
            {
                this.attackCountdown = 20;
                this.theEntity.attackEntityAsMob(this.theVictim);
            }
        }
    }
}
