package net.minecraft.block;

import com.google.common.base.Predicate;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class BlockRailPowered extends BlockRailBase
{
    public static final PropertyEnum<BlockRailBase.EnumRailDirection> SHAPE = PropertyEnum.create(
            "shape",
            BlockRailBase.EnumRailDirection.class,
            new Predicate<BlockRailBase.EnumRailDirection>()
            {
                public boolean apply(BlockRailBase.EnumRailDirection p_apply_1_)
                {
                    return p_apply_1_ != BlockRailBase.EnumRailDirection.NORTH_EAST
                           && p_apply_1_ != BlockRailBase.EnumRailDirection.NORTH_WEST
                           && p_apply_1_ != BlockRailBase.EnumRailDirection.SOUTH_EAST
                           && p_apply_1_ != BlockRailBase.EnumRailDirection.SOUTH_WEST;
                }
            }
        );
    public static final PropertyBool POWERED = PropertyBool.create("powered");

    protected BlockRailPowered()
    {
        super(true);
        this.setDefaultState(
            this.blockState.getBaseState().withProperty(SHAPE, BlockRailBase.EnumRailDirection.NORTH_SOUTH).withProperty(POWERED, false)
        );
    }

    protected boolean findPoweredRailSignal(World worldIn, BlockPos pos, IBlockState state, boolean searchForward, int recursionCount)
    {
        if (recursionCount >= 8)
        {
            return false;
        }

        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        boolean shouldCheckBelow = true;
        BlockRailBase.EnumRailDirection blockrailbase$enumraildirection = state.getValue(SHAPE);

        switch (blockrailbase$enumraildirection)
        {
            case NORTH_SOUTH:
                if (searchForward)
                {
                    z++;
                }
                else
                {
                    z--;
                }

                break;

            case EAST_WEST:
                if (searchForward)
                {
                    x--;
                }
                else
                {
                    x++;
                }

                break;

            case ASCENDING_EAST:
                if (searchForward)
                {
                    x--;
                }
                else
                {
                    x++;
                    y++;
                    shouldCheckBelow = false;
                }

                blockrailbase$enumraildirection = BlockRailBase.EnumRailDirection.EAST_WEST;
                break;

            case ASCENDING_WEST:
                if (searchForward)
                {
                    x--;
                    y++;
                    shouldCheckBelow = false;
                }
                else
                {
                    x++;
                }

                blockrailbase$enumraildirection = BlockRailBase.EnumRailDirection.EAST_WEST;
                break;

            case ASCENDING_NORTH:
                if (searchForward)
                {
                    z++;
                }
                else
                {
                    z--;
                    y++;
                    shouldCheckBelow = false;
                }

                blockrailbase$enumraildirection = BlockRailBase.EnumRailDirection.NORTH_SOUTH;
                break;

            case ASCENDING_SOUTH:
                if (searchForward)
                {
                    z++;
                    y++;
                    shouldCheckBelow = false;
                }
                else
                {
                    z--;
                }

                blockrailbase$enumraildirection = BlockRailBase.EnumRailDirection.NORTH_SOUTH;
        }

        return this.isSameRailWithPower(worldIn, new BlockPos(x, y, z), searchForward, recursionCount, blockrailbase$enumraildirection)
               ? true
               : shouldCheckBelow && this.isSameRailWithPower(worldIn, new BlockPos(x, y - 1, z), searchForward, recursionCount, blockrailbase$enumraildirection);
    }

    protected boolean isSameRailWithPower(World worldIn, BlockPos pos, boolean searchForward, int distance, BlockRailBase.EnumRailDirection railDirection)
    {
        IBlockState blockState = worldIn.getBlockState(pos);

        if (blockState.getBlock() != this)
        {
            return false;
        }

        BlockRailBase.EnumRailDirection blockrailbase$enumraildirection = blockState.getValue(SHAPE);

        if (railDirection != BlockRailBase.EnumRailDirection.EAST_WEST
                || blockrailbase$enumraildirection != BlockRailBase.EnumRailDirection.NORTH_SOUTH
                && blockrailbase$enumraildirection != BlockRailBase.EnumRailDirection.ASCENDING_NORTH
                && blockrailbase$enumraildirection != BlockRailBase.EnumRailDirection.ASCENDING_SOUTH)
        {
            if (railDirection != BlockRailBase.EnumRailDirection.NORTH_SOUTH
                    || blockrailbase$enumraildirection != BlockRailBase.EnumRailDirection.EAST_WEST
                    && blockrailbase$enumraildirection != BlockRailBase.EnumRailDirection.ASCENDING_EAST
                    && blockrailbase$enumraildirection != BlockRailBase.EnumRailDirection.ASCENDING_WEST)
            {
                if (!blockState.getValue(POWERED))
                {
                    return false;
                }
                else
                {
                    return worldIn.isBlockPowered(pos) ? true : this.findPoweredRailSignal(worldIn, pos, blockState, searchForward, distance + 1);
                }
            }
            else
            {
                return false;
            }
        }
        else
        {
            return false;
        }
    }

    @Override
    protected void onNeighborChangedInternal(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        boolean value = state.getValue(POWERED);
        boolean shouldBePowered = worldIn.isBlockPowered(pos)
                        || this.findPoweredRailSignal(worldIn, pos, state, true, 0)
                        || this.findPoweredRailSignal(worldIn, pos, state, false, 0);

        if (shouldBePowered != value)
        {
            worldIn.setBlockState(pos, state.withProperty(POWERED, shouldBePowered), 3);
            worldIn.notifyNeighborsOfStateChange(pos.down(), this);

            if (state.getValue(SHAPE).isAscending())
            {
                worldIn.notifyNeighborsOfStateChange(pos.up(), this);
            }
        }
    }

    @Override
    public IProperty<BlockRailBase.EnumRailDirection> getShapeProperty()
    {
        return SHAPE;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState()
               .withProperty(SHAPE, BlockRailBase.EnumRailDirection.byMetadata(meta & 7))
               .withProperty(POWERED, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta = 0;
        meta |= state.getValue(SHAPE).getMetadata();

        if (state.getValue(POWERED))
        {
            meta |= 8;
        }

        return meta;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, SHAPE, POWERED);
    }
}
