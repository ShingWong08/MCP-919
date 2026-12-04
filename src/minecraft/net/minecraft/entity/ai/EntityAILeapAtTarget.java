package net.minecraft.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

public class EntityAILeapAtTarget extends EntityAIBase
{
    EntityLiving leaper;
    EntityLivingBase leapTarget;
    float leapMotionY;

    public EntityAILeapAtTarget(EntityLiving leapingEntity, float leapMotionYIn)
    {
        this.leaper = leapingEntity;
        this.leapMotionY = leapMotionYIn;
        this.setMutexBits(5);
    }

    @Override
    public boolean shouldExecute()
    {
        this.leapTarget = this.leaper.getAttackTarget();

        if (this.leapTarget == null)
        {
            return false;
        }
        else
        {
            double distanceSqToEntity = this.leaper.getDistanceSqToEntity(this.leapTarget);

            if (distanceSqToEntity < 4.0 || distanceSqToEntity > 16.0)
            {
                return false;
            }
            else
            {
                return !this.leaper.onGround ? false : this.leaper.getRNG().nextInt(5) == 0;
            }
        }
    }

    @Override
    public boolean continueExecuting()
    {
        return !this.leaper.onGround;
    }

    @Override
    public void startExecuting()
    {
        double deltaX = this.leapTarget.posX - this.leaper.posX;
        double deltaZ = this.leapTarget.posZ - this.leaper.posZ;
        float horizontalDistance = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ);
        this.leaper.motionX = this.leaper.motionX + (deltaX / horizontalDistance * 0.5 * 0.8F + this.leaper.motionX * 0.2F);
        this.leaper.motionZ = this.leaper.motionZ + (deltaZ / horizontalDistance * 0.5 * 0.8F + this.leaper.motionZ * 0.2F);
        this.leaper.motionY = this.leapMotionY;
    }
}
