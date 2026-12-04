package net.minecraft.entity;

import net.minecraft.block.Block;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public abstract class EntityFlying extends EntityLiving
{
    public EntityFlying(World worldIn)
    {
        super(worldIn);
    }

    @Override
    public void fall(float distance, float damageMultiplier)
    {
    }

    @Override
    protected void updateFallState(double y, boolean onGroundIn, Block blockIn, BlockPos pos)
    {
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward)
    {
        if (this.isInWater())
        {
            this.moveFlying(strafe, forward, 0.02F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.8F;
            this.motionY *= 0.8F;
            this.motionZ *= 0.8F;
        }
        else if (this.isInLava())
        {
            this.moveFlying(strafe, forward, 0.02F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.5;
            this.motionY *= 0.5;
            this.motionZ *= 0.5;
        }
        else
        {
            float slipperinessFactor = 0.91F;

            if (this.onGround)
            {
                slipperinessFactor = this.worldObj
                    .getBlockState(
                        new BlockPos(
                            MathHelper.floor_double(this.posX),
                            MathHelper.floor_double(this.getEntityBoundingBox().minY) - 1,
                            MathHelper.floor_double(this.posZ)
                        )
                    )
                    .getBlock()
                    .slipperiness
                    * 0.91F;
            }

            float accelerationFactor = 0.16277136F / (slipperinessFactor * slipperinessFactor * slipperinessFactor);
            this.moveFlying(strafe, forward, this.onGround ? 0.1F * accelerationFactor : 0.02F);
            slipperinessFactor = 0.91F;

            if (this.onGround)
            {
                slipperinessFactor = this.worldObj
                    .getBlockState(
                        new BlockPos(
                            MathHelper.floor_double(this.posX),
                            MathHelper.floor_double(this.getEntityBoundingBox().minY) - 1,
                            MathHelper.floor_double(this.posZ)
                        )
                    )
                    .getBlock()
                    .slipperiness
                    * 0.91F;
            }

            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= slipperinessFactor;
            this.motionY *= slipperinessFactor;
            this.motionZ *= slipperinessFactor;
        }

        this.prevLimbSwingAmount = this.limbSwingAmount;
        double movedX = this.posX - this.prevPosX;
        double movedZ = this.posZ - this.prevPosZ;
        float limbSwingTarget = MathHelper.sqrt_double(movedX * movedX + movedZ * movedZ) * 4.0F;

        if (limbSwingTarget > 1.0F)
        {
            limbSwingTarget = 1.0F;
        }

        this.limbSwingAmount = this.limbSwingAmount + (limbSwingTarget - this.limbSwingAmount) * 0.4F;
        this.limbSwing = this.limbSwing + this.limbSwingAmount;
    }

    @Override
    public boolean isOnLadder()
    {
        return false;
    }
}
