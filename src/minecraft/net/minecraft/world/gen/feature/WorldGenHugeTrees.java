package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public abstract class WorldGenHugeTrees extends WorldGenAbstractTree
{
    protected final int baseHeight;
    protected final IBlockState woodMetadata;
    protected final IBlockState leavesMetadata;
    protected int extraRandomHeight;

    public WorldGenHugeTrees(boolean notify, int baseHeightIn, int extraRandomHeightIn, IBlockState woodMetadataIn, IBlockState leavesMetadataIn)
    {
        super(notify);
        this.baseHeight = baseHeightIn;
        this.extraRandomHeight = extraRandomHeightIn;
        this.woodMetadata = woodMetadataIn;
        this.leavesMetadata = leavesMetadataIn;
    }

    /**
     * calculates the height based on this trees base height and its extra random height
     */
    protected int getHeight(Random rand)
    {
        int treeHeight = rand.nextInt(3) + this.baseHeight;

        if (this.extraRandomHeight > 1)
        {
            treeHeight += rand.nextInt(this.extraRandomHeight);
        }

        return treeHeight;
    }

    /**
     * returns whether or not there is space for a tree to grow at a certain position
     */
    private boolean isSpaceAt(World worldIn, BlockPos leavesPos, int height)
    {
        boolean hasSpace = true;

        if (leavesPos.getY() >= 1 && leavesPos.getY() + height + 1 <= 256)
        {
            for (int index = 0; index <= 1 + height; index++)
            {
                int checkRadius = 2;

                if (index == 0)
                {
                    checkRadius = 1;
                }
                else if (index >= 1 + height - 2)
                {
                    checkRadius = 2;
                }

                for (int checkOffsetX = -checkRadius; checkOffsetX <= checkRadius && hasSpace; checkOffsetX++)
                {
                    for (int checkOffsetZ = -checkRadius; checkOffsetZ <= checkRadius && hasSpace; checkOffsetZ++)
                    {
                        if (leavesPos.getY() + index < 0
                                || leavesPos.getY() + index >= 256
                                || !this.canGrowInto(worldIn.getBlockState(leavesPos.add(checkOffsetX, index, checkOffsetZ)).getBlock()))
                        {
                            hasSpace = false;
                        }
                    }
                }
            }

            return hasSpace;
        }
        else
        {
            return false;
        }
    }

    /**
     * returns whether or not there is dirt underneath the block where the tree will be grown.
     * It also generates dirt around the block in a 2x2 square if there is dirt underneath the blockpos.
     */
    private boolean ensureDirtsUnderneath(BlockPos pos, World worldIn)
    {
        BlockPos blockPos = pos.down();
        Block block = worldIn.getBlockState(blockPos).getBlock();

        if ((block == Blocks.grass || block == Blocks.dirt) && pos.getY() >= 2)
        {
            this.setDirtAt(worldIn, blockPos);
            this.setDirtAt(worldIn, blockPos.east());
            this.setDirtAt(worldIn, blockPos.south());
            this.setDirtAt(worldIn, blockPos.south().east());
            return true;
        }
        else
        {
            return false;
        }
    }

    /**
     * returns whether or not a tree can grow at a specific position.
     * If it can, it generates surrounding dirt underneath.
     */
    protected boolean ensureGrowable(World worldIn, Random rand, BlockPos treePos, int height)
    {
        return this.isSpaceAt(worldIn, treePos, height) && this.ensureDirtsUnderneath(treePos, worldIn);
    }

    /**
     * grow leaves in a circle with the outsides being within the circle
     */
    protected void growLeavesLayerStrict(World worldIn, BlockPos layerCenter, int width)
    {
        int radiusSquared = width * width;

        for (int index = -width; index <= width + 1; index++)
        {
            for (int offsetZ = -width; offsetZ <= width + 1; offsetZ++)
            {
                int shiftedOffsetX = index - 1;
                int shiftedOffsetZ = offsetZ - 1;

                if (index * index + offsetZ * offsetZ <= radiusSquared || shiftedOffsetX * shiftedOffsetX + shiftedOffsetZ * shiftedOffsetZ <= radiusSquared || index * index + shiftedOffsetZ * shiftedOffsetZ <= radiusSquared || shiftedOffsetX * shiftedOffsetX + offsetZ * offsetZ <= radiusSquared)
                {
                    BlockPos blockPos = layerCenter.add(index, 0, offsetZ);
                    Material material = worldIn.getBlockState(blockPos).getBlock().getMaterial();

                    if (material == Material.air || material == Material.leaves)
                    {
                        this.setBlockAndNotifyAdequately(worldIn, blockPos, this.leavesMetadata);
                    }
                }
            }
        }
    }

    /**
     * grow leaves in a circle
     */
    protected void growLeavesLayer(World worldIn, BlockPos layerCenter, int width)
    {
        int radiusSquared = width * width;

        for (int index = -width; index <= width; index++)
        {
            for (int offsetZ = -width; offsetZ <= width; offsetZ++)
            {
                if (index * index + offsetZ * offsetZ <= radiusSquared)
                {
                    BlockPos blockPos = layerCenter.add(index, 0, offsetZ);
                    Material material = worldIn.getBlockState(blockPos).getBlock().getMaterial();

                    if (material == Material.air || material == Material.leaves)
                    {
                        this.setBlockAndNotifyAdequately(worldIn, blockPos, this.leavesMetadata);
                    }
                }
            }
        }
    }
}
