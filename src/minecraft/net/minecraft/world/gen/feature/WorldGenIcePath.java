package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenIcePath extends WorldGenerator
{
    private Block block = Blocks.packed_ice;
    private int basePathWidth;

    public WorldGenIcePath(int basePathWidthIn)
    {
        this.basePathWidth = basePathWidthIn;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        while (worldIn.isAirBlock(position) && position.getY() > 2)
        {
            position = position.down();
        }

        if (worldIn.getBlockState(position).getBlock() != Blocks.snow)
        {
            return false;
        }

        int pathRadius = rand.nextInt(this.basePathWidth - 2) + 2;
        int halfHeight = 1;

        for (int index = position.getX() - pathRadius; index <= position.getX() + pathRadius; index++)
        {
            for (int blockZ = position.getZ() - pathRadius; blockZ <= position.getZ() + pathRadius; blockZ++)
            {
                int offsetX = index - position.getX();
                int offsetZ = blockZ - position.getZ();

                if (offsetX * offsetX + offsetZ * offsetZ <= pathRadius * pathRadius)
                {
                    for (int blockY = position.getY() - halfHeight; blockY <= position.getY() + halfHeight; blockY++)
                    {
                        BlockPos blockPos = new BlockPos(index, blockY, blockZ);
                        Block block = worldIn.getBlockState(blockPos).getBlock();

                        if (block == Blocks.dirt || block == Blocks.snow || block == Blocks.ice)
                        {
                            worldIn.setBlockState(blockPos, this.block.getDefaultState(), 2);
                        }
                    }
                }
            }
        }

        return true;
    }
}
