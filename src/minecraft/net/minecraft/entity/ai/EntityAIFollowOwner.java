package net.minecraft.entity.ai;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityAIFollowOwner extends EntityAIBase
{
    private EntityTameable thePet;
    private EntityLivingBase theOwner;
    World theWorld;
    private double followSpeed;
    private PathNavigate petPathfinder;
    private int timeToRecalcPath;
    float maxDist;
    float minDist;
    private boolean oldWaterCost;

    public EntityAIFollowOwner(EntityTameable thePetIn, double followSpeedIn, float minDistIn, float maxDistIn)
    {
        this.thePet = thePetIn;
        this.theWorld = thePetIn.worldObj;
        this.followSpeed = followSpeedIn;
        this.petPathfinder = thePetIn.getNavigator();
        this.minDist = minDistIn;
        this.maxDist = maxDistIn;
        this.setMutexBits(3);

        if (!(thePetIn.getNavigator() instanceof PathNavigateGround))
        {
            throw new IllegalArgumentException("Unsupported mob type for FollowOwnerGoal");
        }
    }

    @Override
    public boolean shouldExecute()
    {
        EntityLivingBase owner = this.thePet.getOwner();

        if (owner == null)
        {
            return false;
        }

        if (owner instanceof EntityPlayer && ((EntityPlayer)owner).isSpectator())
        {
            return false;
        }

        if (this.thePet.isSitting())
        {
            return false;
        }

        if (this.thePet.getDistanceSqToEntity(owner) < this.minDist * this.minDist)
        {
            return false;
        }

        this.theOwner = owner;
        return true;
    }

    @Override
    public boolean continueExecuting()
    {
        return !this.petPathfinder.noPath()
               && this.thePet.getDistanceSqToEntity(this.theOwner) > this.maxDist * this.maxDist
               && !this.thePet.isSitting();
    }

    @Override
    public void startExecuting()
    {
        this.timeToRecalcPath = 0;
        this.oldWaterCost = ((PathNavigateGround)this.thePet.getNavigator()).getAvoidsWater();
        ((PathNavigateGround)this.thePet.getNavigator()).setAvoidsWater(false);
    }

    @Override
    public void resetTask()
    {
        this.theOwner = null;
        this.petPathfinder.clearPathEntity();
        ((PathNavigateGround)this.thePet.getNavigator()).setAvoidsWater(true);
    }

    /**
     * Returns true if the block at the given position is air or not a full cube, so the pet can occupy it when
     * teleporting to its owner.
     */
    private boolean isEmptyBlock(BlockPos blockPos)
    {
        IBlockState blockState = this.theWorld.getBlockState(blockPos);
        Block block = blockState.getBlock();
        return block == Blocks.air ? true : !block.isFullCube();
    }

    @Override
    public void updateTask()
    {
        this.thePet.getLookHelper().setLookPositionWithEntity(this.theOwner, 10.0F, this.thePet.getVerticalFaceSpeed());

        if (!this.thePet.isSitting())
        {
            if (--this.timeToRecalcPath <= 0)
            {
                this.timeToRecalcPath = 10;

                if (!this.petPathfinder.tryMoveToEntityLiving(this.theOwner, this.followSpeed))
                {
                    if (!this.thePet.getLeashed())
                    {
                        if (!(this.thePet.getDistanceSqToEntity(this.theOwner) < 144.0))
                        {
                            int startX = MathHelper.floor_double(this.theOwner.posX) - 2;
                            int startZ = MathHelper.floor_double(this.theOwner.posZ) - 2;
                            int y = MathHelper.floor_double(this.theOwner.getEntityBoundingBox().minY);

                            for (int index = 0; index <= 4; index++)
                            {
                                for (int offsetZ = 0; offsetZ <= 4; offsetZ++)
                                {
                                    if ((index < 1 || offsetZ < 1 || index > 3 || offsetZ > 3)
                                            && World.doesBlockHaveSolidTopSurface(this.theWorld, new BlockPos(startX + index, y - 1, startZ + offsetZ))
                                            && this.isEmptyBlock(new BlockPos(startX + index, y, startZ + offsetZ))
                                            && this.isEmptyBlock(new BlockPos(startX + index, y + 1, startZ + offsetZ)))
                                    {
                                        this.thePet
                                        .setLocationAndAngles(startX + index + 0.5F, y, startZ + offsetZ + 0.5F, this.thePet.rotationYaw, this.thePet.rotationPitch);
                                        this.petPathfinder.clearPathEntity();
                                        return;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
