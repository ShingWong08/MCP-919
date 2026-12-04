package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class BlockCrops extends BlockBush implements IGrowable
{
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 7);

    protected BlockCrops()
    {
        this.setDefaultState(this.blockState.getBaseState().withProperty(AGE, 0));
        this.setTickRandomly(true);
        float halfWidth = 0.5F;
        this.setBlockBounds(0.5F - halfWidth, 0.0F, 0.5F - halfWidth, 0.5F + halfWidth, 0.25F, 0.5F + halfWidth);
        this.setCreativeTab(null);
        this.setHardness(0.0F);
        this.setStepSound(soundTypeGrass);
        this.disableStats();
    }

    @Override
    protected boolean canPlaceBlockOn(Block ground)
    {
        return ground == Blocks.farmland;
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        super.updateTick(worldIn, pos, state, rand);

        if (worldIn.getLightFromNeighbors(pos.up()) >= 9)
        {
            int value = state.getValue(AGE);

            if (value < 7)
            {
                float growthChance = getGrowthChance(this, worldIn, pos);

                if (rand.nextInt((int)(25.0F / growthChance) + 1) == 0)
                {
                    worldIn.setBlockState(pos, state.withProperty(AGE, value + 1), 2);
                }
            }
        }
    }

    public void grow(World worldIn, BlockPos pos, IBlockState state)
    {
        int value = state.getValue(AGE) + MathHelper.getRandomIntegerInRange(worldIn.rand, 2, 5);

        if (value > 7)
        {
            value = 7;
        }

        worldIn.setBlockState(pos, state.withProperty(AGE, value), 2);
    }

    protected static float getGrowthChance(Block blockIn, World worldIn, BlockPos pos)
    {
        float growthChance = 1.0F;
        BlockPos blockPos = pos.down();

        for (int index = -1; index <= 1; index++)
        {
            for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
            {
                float soilBonus = 0.0F;
                IBlockState blockState = worldIn.getBlockState(blockPos.add(index, 0, offsetZ));

                if (blockState.getBlock() == Blocks.farmland)
                {
                    soilBonus = 1.0F;

                    if (blockState.getValue(BlockFarmland.MOISTURE) > 0)
                    {
                        soilBonus = 3.0F;
                    }
                }

                if (index != 0 || offsetZ != 0)
                {
                    soilBonus /= 4.0F;
                }

                growthChance += soilBonus;
            }
        }

        BlockPos northPos = pos.north();
        BlockPos southPos = pos.south();
        BlockPos westPos = pos.west();
        BlockPos eastPos = pos.east();
        boolean hasSameCropWestOrEast = blockIn == worldIn.getBlockState(westPos).getBlock() || blockIn == worldIn.getBlockState(eastPos).getBlock();
        boolean hasSameCropNorthOrSouth = blockIn == worldIn.getBlockState(northPos).getBlock()
                        || blockIn == worldIn.getBlockState(southPos).getBlock();

        if (hasSameCropWestOrEast && hasSameCropNorthOrSouth)
        {
            growthChance /= 2.0F;
        }
        else
        {
            boolean hasSameCropDiagonal = blockIn == worldIn.getBlockState(westPos.north()).getBlock()
                            || blockIn == worldIn.getBlockState(eastPos.north()).getBlock()
                            || blockIn == worldIn.getBlockState(eastPos.south()).getBlock()
                            || blockIn == worldIn.getBlockState(westPos.south()).getBlock();

            if (hasSameCropDiagonal)
            {
                growthChance /= 2.0F;
            }
        }

        return growthChance;
    }

    @Override
    public boolean canBlockStay(World worldIn, BlockPos pos, IBlockState state)
    {
        return (worldIn.getLight(pos) >= 8 || worldIn.canSeeSky(pos))
               && this.canPlaceBlockOn(worldIn.getBlockState(pos.down()).getBlock());
    }

    protected Item getSeed()
    {
        return Items.wheat_seeds;
    }

    protected Item getCrop()
    {
        return Items.wheat;
    }

    @Override
    public void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune)
    {
        super.dropBlockAsItemWithChance(worldIn, pos, state, chance, 0);

        if (!worldIn.isRemote)
        {
            int value = state.getValue(AGE);

            if (value >= 7)
            {
                int seedAttempts = 3 + fortune;

                for (int index = 0; index < seedAttempts; index++)
                {
                    if (worldIn.rand.nextInt(15) <= value)
                    {
                        spawnAsEntity(worldIn, pos, new ItemStack(this.getSeed(), 1, 0));
                    }
                }
            }
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune)
    {
        return state.getValue(AGE) == 7 ? this.getCrop() : this.getSeed();
    }

    @Override
    public Item getItem(World worldIn, BlockPos pos)
    {
        return this.getSeed();
    }

    @Override
    public boolean canGrow(World worldIn, BlockPos pos, IBlockState state, boolean isClient)
    {
        return state.getValue(AGE) < 7;
    }

    @Override
    public boolean canUseBonemeal(World worldIn, Random rand, BlockPos pos, IBlockState state)
    {
        return true;
    }

    @Override
    public void grow(World worldIn, Random rand, BlockPos pos, IBlockState state)
    {
        this.grow(worldIn, pos, state);
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(AGE, meta);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(AGE);
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, AGE);
    }
}
