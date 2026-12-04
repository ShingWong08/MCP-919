package net.minecraft.block;

import java.util.List;
import java.util.Random;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenBigTree;
import net.minecraft.world.gen.feature.WorldGenCanopyTree;
import net.minecraft.world.gen.feature.WorldGenForest;
import net.minecraft.world.gen.feature.WorldGenMegaJungle;
import net.minecraft.world.gen.feature.WorldGenMegaPineTree;
import net.minecraft.world.gen.feature.WorldGenSavannaTree;
import net.minecraft.world.gen.feature.WorldGenTaiga2;
import net.minecraft.world.gen.feature.WorldGenTrees;
import net.minecraft.world.gen.feature.WorldGenerator;

public class BlockSapling extends BlockBush implements IGrowable
{
    public static final PropertyEnum<BlockPlanks.EnumType> TYPE = PropertyEnum.create("type", BlockPlanks.EnumType.class);
    public static final PropertyInteger STAGE = PropertyInteger.create("stage", 0, 1);

    protected BlockSapling()
    {
        this.setDefaultState(this.blockState.getBaseState().withProperty(TYPE, BlockPlanks.EnumType.OAK).withProperty(STAGE, 0));
        float halfWidth = 0.4F;
        this.setBlockBounds(0.5F - halfWidth, 0.0F, 0.5F - halfWidth, 0.5F + halfWidth, halfWidth * 2.0F, 0.5F + halfWidth);
        this.setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    public String getLocalizedName()
    {
        return StatCollector.translateToLocal(this.getUnlocalizedName() + "." + BlockPlanks.EnumType.OAK.getUnlocalizedName() + ".name");
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (!worldIn.isRemote)
        {
            super.updateTick(worldIn, pos, state, rand);

            if (worldIn.getLightFromNeighbors(pos.up()) >= 9 && rand.nextInt(7) == 0)
            {
                this.grow(worldIn, pos, state, rand);
            }
        }
    }

    public void grow(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (state.getValue(STAGE) == 0)
        {
            worldIn.setBlockState(pos, state.cycleProperty(STAGE), 4);
        }
        else
        {
            this.generateTree(worldIn, pos, state, rand);
        }
    }

    public void generateTree(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        WorldGenerator worldGenerator = rand.nextInt(10) == 0 ? new WorldGenBigTree(true) : new WorldGenTrees(true);
        int x = 0;
        int z = 0;
        boolean isTwoByTwoTree = false;

        switch ((BlockPlanks.EnumType)state.getValue(TYPE))
        {
            case SPRUCE:
                label68:
                for (x = 0; x >= -1; x--)
                {
                    for (z = 0; z >= -1; z--)
                    {
                        if (this.isTwoByTwoOfType(worldIn, pos, x, z, BlockPlanks.EnumType.SPRUCE))
                        {
                            worldGenerator = new WorldGenMegaPineTree(false, rand.nextBoolean());
                            isTwoByTwoTree = true;
                            break label68;
                        }
                    }
                }

                if (!isTwoByTwoTree)
                {
                    z = 0;
                    x = 0;
                    worldGenerator = new WorldGenTaiga2(true);
                }

                break;

            case BIRCH:
                worldGenerator = new WorldGenForest(true, false);
                break;

            case JUNGLE:
                IBlockState blockState = Blocks.log.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.JUNGLE);
                IBlockState jungleLeaves = Blocks.leaves
                                           .getDefaultState()
                                           .withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.JUNGLE)
                                           .withProperty(BlockLeaves.CHECK_DECAY, false);
                label82:

                for (x = 0; x >= -1; x--)
                {
                    for (z = 0; z >= -1; z--)
                    {
                        if (this.isTwoByTwoOfType(worldIn, pos, x, z, BlockPlanks.EnumType.JUNGLE))
                        {
                            worldGenerator = new WorldGenMegaJungle(true, 10, 20, blockState, jungleLeaves);
                            isTwoByTwoTree = true;
                            break label82;
                        }
                    }
                }

                if (!isTwoByTwoTree)
                {
                    z = 0;
                    x = 0;
                    worldGenerator = new WorldGenTrees(true, 4 + rand.nextInt(7), blockState, jungleLeaves, false);
                }

                break;

            case ACACIA:
                worldGenerator = new WorldGenSavannaTree(true);
                break;

            case DARK_OAK:
                label96:
                for (x = 0; x >= -1; x--)
                {
                    for (z = 0; z >= -1; z--)
                    {
                        if (this.isTwoByTwoOfType(worldIn, pos, x, z, BlockPlanks.EnumType.DARK_OAK))
                        {
                            worldGenerator = new WorldGenCanopyTree(true);
                            isTwoByTwoTree = true;
                            break label96;
                        }
                    }
                }

                if (!isTwoByTwoTree)
                {
                    return;
                }

            case OAK:
        }

        IBlockState defaultState = Blocks.air.getDefaultState();

        if (isTwoByTwoTree)
        {
            worldIn.setBlockState(pos.add(x, 0, z), defaultState, 4);
            worldIn.setBlockState(pos.add(x + 1, 0, z), defaultState, 4);
            worldIn.setBlockState(pos.add(x, 0, z + 1), defaultState, 4);
            worldIn.setBlockState(pos.add(x + 1, 0, z + 1), defaultState, 4);
        }
        else
        {
            worldIn.setBlockState(pos, defaultState, 4);
        }

        if (!worldGenerator.generate(worldIn, rand, pos.add(x, 0, z)))
        {
            if (isTwoByTwoTree)
            {
                worldIn.setBlockState(pos.add(x, 0, z), state, 4);
                worldIn.setBlockState(pos.add(x + 1, 0, z), state, 4);
                worldIn.setBlockState(pos.add(x, 0, z + 1), state, 4);
                worldIn.setBlockState(pos.add(x + 1, 0, z + 1), state, 4);
            }
            else
            {
                worldIn.setBlockState(pos, state, 4);
            }
        }
    }

    private boolean isTwoByTwoOfType(World worldIn, BlockPos pos, int x, int z, BlockPlanks.EnumType type)
    {
        return this.isTypeAt(worldIn, pos.add(x, 0, z), type)
               && this.isTypeAt(worldIn, pos.add(x + 1, 0, z), type)
               && this.isTypeAt(worldIn, pos.add(x, 0, z + 1), type)
               && this.isTypeAt(worldIn, pos.add(x + 1, 0, z + 1), type);
    }

    public boolean isTypeAt(World worldIn, BlockPos pos, BlockPlanks.EnumType type)
    {
        IBlockState blockState = worldIn.getBlockState(pos);
        return blockState.getBlock() == this && blockState.getValue(TYPE) == type;
    }

    @Override
    public int damageDropped(IBlockState state)
    {
        return state.getValue(TYPE).getMetadata();
    }

    @Override
    public void getSubBlocks(Item itemIn, CreativeTabs tab, List<ItemStack> list)
    {
        for (BlockPlanks.EnumType blockplanks$enumtype : BlockPlanks.EnumType.values())
        {
            list.add(new ItemStack(itemIn, 1, blockplanks$enumtype.getMetadata()));
        }
    }

    @Override
    public boolean canGrow(World worldIn, BlockPos pos, IBlockState state, boolean isClient)
    {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World worldIn, Random rand, BlockPos pos, IBlockState state)
    {
        return worldIn.rand.nextFloat() < 0.45;
    }

    @Override
    public void grow(World worldIn, Random rand, BlockPos pos, IBlockState state)
    {
        this.grow(worldIn, pos, state, rand);
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState()
               .withProperty(TYPE, BlockPlanks.EnumType.byMetadata(meta & 7))
               .withProperty(STAGE, (meta & 8) >> 3);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta = 0;
        meta |= state.getValue(TYPE).getMetadata();
        return meta | state.getValue(STAGE) << 3;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, TYPE, STAGE);
    }
}
