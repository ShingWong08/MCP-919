package net.minecraft.block;

import com.google.common.base.MoreObjects;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockTripWireHook extends Block
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyBool ATTACHED = PropertyBool.create("attached");
    public static final PropertyBool SUSPENDED = PropertyBool.create("suspended");

    public BlockTripWireHook()
    {
        super(Material.circuits);
        this.setDefaultState(
            this.blockState
            .getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(POWERED, false)
            .withProperty(ATTACHED, false)
            .withProperty(SUSPENDED, false)
        );
        this.setCreativeTab(CreativeTabs.tabRedstone);
        this.setTickRandomly(true);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos)
    {
        return state.withProperty(SUSPENDED, !World.doesBlockHaveSolidTopSurface(worldIn, pos.down()));
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        return null;
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    @Override
    public boolean isFullCube()
    {
        return false;
    }

    @Override
    public boolean canPlaceBlockOnSide(World worldIn, BlockPos pos, EnumFacing side)
    {
        return side.getAxis().isHorizontal()
               && worldIn.getBlockState(pos.offset(side.getOpposite())).getBlock().isNormalCube();
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            if (worldIn.getBlockState(pos.offset(facing)).getBlock().isNormalCube())
            {
                return true;
            }
        }

        return false;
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
        IBlockState blockState = this.getDefaultState()
                                  .withProperty(POWERED, false)
                                  .withProperty(ATTACHED, false)
                                  .withProperty(SUSPENDED, false);

        if (facing.getAxis().isHorizontal())
        {
            blockState = blockState.withProperty(FACING, facing);
        }

        return blockState;
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack)
    {
        this.calculateState(worldIn, pos, state, false, false, -1, null);
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (neighborBlock != this)
        {
            if (this.checkForDrop(worldIn, pos, state))
            {
                EnumFacing value = state.getValue(FACING);

                if (!worldIn.getBlockState(pos.offset(value.getOpposite())).getBlock().isNormalCube())
                {
                    this.dropBlockAsItem(worldIn, pos, state, 0);
                    worldIn.setBlockToAir(pos);
                }
            }
        }
    }

    public void calculateState(
        World worldIn, BlockPos pos, IBlockState hookState, boolean attaching, boolean shouldNotifyNeighbours, int searchRange, IBlockState state
    )
    {
        EnumFacing value = hookState.getValue(FACING);
        boolean wasAttached = hookState.getValue(ATTACHED);
        boolean wasPowered = hookState.getValue(POWERED);
        boolean hasNoSolidGround = !World.doesBlockHaveSolidTopSurface(worldIn, pos.down());
        boolean isAttached = !attaching;
        boolean isPowered = false;
        int otherHookDistance = 0;
        IBlockState[] blockStates = new IBlockState[42];

        for (int index = 1; index < 42; index++)
        {
            BlockPos blockPos = pos.offset(value, index);
            IBlockState blockState = worldIn.getBlockState(blockPos);

            if (blockState.getBlock() == Blocks.tripwire_hook)
            {
                if (blockState.getValue(FACING) == value.getOpposite())
                {
                    otherHookDistance = index;
                }

                break;
            }

            if (blockState.getBlock() != Blocks.tripwire && index != searchRange)
            {
                blockStates[index] = null;
                isAttached = false;
            }
            else
            {
                if (index == searchRange)
                {
                    blockState = MoreObjects.firstNonNull(state, blockState);
                }

                boolean isWireArmed = !blockState.getValue(BlockTripWire.DISARMED);
                boolean isWirePowered = blockState.getValue(BlockTripWire.POWERED);
                boolean isWireSuspended = blockState.getValue(BlockTripWire.SUSPENDED);
                isAttached &= isWireSuspended == hasNoSolidGround;
                isPowered |= isWireArmed && isWirePowered;
                blockStates[index] = blockState;

                if (index == searchRange)
                {
                    worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn));
                    isAttached &= isWireArmed;
                }
            }
        }

        isAttached &= otherHookDistance > 1;
        isPowered &= isAttached;
        IBlockState newHookState = this.getDefaultState().withProperty(ATTACHED, isAttached).withProperty(POWERED, isPowered);

        if (otherHookDistance > 0)
        {
            BlockPos otherHookPos = pos.offset(value, otherHookDistance);
            EnumFacing opposite = value.getOpposite();
            worldIn.setBlockState(otherHookPos, newHookState.withProperty(FACING, opposite), 3);
            this.notifyNeighbors(worldIn, otherHookPos, opposite);
            this.playSound(worldIn, otherHookPos, isAttached, isPowered, wasAttached, wasPowered);
        }

        this.playSound(worldIn, pos, isAttached, isPowered, wasAttached, wasPowered);

        if (!attaching)
        {
            worldIn.setBlockState(pos, newHookState.withProperty(FACING, value), 3);

            if (shouldNotifyNeighbours)
            {
                this.notifyNeighbors(worldIn, pos, value);
            }
        }

        if (wasAttached != isAttached)
        {
            for (int wireIndex = 1; wireIndex < otherHookDistance; wireIndex++)
            {
                BlockPos wirePos = pos.offset(value, wireIndex);
                IBlockState wireState = blockStates[wireIndex];

                if (wireState != null && worldIn.getBlockState(wirePos).getBlock() != Blocks.air)
                {
                    worldIn.setBlockState(wirePos, wireState.withProperty(ATTACHED, isAttached), 3);
                }
            }
        }
    }

    @Override
    public void randomTick(World worldIn, BlockPos pos, IBlockState state, Random random)
    {
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        this.calculateState(worldIn, pos, state, false, true, -1, null);
    }

    private void playSound(World worldIn, BlockPos pos, boolean attaching, boolean activated, boolean detaching, boolean deactivating)
    {
        if (activated && !deactivating)
        {
            worldIn.playSoundEffect(
                pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, "random.click", 0.4F, 0.6F
            );
        }
        else if (!activated && deactivating)
        {
            worldIn.playSoundEffect(
                pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, "random.click", 0.4F, 0.5F
            );
        }
        else if (attaching && !detaching)
        {
            worldIn.playSoundEffect(
                pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, "random.click", 0.4F, 0.7F
            );
        }
        else if (!attaching && detaching)
        {
            worldIn.playSoundEffect(
                pos.getX() + 0.5,
                pos.getY() + 0.1,
                pos.getZ() + 0.5,
                "random.bowhit",
                0.4F,
                1.2F / (worldIn.rand.nextFloat() * 0.2F + 0.9F)
            );
        }
    }

    private void notifyNeighbors(World worldIn, BlockPos pos, EnumFacing side)
    {
        worldIn.notifyNeighborsOfStateChange(pos, this);
        worldIn.notifyNeighborsOfStateChange(pos.offset(side.getOpposite()), this);
    }

    private boolean checkForDrop(World worldIn, BlockPos pos, IBlockState state)
    {
        if (!this.canPlaceBlockAt(worldIn, pos))
        {
            this.dropBlockAsItem(worldIn, pos, state, 0);
            worldIn.setBlockToAir(pos);
            return false;
        }
        else
        {
            return true;
        }
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        float halfWidth = 0.1875F;

        switch ((EnumFacing)worldIn.getBlockState(pos).getValue(FACING))
        {
            case EAST:
                this.setBlockBounds(0.0F, 0.2F, 0.5F - halfWidth, halfWidth * 2.0F, 0.8F, 0.5F + halfWidth);
                break;

            case WEST:
                this.setBlockBounds(1.0F - halfWidth * 2.0F, 0.2F, 0.5F - halfWidth, 1.0F, 0.8F, 0.5F + halfWidth);
                break;

            case SOUTH:
                this.setBlockBounds(0.5F - halfWidth, 0.2F, 0.0F, 0.5F + halfWidth, 0.8F, halfWidth * 2.0F);
                break;

            case NORTH:
                this.setBlockBounds(0.5F - halfWidth, 0.2F, 1.0F - halfWidth * 2.0F, 0.5F + halfWidth, 0.8F, 1.0F);
        }
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state)
    {
        boolean value = state.getValue(ATTACHED);
        boolean isPowered = state.getValue(POWERED);

        if (value || isPowered)
        {
            this.calculateState(worldIn, pos, state, true, false, -1, null);
        }

        if (isPowered)
        {
            worldIn.notifyNeighborsOfStateChange(pos, this);
            worldIn.notifyNeighborsOfStateChange(pos.offset(state.getValue(FACING).getOpposite()), this);
        }

        super.breakBlock(worldIn, pos, state);
    }

    @Override
    public int getWeakPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public int getStrongPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        if (!state.getValue(POWERED))
        {
            return 0;
        }
        else
        {
            return state.getValue(FACING) == side ? 15 : 0;
        }
    }

    @Override
    public boolean canProvidePower()
    {
        return true;
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return EnumWorldBlockLayer.CUTOUT_MIPPED;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState()
               .withProperty(FACING, EnumFacing.getHorizontal(meta & 3))
               .withProperty(POWERED, (meta & 8) > 0)
               .withProperty(ATTACHED, (meta & 4) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta = 0;
        meta |= state.getValue(FACING).getHorizontalIndex();

        if (state.getValue(POWERED))
        {
            meta |= 8;
        }

        if (state.getValue(ATTACHED))
        {
            meta |= 4;
        }

        return meta;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, FACING, POWERED, ATTACHED, SUSPENDED);
    }
}
