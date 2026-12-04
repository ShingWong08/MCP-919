package net.minecraft.world.gen.feature;

import com.google.common.base.Predicates;
import java.util.Random;
import net.minecraft.block.BlockSand;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockStateHelper;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class WorldGenDesertWells extends WorldGenerator
{
    private static final BlockStateHelper IS_SAND = BlockStateHelper.forBlock(Blocks.sand)
        .where(BlockSand.VARIANT, Predicates.equalTo(BlockSand.EnumType.SAND));
    private final IBlockState sandSlab = Blocks.stone_slab
        .getDefaultState()
        .withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.SAND)
        .withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.BOTTOM);
    private final IBlockState sandstone = Blocks.sandstone.getDefaultState();
    private final IBlockState water = Blocks.flowing_water.getDefaultState();

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        while (worldIn.isAirBlock(position) && position.getY() > 2)
        {
            position = position.down();
        }

        if (!IS_SAND.apply(worldIn.getBlockState(position)))
        {
            return false;
        }

        for (int index = -2; index <= 2; index++)
        {
            for (int checkOffsetZ = -2; checkOffsetZ <= 2; checkOffsetZ++)
            {
                if (worldIn.isAirBlock(position.add(index, -1, checkOffsetZ)) && worldIn.isAirBlock(position.add(index, -2, checkOffsetZ)))
                {
                    return false;
                }
            }
        }

        for (int floorOffsetY = -1; floorOffsetY <= 0; floorOffsetY++)
        {
            for (int floorOffsetX = -2; floorOffsetX <= 2; floorOffsetX++)
            {
                for (int floorOffsetZ = -2; floorOffsetZ <= 2; floorOffsetZ++)
                {
                    worldIn.setBlockState(position.add(floorOffsetX, floorOffsetY, floorOffsetZ), this.sandstone, 2);
                }
            }
        }

        worldIn.setBlockState(position, this.water, 2);

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            worldIn.setBlockState(position.offset(facing), this.water, 2);
        }

        for (int wallOffsetX = -2; wallOffsetX <= 2; wallOffsetX++)
        {
            for (int wallOffsetZ = -2; wallOffsetZ <= 2; wallOffsetZ++)
            {
                if (wallOffsetX == -2 || wallOffsetX == 2 || wallOffsetZ == -2 || wallOffsetZ == 2)
                {
                    worldIn.setBlockState(position.add(wallOffsetX, 1, wallOffsetZ), this.sandstone, 2);
                }
            }
        }

        worldIn.setBlockState(position.add(2, 1, 0), this.sandSlab, 2);
        worldIn.setBlockState(position.add(-2, 1, 0), this.sandSlab, 2);
        worldIn.setBlockState(position.add(0, 1, 2), this.sandSlab, 2);
        worldIn.setBlockState(position.add(0, 1, -2), this.sandSlab, 2);

        for (int roofOffsetX = -1; roofOffsetX <= 1; roofOffsetX++)
        {
            for (int roofOffsetZ = -1; roofOffsetZ <= 1; roofOffsetZ++)
            {
                if (roofOffsetX == 0 && roofOffsetZ == 0)
                {
                    worldIn.setBlockState(position.add(roofOffsetX, 4, roofOffsetZ), this.sandstone, 2);
                }
                else
                {
                    worldIn.setBlockState(position.add(roofOffsetX, 4, roofOffsetZ), this.sandSlab, 2);
                }
            }
        }

        for (int pillarOffsetY = 1; pillarOffsetY <= 3; pillarOffsetY++)
        {
            worldIn.setBlockState(position.add(-1, pillarOffsetY, -1), this.sandstone, 2);
            worldIn.setBlockState(position.add(-1, pillarOffsetY, 1), this.sandstone, 2);
            worldIn.setBlockState(position.add(1, pillarOffsetY, -1), this.sandstone, 2);
            worldIn.setBlockState(position.add(1, pillarOffsetY, 1), this.sandstone, 2);
        }

        return true;
    }
}
