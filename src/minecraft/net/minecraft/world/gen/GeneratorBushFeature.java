package net.minecraft.world.gen;

import java.util.Random;
import net.minecraft.block.BlockBush;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

public class GeneratorBushFeature extends WorldGenerator
{
    private BlockBush block;

    public GeneratorBushFeature(BlockBush blockIn)
    {
        this.block = blockIn;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        for (int index = 0; index < 64; index++)
        {
            BlockPos blockPos = position.add(
                                    rand.nextInt(8) - rand.nextInt(8), rand.nextInt(4) - rand.nextInt(4), rand.nextInt(8) - rand.nextInt(8)
                                );

            if (worldIn.isAirBlock(blockPos)
                    && (!worldIn.provider.getHasNoSky() || blockPos.getY() < 255)
                    && this.block.canBlockStay(worldIn, blockPos, this.block.getDefaultState()))
            {
                worldIn.setBlockState(blockPos, this.block.getDefaultState(), 2);
            }
        }

        return true;
    }
}
