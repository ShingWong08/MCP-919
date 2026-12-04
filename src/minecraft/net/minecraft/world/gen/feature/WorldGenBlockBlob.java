package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenBlockBlob extends WorldGenerator
{
    private final Block block;
    private final int startRadius;

    public WorldGenBlockBlob(Block blockIn, int startRadiusIn)
    {
        super(false);
        this.block = blockIn;
        this.startRadius = startRadiusIn;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        while (position.getY() > 3)
        {
            if (!worldIn.isAirBlock(position.down()))
            {
                Block block = worldIn.getBlockState(position.down()).getBlock();

                if (block == Blocks.grass || block == Blocks.dirt || block == Blocks.stone)
                {
                    break;
                }
            }

            position = position.down();
        }

        if (position.getY() <= 3)
        {
            return false;
        }

        int startRadius = this.startRadius;

        for (int index = 0; startRadius >= 0 && index < 3; index++)
        {
            int x = startRadius + rand.nextInt(2);
            int y = startRadius + rand.nextInt(2);
            int z = startRadius + rand.nextInt(2);
            float blobRadius = (x + y + z) * 0.333F + 0.5F;

            for (BlockPos blockPos : BlockPos.getAllInBox(position.add(-x, -y, -z), position.add(x, y, z)))
            {
                if (blockPos.distanceSq(position) <= blobRadius * blobRadius)
                {
                    worldIn.setBlockState(blockPos, this.block.getDefaultState(), 4);
                }
            }

            position = position.add(
                              -(startRadius + 1) + rand.nextInt(2 + startRadius * 2), 0 - rand.nextInt(2), -(startRadius + 1) + rand.nextInt(2 + startRadius * 2)
                          );
        }

        return true;
    }
}
