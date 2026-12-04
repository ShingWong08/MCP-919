package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenClay extends WorldGenerator
{
    private Block block = Blocks.clay;
    private int numberOfBlocks;

    public WorldGenClay(int numberOfBlocks)
    {
        this.numberOfBlocks = numberOfBlocks;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        if (worldIn.getBlockState(position).getBlock().getMaterial() != Material.water)
        {
            return false;
        }

        int patchRadius = rand.nextInt(this.numberOfBlocks - 2) + 2;
        int halfHeight = 1;

        for (int index = position.getX() - patchRadius; index <= position.getX() + patchRadius; index++)
        {
            for (int blockZ = position.getZ() - patchRadius; blockZ <= position.getZ() + patchRadius; blockZ++)
            {
                int offsetX = index - position.getX();
                int offsetZ = blockZ - position.getZ();

                if (offsetX * offsetX + offsetZ * offsetZ <= patchRadius * patchRadius)
                {
                    for (int blockY = position.getY() - halfHeight; blockY <= position.getY() + halfHeight; blockY++)
                    {
                        BlockPos blockPos = new BlockPos(index, blockY, blockZ);
                        Block block = worldIn.getBlockState(blockPos).getBlock();

                        if (block == Blocks.dirt || block == Blocks.clay)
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
