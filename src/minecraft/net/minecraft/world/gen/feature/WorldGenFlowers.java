package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenFlowers extends WorldGenerator
{
    private BlockFlower flower;
    private IBlockState state;

    public WorldGenFlowers(BlockFlower flowerIn, BlockFlower.EnumFlowerType type)
    {
        this.setGeneratedBlock(flowerIn, type);
    }

    public void setGeneratedBlock(BlockFlower flowerIn, BlockFlower.EnumFlowerType typeIn)
    {
        this.flower = flowerIn;
        this.state = flowerIn.getDefaultState().withProperty(flowerIn.getTypeProperty(), typeIn);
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
                    && this.flower.canBlockStay(worldIn, blockPos, this.state))
            {
                worldIn.setBlockState(blockPos, this.state, 2);
            }
        }

        return true;
    }
}
