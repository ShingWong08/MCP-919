package net.minecraft.block;

import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Tuple;
import net.minecraft.world.World;

public class BlockSponge extends Block
{
    public static final PropertyBool WET = PropertyBool.create("wet");

    protected BlockSponge()
    {
        super(Material.sponge);
        this.setDefaultState(this.blockState.getBaseState().withProperty(WET, false));
        this.setCreativeTab(CreativeTabs.tabBlock);
    }

    @Override
    public String getLocalizedName()
    {
        return StatCollector.translateToLocal(this.getUnlocalizedName() + ".dry.name");
    }

    @Override
    public int damageDropped(IBlockState state)
    {
        return state.getValue(WET) ? 1 : 0;
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        this.tryAbsorb(worldIn, pos, state);
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        this.tryAbsorb(worldIn, pos, state);
        super.onNeighborBlockChange(worldIn, pos, state, neighborBlock);
    }

    protected void tryAbsorb(World worldIn, BlockPos pos, IBlockState state)
    {
        if (!state.getValue(WET) && this.absorb(worldIn, pos))
        {
            worldIn.setBlockState(pos, state.withProperty(WET, true), 2);
            worldIn.playAuxSFX(2001, pos, Block.getIdFromBlock(Blocks.water));
        }
    }

    private boolean absorb(World worldIn, BlockPos pos)
    {
        Queue<Tuple<BlockPos, Integer>> queue = Lists.newLinkedList();
        ArrayList<BlockPos> arrayList = Lists.newArrayList();
        queue.add(new Tuple<>(pos, 0));
        int absorbedCount = 0;

        while (!queue.isEmpty())
        {
            Tuple<BlockPos, Integer> tuple = queue.poll();
            BlockPos first = tuple.getFirst();
            int second = tuple.getSecond();

            for (EnumFacing facing : EnumFacing.values())
            {
                BlockPos blockPos = first.offset(facing);

                if (worldIn.getBlockState(blockPos).getBlock().getMaterial() == Material.water)
                {
                    worldIn.setBlockState(blockPos, Blocks.air.getDefaultState(), 2);
                    arrayList.add(blockPos);
                    absorbedCount++;

                    if (second < 6)
                    {
                        queue.add(new Tuple<>(blockPos, second + 1));
                    }
                }
            }

            if (absorbedCount > 64)
            {
                break;
            }
        }

        for (BlockPos absorbedPos : arrayList)
        {
            worldIn.notifyNeighborsOfStateChange(absorbedPos, Blocks.air);
        }

        return absorbedCount > 0;
    }

    @Override
    public void getSubBlocks(Item itemIn, CreativeTabs tab, List<ItemStack> list)
    {
        list.add(new ItemStack(itemIn, 1, 0));
        list.add(new ItemStack(itemIn, 1, 1));
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(WET, (meta & 1) == 1);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(WET) ? 1 : 0;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, WET);
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (state.getValue(WET))
        {
            EnumFacing facing = EnumFacing.random(rand);

            if (facing != EnumFacing.UP && !World.doesBlockHaveSolidTopSurface(worldIn, pos.offset(facing)))
            {
                double x = pos.getX();
                double y = pos.getY();
                double z = pos.getZ();

                if (facing == EnumFacing.DOWN)
                {
                    y -= 0.05;
                    x += rand.nextDouble();
                    z += rand.nextDouble();
                }
                else
                {
                    y += rand.nextDouble() * 0.8;

                    if (facing.getAxis() == EnumFacing.Axis.X)
                    {
                        z += rand.nextDouble();

                        if (facing == EnumFacing.EAST)
                        {
                            x += 1.1;
                        }
                        else
                        {
                            x += 0.05;
                        }
                    }
                    else
                    {
                        x += rand.nextDouble();

                        if (facing == EnumFacing.SOUTH)
                        {
                            z += 1.1;
                        }
                        else
                        {
                            z += 0.05;
                        }
                    }
                }

                worldIn.spawnParticle(EnumParticleTypes.DRIP_WATER, x, y, z, 0.0, 0.0, 0.0);
            }
        }
    }
}
