package net.minecraft.entity;

import net.minecraft.util.MathHelper;

public class EntityBodyHelper
{
    private EntityLivingBase theLiving;
    private int rotationTickCounter;
    private float prevRenderYawHead;

    public EntityBodyHelper(EntityLivingBase livingIn)
    {
        this.theLiving = livingIn;
    }

    public void updateRenderAngles()
    {
        double movedX = this.theLiving.posX - this.theLiving.prevPosX;
        double movedZ = this.theLiving.posZ - this.theLiving.prevPosZ;

        if (movedX * movedX + movedZ * movedZ > 2.5000003E-7F)
        {
            this.theLiving.renderYawOffset = this.theLiving.rotationYaw;
            this.theLiving.rotationYawHead = this.computeAngleWithBound(this.theLiving.renderYawOffset, this.theLiving.rotationYawHead, 75.0F);
            this.prevRenderYawHead = this.theLiving.rotationYawHead;
            this.rotationTickCounter = 0;
        }
        else
        {
            float maxYawOffset = 75.0F;

            if (Math.abs(this.theLiving.rotationYawHead - this.prevRenderYawHead) > 15.0F)
            {
                this.rotationTickCounter = 0;
                this.prevRenderYawHead = this.theLiving.rotationYawHead;
            }
            else
            {
                this.rotationTickCounter++;
                int turnDelayTicks = 10;

                if (this.rotationTickCounter > 10)
                {
                    maxYawOffset = Math.max(1.0F - (this.rotationTickCounter - 10) / 10.0F, 0.0F) * 75.0F;
                }
            }

            this.theLiving.renderYawOffset = this.computeAngleWithBound(this.theLiving.rotationYawHead, this.theLiving.renderYawOffset, maxYawOffset);
        }
    }

    private float computeAngleWithBound(float anchorAngle, float targetAngle, float maxDeviation)
    {
        float angleDifference = MathHelper.wrapAngleTo180_float(anchorAngle - targetAngle);

        if (angleDifference < -maxDeviation)
        {
            angleDifference = -maxDeviation;
        }

        if (angleDifference >= maxDeviation)
        {
            angleDifference = maxDeviation;
        }

        return anchorAngle - angleDifference;
    }
}
