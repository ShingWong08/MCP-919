package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.BlockVine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class WorldGenVines extends WorldGenerator
{
    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        while (position.getY() < 128)
        {
            if (worldIn.isAirBlock(position))
            {
                for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL.facings())
                {
                    if (Blocks.vine.canPlaceBlockOnSide(worldIn, position, facing))
                    {
                        IBlockState blockState = Blocks.vine
                                                  .getDefaultState()
                                                  .withProperty(BlockVine.NORTH, facing == EnumFacing.NORTH)
                                                  .withProperty(BlockVine.EAST, facing == EnumFacing.EAST)
                                                  .withProperty(BlockVine.SOUTH, facing == EnumFacing.SOUTH)
                                                  .withProperty(BlockVine.WEST, facing == EnumFacing.WEST);
                        worldIn.setBlockState(position, blockState, 2);
                        break;
                    }
                }
            }
            else
            {
                position = position.add(rand.nextInt(4) - rand.nextInt(4), 0, rand.nextInt(4) - rand.nextInt(4));
            }

            position = position.up();
        }

        return true;
    }
}
