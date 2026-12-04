package net.minecraft.world.pathfinder;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockWall;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;

public class WalkNodeProcessor extends NodeProcessor
{
    private boolean canEnterDoors;
    private boolean canBreakDoors;
    private boolean avoidsWater;
    private boolean canSwim;
    private boolean shouldAvoidWater;

    @Override
    public void initProcessor(IBlockAccess iblockaccessIn, Entity entityIn)
    {
        super.initProcessor(iblockaccessIn, entityIn);
        this.shouldAvoidWater = this.avoidsWater;
    }

    @Override
    public void postProcess()
    {
        super.postProcess();
        this.avoidsWater = this.shouldAvoidWater;
    }

    @Override
    public PathPoint getPathPointTo(Entity entityIn)
    {
        int y_;

        if (this.canSwim && entityIn.isInWater())
        {
            y_ = (int)entityIn.getEntityBoundingBox().minY;
            BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos(
                MathHelper.floor_double(entityIn.posX), y_, MathHelper.floor_double(entityIn.posZ)
            );

            for (Block block = this.blockaccess.getBlockState(blockpos$mutableblockpos).getBlock();
                    block == Blocks.flowing_water || block == Blocks.water;
                    block = this.blockaccess.getBlockState(blockpos$mutableblockpos).getBlock()
                )
            {
                blockpos$mutableblockpos.set(MathHelper.floor_double(entityIn.posX), ++y_, MathHelper.floor_double(entityIn.posZ));
            }

            this.avoidsWater = false;
        }
        else
        {
            y_ = MathHelper.floor_double(entityIn.getEntityBoundingBox().minY + 0.5);
        }

        return this.openPoint(
                   MathHelper.floor_double(entityIn.getEntityBoundingBox().minX), y_, MathHelper.floor_double(entityIn.getEntityBoundingBox().minZ)
               );
    }

    @Override
    public PathPoint getPathPointToCoords(Entity entityIn, double x, double y, double target)
    {
        return this.openPoint(
                   MathHelper.floor_double(x - entityIn.width / 2.0F),
                   MathHelper.floor_double(y),
                   MathHelper.floor_double(target - entityIn.width / 2.0F)
               );
    }

    @Override
    public int findPathOptions(PathPoint[] pathOptions, Entity entityIn, PathPoint currentPoint, PathPoint targetPoint, float maxDistance)
    {
        int optionCount = 0;
        int stepUpHeight = 0;

        if (this.getVerticalOffset(entityIn, currentPoint.xCoord, currentPoint.yCoord + 1, currentPoint.zCoord) == 1)
        {
            stepUpHeight = 1;
        }

        PathPoint safePoint = this.getSafePoint(entityIn, currentPoint.xCoord, currentPoint.yCoord, currentPoint.zCoord + 1, stepUpHeight);
        PathPoint westPoint = this.getSafePoint(entityIn, currentPoint.xCoord - 1, currentPoint.yCoord, currentPoint.zCoord, stepUpHeight);
        PathPoint eastPoint = this.getSafePoint(entityIn, currentPoint.xCoord + 1, currentPoint.yCoord, currentPoint.zCoord, stepUpHeight);
        PathPoint northPoint = this.getSafePoint(entityIn, currentPoint.xCoord, currentPoint.yCoord, currentPoint.zCoord - 1, stepUpHeight);

        if (safePoint != null && !safePoint.visited && safePoint.distanceTo(targetPoint) < maxDistance)
        {
            pathOptions[optionCount++] = safePoint;
        }

        if (westPoint != null && !westPoint.visited && westPoint.distanceTo(targetPoint) < maxDistance)
        {
            pathOptions[optionCount++] = westPoint;
        }

        if (eastPoint != null && !eastPoint.visited && eastPoint.distanceTo(targetPoint) < maxDistance)
        {
            pathOptions[optionCount++] = eastPoint;
        }

        if (northPoint != null && !northPoint.visited && northPoint.distanceTo(targetPoint) < maxDistance)
        {
            pathOptions[optionCount++] = northPoint;
        }

        return optionCount;
    }

    private PathPoint getSafePoint(Entity entityIn, int x, int y, int z, int stepUpHeight)
    {
        PathPoint pathPoint = null;
        int verticalOffset = this.getVerticalOffset(entityIn, x, y, z);

        if (verticalOffset == 2)
        {
            return this.openPoint(x, y, z);
        }

        if (verticalOffset == 1)
        {
            pathPoint = this.openPoint(x, y, z);
        }

        if (pathPoint == null
                && stepUpHeight > 0
                && verticalOffset != -3
                && verticalOffset != -4
                && this.getVerticalOffset(entityIn, x, y + stepUpHeight, z) == 1)
        {
            pathPoint = this.openPoint(x, y + stepUpHeight, z);
            y += stepUpHeight;
        }

        if (pathPoint != null)
        {
            int fallDistance = 0;
            int passabilityBelow = 0;

            while (y > 0)
            {
                passabilityBelow = this.getVerticalOffset(entityIn, x, y - 1, z);

                if (this.avoidsWater && passabilityBelow == -1)
                {
                    return null;
                }

                if (passabilityBelow != 1)
                {
                    break;
                }

                if (fallDistance++ >= entityIn.getMaxFallHeight())
                {
                    return null;
                }

                if (--y <= 0)
                {
                    return null;
                }

                pathPoint = this.openPoint(x, y, z);
            }

            if (passabilityBelow == -2)
            {
                return null;
            }
        }

        return pathPoint;
    }

    private int getVerticalOffset(Entity entityIn, int x, int y, int z)
    {
        return getPassability(
                   this.blockaccess,
                   entityIn,
                   x,
                   y,
                   z,
                   this.entitySizeX,
                   this.entitySizeY,
                   this.entitySizeZ,
                   this.avoidsWater,
                   this.canBreakDoors,
                   this.canEnterDoors
               );
    }

    /**
     * Classifies the entity-sized box at the given position for pathfinding: 1 open, 2 open through water or a
     * trapdoor, 0 blocked, and negative codes for water to avoid, lava, fences or rails, and closed trapdoors.
     */
    public static int getPassability(
        IBlockAccess blockaccessIn,
        Entity entityIn,
        int x,
        int y,
        int z,
        int sizeX,
        int sizeY,
        int sizeZ,
        boolean avoidWater,
        boolean breakDoors,
        boolean enterDoors
    )
    {
        boolean hasWaterOrTrapdoor = false;
        BlockPos blockPos = new BlockPos(entityIn);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = x; index < x + sizeX; index++)
        {
            for (int blockY = y; blockY < y + sizeY; blockY++)
            {
                for (int blockZ = z; blockZ < z + sizeZ; blockZ++)
                {
                    blockpos$mutableblockpos.set(index, blockY, blockZ);
                    Block block = blockaccessIn.getBlockState(blockpos$mutableblockpos).getBlock();

                    if (block.getMaterial() != Material.air)
                    {
                        if (block == Blocks.trapdoor || block == Blocks.iron_trapdoor)
                        {
                            hasWaterOrTrapdoor = true;
                        }
                        else if (block != Blocks.flowing_water && block != Blocks.water)
                        {
                            if (!enterDoors && block instanceof BlockDoor && block.getMaterial() == Material.wood)
                            {
                                return 0;
                            }
                        }
                        else
                        {
                            if (avoidWater)
                            {
                                return -1;
                            }

                            hasWaterOrTrapdoor = true;
                        }

                        if (entityIn.worldObj.getBlockState(blockpos$mutableblockpos).getBlock() instanceof BlockRailBase)
                        {
                            if (!(entityIn.worldObj.getBlockState(blockPos).getBlock() instanceof BlockRailBase)
                                    && !(entityIn.worldObj.getBlockState(blockPos.down()).getBlock() instanceof BlockRailBase))
                            {
                                return -3;
                            }
                        }
                        else if (!block.isPassable(blockaccessIn, blockpos$mutableblockpos)
                                 && (!breakDoors || !(block instanceof BlockDoor) || block.getMaterial() != Material.wood))
                        {
                            if (block instanceof BlockFence || block instanceof BlockFenceGate || block instanceof BlockWall)
                            {
                                return -3;
                            }

                            if (block == Blocks.trapdoor || block == Blocks.iron_trapdoor)
                            {
                                return -4;
                            }

                            Material material = block.getMaterial();

                            if (material != Material.lava)
                            {
                                return 0;
                            }

                            if (!entityIn.isInLava())
                            {
                                return -2;
                            }
                        }
                    }
                }
            }
        }

        return hasWaterOrTrapdoor ? 2 : 1;
    }

    public void setEnterDoors(boolean canEnterDoorsIn)
    {
        this.canEnterDoors = canEnterDoorsIn;
    }

    public void setBreakDoors(boolean canBreakDoorsIn)
    {
        this.canBreakDoors = canBreakDoorsIn;
    }

    public void setAvoidsWater(boolean avoidsWaterIn)
    {
        this.avoidsWater = avoidsWaterIn;
    }

    public void setCanSwim(boolean canSwimIn)
    {
        this.canSwim = canSwimIn;
    }

    public boolean getEnterDoors()
    {
        return this.canEnterDoors;
    }

    public boolean getCanSwim()
    {
        return this.canSwim;
    }

    public boolean getAvoidsWater()
    {
        return this.avoidsWater;
    }
}
