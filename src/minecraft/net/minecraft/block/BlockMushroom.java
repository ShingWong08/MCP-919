package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenBigMushroom;
import net.minecraft.world.gen.feature.WorldGenerator;

public class BlockMushroom extends BlockBush implements IGrowable
{
    protected BlockMushroom()
    {
        float halfWidth = 0.2F;
        this.setBlockBounds(0.5F - halfWidth, 0.0F, 0.5F - halfWidth, 0.5F + halfWidth, halfWidth * 2.0F, 0.5F + halfWidth);
        this.setTickRandomly(true);
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (rand.nextInt(25) == 0)
        {
            int mushroomLimit = 5;
            int searchRadius = 4;

            for (BlockPos blockPos : BlockPos.getAllInBoxMutable(pos.add(-4, -1, -4), pos.add(4, 1, 4)))
            {
                if (worldIn.getBlockState(blockPos).getBlock() == this)
                {
                    if (--mushroomLimit <= 0)
                    {
                        return;
                    }
                }
            }

            BlockPos spreadPos = pos.add(rand.nextInt(3) - 1, rand.nextInt(2) - rand.nextInt(2), rand.nextInt(3) - 1);

            for (int index = 0; index < 4; index++)
            {
                if (worldIn.isAirBlock(spreadPos) && this.canBlockStay(worldIn, spreadPos, this.getDefaultState()))
                {
                    pos = spreadPos;
                }

                spreadPos = pos.add(rand.nextInt(3) - 1, rand.nextInt(2) - rand.nextInt(2), rand.nextInt(3) - 1);
            }

            if (worldIn.isAirBlock(spreadPos) && this.canBlockStay(worldIn, spreadPos, this.getDefaultState()))
            {
                worldIn.setBlockState(spreadPos, this.getDefaultState(), 2);
            }
        }
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        return super.canPlaceBlockAt(worldIn, pos) && this.canBlockStay(worldIn, pos, this.getDefaultState());
    }

    @Override
    protected boolean canPlaceBlockOn(Block ground)
    {
        return ground.isFullBlock();
    }

    @Override
    public boolean canBlockStay(World worldIn, BlockPos pos, IBlockState state)
    {
        if (pos.getY() >= 0 && pos.getY() < 256)
        {
            IBlockState blockState = worldIn.getBlockState(pos.down());

            if (blockState.getBlock() == Blocks.mycelium)
            {
                return true;
            }
            else
            {
                return blockState.getBlock() == Blocks.dirt && blockState.getValue(BlockDirt.VARIANT) == BlockDirt.DirtType.PODZOL
                       ? true
                       : worldIn.getLight(pos) < 13 && this.canPlaceBlockOn(blockState.getBlock());
            }
        }
        else
        {
            return false;
        }
    }

    public boolean generateBigMushroom(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        worldIn.setBlockToAir(pos);
        WorldGenerator worldGenerator = null;

        if (this == Blocks.brown_mushroom)
        {
            worldGenerator = new WorldGenBigMushroom(Blocks.brown_mushroom_block);
        }
        else if (this == Blocks.red_mushroom)
        {
            worldGenerator = new WorldGenBigMushroom(Blocks.red_mushroom_block);
        }

        if (worldGenerator != null && worldGenerator.generate(worldIn, rand, pos))
        {
            return true;
        }

        worldIn.setBlockState(pos, state, 3);
        return false;
    }

    @Override
    public boolean canGrow(World worldIn, BlockPos pos, IBlockState state, boolean isClient)
    {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World worldIn, Random rand, BlockPos pos, IBlockState state)
    {
        return rand.nextFloat() < 0.4;
    }

    @Override
    public void grow(World worldIn, Random rand, BlockPos pos, IBlockState state)
    {
        this.generateBigMushroom(worldIn, pos, state, rand);
    }
}
