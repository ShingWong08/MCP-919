package net.minecraft.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.MathHelper;

public class EntityMoveHelper
{
    protected EntityLiving entity;
    protected double posX;
    protected double posY;
    protected double posZ;
    protected double speed;
    protected boolean update;

    public EntityMoveHelper(EntityLiving entitylivingIn)
    {
        this.entity = entitylivingIn;
        this.posX = entitylivingIn.posX;
        this.posY = entitylivingIn.posY;
        this.posZ = entitylivingIn.posZ;
    }

    public boolean isUpdating()
    {
        return this.update;
    }

    public double getSpeed()
    {
        return this.speed;
    }

    public void setMoveTo(double x, double y, double z, double speedIn)
    {
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.speed = speedIn;
        this.update = true;
    }

    public void onUpdateMoveHelper()
    {
        this.entity.setMoveForward(0.0F);

        if (this.update)
        {
            this.update = false;
            int feetBlockY = MathHelper.floor_double(this.entity.getEntityBoundingBox().minY + 0.5);
            double deltaX = this.posX - this.entity.posX;
            double deltaZ = this.posZ - this.entity.posZ;
            double deltaY = this.posY - feetBlockY;
            double distanceSq = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;

            if (!(distanceSq < 2.5000003E-7F))
            {
                float targetAngle = (float)(MathHelper.atan2(deltaZ, deltaX) * 180.0 / (float) Math.PI) - 90.0F;
                this.entity.rotationYaw = this.limitAngle(this.entity.rotationYaw, targetAngle, 30.0F);
                this.entity
                .setAIMoveSpeed((float)(this.speed * this.entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()));

                if (deltaY > 0.0 && deltaX * deltaX + deltaZ * deltaZ < 1.0)
                {
                    this.entity.getJumpHelper().setJumping();
                }
            }
        }
    }

    protected float limitAngle(float sourceAngle, float targetAngle, float maximumChange)
    {
        float angleChange = MathHelper.wrapAngleTo180_float(targetAngle - sourceAngle);

        if (angleChange > maximumChange)
        {
            angleChange = maximumChange;
        }

        if (angleChange < -maximumChange)
        {
            angleChange = -maximumChange;
        }

        float newAngle = sourceAngle + angleChange;

        if (newAngle < 0.0F)
        {
            newAngle += 360.0F;
        }
        else if (newAngle > 360.0F)
        {
            newAngle -= 360.0F;
        }

        return newAngle;
    }

    public double getX()
    {
        return this.posX;
    }

    public double getY()
    {
        return this.posY;
    }

    public double getZ()
    {
        return this.posZ;
    }
}
