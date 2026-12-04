package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public abstract class BlockRedstoneDiode extends BlockDirectional
{
    protected final boolean isRepeaterPowered;

    protected BlockRedstoneDiode(boolean powered)
    {
        super(Material.circuits);
        this.isRepeaterPowered = powered;
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F);
    }

    @Override
    public boolean isFullCube()
    {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        return World.doesBlockHaveSolidTopSurface(worldIn, pos.down()) ? super.canPlaceBlockAt(worldIn, pos) : false;
    }

    public boolean canBlockStay(World worldIn, BlockPos pos)
    {
        return World.doesBlockHaveSolidTopSurface(worldIn, pos.down());
    }

    @Override
    public void randomTick(World worldIn, BlockPos pos, IBlockState state, Random random)
    {
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (!this.isLocked(worldIn, pos, state))
        {
            boolean shouldBePowered = this.shouldBePowered(worldIn, pos, state);

            if (this.isRepeaterPowered && !shouldBePowered)
            {
                worldIn.setBlockState(pos, this.getUnpoweredState(state), 2);
            }
            else if (!this.isRepeaterPowered)
            {
                worldIn.setBlockState(pos, this.getPoweredState(state), 2);

                if (!shouldBePowered)
                {
                    worldIn.updateBlockTick(pos, this.getPoweredState(state).getBlock(), this.getTickDelay(state), -1);
                }
            }
        }
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        return side.getAxis() != EnumFacing.Axis.Y;
    }

    protected boolean isPowered(IBlockState state)
    {
        return this.isRepeaterPowered;
    }

    @Override
    public int getStrongPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        return this.getWeakPower(worldIn, pos, state, side);
    }

    @Override
    public int getWeakPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        if (!this.isPowered(state))
        {
            return 0;
        }
        else
        {
            return state.getValue(FACING) == side ? this.getActiveSignal(worldIn, pos, state) : 0;
        }
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (this.canBlockStay(worldIn, pos))
        {
            this.updateState(worldIn, pos, state);
        }
        else
        {
            this.dropBlockAsItem(worldIn, pos, state, 0);
            worldIn.setBlockToAir(pos);

            for (EnumFacing facing : EnumFacing.values())
            {
                worldIn.notifyNeighborsOfStateChange(pos.offset(facing), this);
            }
        }
    }

    protected void updateState(World worldIn, BlockPos pos, IBlockState state)
    {
        if (!this.isLocked(worldIn, pos, state))
        {
            boolean shouldBePowered = this.shouldBePowered(worldIn, pos, state);

            if ((this.isRepeaterPowered && !shouldBePowered || !this.isRepeaterPowered && shouldBePowered) && !worldIn.isBlockTickPending(pos, this))
            {
                int priority = -1;

                if (this.isFacingTowardsRepeater(worldIn, pos, state))
                {
                    priority = -3;
                }
                else if (this.isRepeaterPowered)
                {
                    priority = -2;
                }

                worldIn.updateBlockTick(pos, this, this.getDelay(state), priority);
            }
        }
    }

    public boolean isLocked(IBlockAccess worldIn, BlockPos pos, IBlockState state)
    {
        return false;
    }

    protected boolean shouldBePowered(World worldIn, BlockPos pos, IBlockState state)
    {
        return this.calculateInputStrength(worldIn, pos, state) > 0;
    }

    protected int calculateInputStrength(World worldIn, BlockPos pos, IBlockState state)
    {
        EnumFacing value = state.getValue(FACING);
        BlockPos blockPos = pos.offset(value);
        int redstonePower = worldIn.getRedstonePower(blockPos, value);

        if (redstonePower >= 15)
        {
            return redstonePower;
        }

        IBlockState blockState = worldIn.getBlockState(blockPos);
        return Math.max(redstonePower, blockState.getBlock() == Blocks.redstone_wire ? blockState.getValue(BlockRedstoneWire.POWER) : 0);
    }

    protected int getPowerOnSides(IBlockAccess worldIn, BlockPos pos, IBlockState state)
    {
        EnumFacing value = state.getValue(FACING);
        EnumFacing facing = value.rotateY();
        EnumFacing counterClockwiseSide = value.rotateYCCW();
        return Math.max(
                   this.getPowerOnSide(worldIn, pos.offset(facing), facing),
                   this.getPowerOnSide(worldIn, pos.offset(counterClockwiseSide), counterClockwiseSide)
               );
    }

    protected int getPowerOnSide(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        IBlockState blockState = worldIn.getBlockState(pos);
        Block block = blockState.getBlock();

        if (this.canPowerSide(block))
        {
            return block == Blocks.redstone_wire
                   ? blockState.getValue(BlockRedstoneWire.POWER)
                   : worldIn.getStrongPower(pos, side);
        }
        else
        {
            return 0;
        }
    }

    @Override
    public boolean canProvidePower()
    {
        return true;
    }

    @Override
    public IBlockState onBlockPlaced(
        World worldIn,
        BlockPos pos,
        EnumFacing facing,
        float hitX,
        float hitY,
        float hitZ,
        int meta,
        EntityLivingBase placer
    )
    {
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack)
    {
        if (this.shouldBePowered(worldIn, pos, state))
        {
            worldIn.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        this.notifyNeighbors(worldIn, pos, state);
    }

    protected void notifyNeighbors(World worldIn, BlockPos pos, IBlockState state)
    {
        EnumFacing value = state.getValue(FACING);
        BlockPos blockPos = pos.offset(value.getOpposite());
        worldIn.notifyBlockOfStateChange(blockPos, this);
        worldIn.notifyNeighborsOfStateExcept(blockPos, this, value);
    }

    @Override
    public void onBlockDestroyedByPlayer(World worldIn, BlockPos pos, IBlockState state)
    {
        if (this.isRepeaterPowered)
        {
            for (EnumFacing facing : EnumFacing.values())
            {
                worldIn.notifyNeighborsOfStateChange(pos.offset(facing), this);
            }
        }

        super.onBlockDestroyedByPlayer(worldIn, pos, state);
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    protected boolean canPowerSide(Block blockIn)
    {
        return blockIn.canProvidePower();
    }

    protected int getActiveSignal(IBlockAccess worldIn, BlockPos pos, IBlockState state)
    {
        return 15;
    }

    public static boolean isRedstoneRepeaterBlockID(Block blockIn)
    {
        return Blocks.unpowered_repeater.isAssociated(blockIn) || Blocks.unpowered_comparator.isAssociated(blockIn);
    }

    public boolean isAssociated(Block other)
    {
        return other == this.getPoweredState(this.getDefaultState()).getBlock() || other == this.getUnpoweredState(this.getDefaultState()).getBlock();
    }

    public boolean isFacingTowardsRepeater(World worldIn, BlockPos pos, IBlockState state)
    {
        EnumFacing opposite = state.getValue(FACING).getOpposite();
        BlockPos blockPos = pos.offset(opposite);
        return isRedstoneRepeaterBlockID(worldIn.getBlockState(blockPos).getBlock())
               ? worldIn.getBlockState(blockPos).getValue(FACING) != opposite
               : false;
    }

    protected int getTickDelay(IBlockState state)
    {
        return this.getDelay(state);
    }

    protected abstract int getDelay(IBlockState state);

    protected abstract IBlockState getPoweredState(IBlockState unpoweredState);

    protected abstract IBlockState getUnpoweredState(IBlockState poweredState);

    @Override
    public boolean isAssociatedBlock(Block other)
    {
        return this.isAssociated(other);
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return EnumWorldBlockLayer.CUTOUT;
    }
}
