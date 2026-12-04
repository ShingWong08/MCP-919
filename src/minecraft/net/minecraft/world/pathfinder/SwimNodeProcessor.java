package net.minecraft.world.pathfinder;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;

public class SwimNodeProcessor extends NodeProcessor
{
    @Override
    public void initProcessor(IBlockAccess iblockaccessIn, Entity entityIn)
    {
        super.initProcessor(iblockaccessIn, entityIn);
    }

    @Override
    public void postProcess()
    {
        super.postProcess();
    }

    @Override
    public PathPoint getPathPointTo(Entity entityIn)
    {
        return this.openPoint(
                   MathHelper.floor_double(entityIn.getEntityBoundingBox().minX),
                   MathHelper.floor_double(entityIn.getEntityBoundingBox().minY + 0.5),
                   MathHelper.floor_double(entityIn.getEntityBoundingBox().minZ)
               );
    }

    @Override
    public PathPoint getPathPointToCoords(Entity entityIn, double x, double y, double target)
    {
        return this.openPoint(
                   MathHelper.floor_double(x - entityIn.width / 2.0F),
                   MathHelper.floor_double(y + 0.5),
                   MathHelper.floor_double(target - entityIn.width / 2.0F)
               );
    }

    @Override
    public int findPathOptions(PathPoint[] pathOptions, Entity entityIn, PathPoint currentPoint, PathPoint targetPoint, float maxDistance)
    {
        int optionCount = 0;

        for (EnumFacing facing : EnumFacing.values())
        {
            PathPoint safePoint = this.getSafePoint(
                                      entityIn,
                                      currentPoint.xCoord + facing.getFrontOffsetX(),
                                      currentPoint.yCoord + facing.getFrontOffsetY(),
                                      currentPoint.zCoord + facing.getFrontOffsetZ()
                                  );

            if (safePoint != null && !safePoint.visited && safePoint.distanceTo(targetPoint) < maxDistance)
            {
                pathOptions[optionCount++] = safePoint;
            }
        }

        return optionCount;
    }

    private PathPoint getSafePoint(Entity entityIn, int x, int y, int z)
    {
        int passability = this.getWaterPassability(entityIn, x, y, z);
        return passability == -1 ? this.openPoint(x, y, z) : null;
    }

    /**
     * Returns -1 if every block in the entity-sized box at the given position is water, otherwise 0.
     */
    private int getWaterPassability(Entity entityIn, int x, int y, int z)
    {
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = x; index < x + this.entitySizeX; index++)
        {
            for (int blockY = y; blockY < y + this.entitySizeY; blockY++)
            {
                for (int blockZ = z; blockZ < z + this.entitySizeZ; blockZ++)
                {
                    Block block = this.blockaccess.getBlockState(blockpos$mutableblockpos.set(index, blockY, blockZ)).getBlock();

                    if (block.getMaterial() != Material.water)
                    {
                        return 0;
                    }
                }
            }
        }

        return -1;
    }
}
