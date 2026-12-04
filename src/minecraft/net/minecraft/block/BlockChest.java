package net.minecraft.block;

import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.ILockableContainer;
import net.minecraft.world.World;

public class BlockChest extends BlockContainer
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public final int chestType;

    protected BlockChest(int type)
    {
        super(Material.wood);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        this.chestType = type;
        this.setCreativeTab(CreativeTabs.tabDecorations);
        this.setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 0.875F, 0.9375F);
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
    public int getRenderType()
    {
        return 2;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        if (worldIn.getBlockState(pos.north()).getBlock() == this)
        {
            this.setBlockBounds(0.0625F, 0.0F, 0.0F, 0.9375F, 0.875F, 0.9375F);
        }
        else if (worldIn.getBlockState(pos.south()).getBlock() == this)
        {
            this.setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 0.875F, 1.0F);
        }
        else if (worldIn.getBlockState(pos.west()).getBlock() == this)
        {
            this.setBlockBounds(0.0F, 0.0F, 0.0625F, 0.9375F, 0.875F, 0.9375F);
        }
        else if (worldIn.getBlockState(pos.east()).getBlock() == this)
        {
            this.setBlockBounds(0.0625F, 0.0F, 0.0625F, 1.0F, 0.875F, 0.9375F);
        }
        else
        {
            this.setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 0.875F, 0.9375F);
        }
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        this.checkForSurroundingChests(worldIn, pos, state);

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            BlockPos blockPos = pos.offset(facing);
            IBlockState blockState = worldIn.getBlockState(blockPos);

            if (blockState.getBlock() == this)
            {
                this.checkForSurroundingChests(worldIn, blockPos, blockState);
            }
        }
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
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing());
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack)
    {
        EnumFacing opposite = EnumFacing.getHorizontal(MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5) & 3).getOpposite();
        state = state.withProperty(FACING, opposite);
        BlockPos blockPos = pos.north();
        BlockPos southPos = pos.south();
        BlockPos westPos = pos.west();
        BlockPos eastPos = pos.east();
        boolean hasChestNorth = this == worldIn.getBlockState(blockPos).getBlock();
        boolean hasChestSouth = this == worldIn.getBlockState(southPos).getBlock();
        boolean hasChestWest = this == worldIn.getBlockState(westPos).getBlock();
        boolean hasChestEast = this == worldIn.getBlockState(eastPos).getBlock();

        if (!hasChestNorth && !hasChestSouth && !hasChestWest && !hasChestEast)
        {
            worldIn.setBlockState(pos, state, 3);
        }
        else if (opposite.getAxis() != EnumFacing.Axis.X || !hasChestNorth && !hasChestSouth)
        {
            if (opposite.getAxis() == EnumFacing.Axis.Z && (hasChestWest || hasChestEast))
            {
                if (hasChestWest)
                {
                    worldIn.setBlockState(westPos, state, 3);
                }
                else
                {
                    worldIn.setBlockState(eastPos, state, 3);
                }

                worldIn.setBlockState(pos, state, 3);
            }
        }
        else
        {
            if (hasChestNorth)
            {
                worldIn.setBlockState(blockPos, state, 3);
            }
            else
            {
                worldIn.setBlockState(southPos, state, 3);
            }

            worldIn.setBlockState(pos, state, 3);
        }

        if (stack.hasDisplayName())
        {
            TileEntity tileEntity = worldIn.getTileEntity(pos);

            if (tileEntity instanceof TileEntityChest)
            {
                ((TileEntityChest)tileEntity).setCustomName(stack.getDisplayName());
            }
        }
    }

    public IBlockState checkForSurroundingChests(World worldIn, BlockPos pos, IBlockState state)
    {
        if (worldIn.isRemote)
        {
            return state;
        }

        IBlockState blockState = worldIn.getBlockState(pos.north());
        IBlockState southState = worldIn.getBlockState(pos.south());
        IBlockState westState = worldIn.getBlockState(pos.west());
        IBlockState eastState = worldIn.getBlockState(pos.east());
        EnumFacing value = state.getValue(FACING);
        Block block = blockState.getBlock();
        Block southBlock = southState.getBlock();
        Block westBlock = westState.getBlock();
        Block eastBlock = eastState.getBlock();

        if (block != this && southBlock != this)
        {
            boolean isFullBlock = block.isFullBlock();
            boolean isSouthFullBlock = southBlock.isFullBlock();

            if (westBlock == this || eastBlock == this)
            {
                BlockPos blockPos = westBlock == this ? pos.west() : pos.east();
                IBlockState adjacentNorthState = worldIn.getBlockState(blockPos.north());
                IBlockState adjacentSouthState = worldIn.getBlockState(blockPos.south());
                value = EnumFacing.SOUTH;
                EnumFacing facing;

                if (westBlock == this)
                {
                    facing = westState.getValue(FACING);
                }
                else
                {
                    facing = eastState.getValue(FACING);
                }

                if (facing == EnumFacing.NORTH)
                {
                    value = EnumFacing.NORTH;
                }

                Block adjacentNorthBlock = adjacentNorthState.getBlock();
                Block adjacentSouthBlock = adjacentSouthState.getBlock();

                if ((isFullBlock || adjacentNorthBlock.isFullBlock()) && !isSouthFullBlock && !adjacentSouthBlock.isFullBlock())
                {
                    value = EnumFacing.SOUTH;
                }

                if ((isSouthFullBlock || adjacentSouthBlock.isFullBlock()) && !isFullBlock && !adjacentNorthBlock.isFullBlock())
                {
                    value = EnumFacing.NORTH;
                }
            }
        }
        else
        {
            BlockPos adjacentChestPos = block == this ? pos.north() : pos.south();
            IBlockState adjacentWestState = worldIn.getBlockState(adjacentChestPos.west());
            IBlockState adjacentEastState = worldIn.getBlockState(adjacentChestPos.east());
            value = EnumFacing.EAST;
            EnumFacing adjacentFacing;

            if (block == this)
            {
                adjacentFacing = blockState.getValue(FACING);
            }
            else
            {
                adjacentFacing = southState.getValue(FACING);
            }

            if (adjacentFacing == EnumFacing.WEST)
            {
                value = EnumFacing.WEST;
            }

            Block adjacentWestBlock = adjacentWestState.getBlock();
            Block adjacentEastBlock = adjacentEastState.getBlock();

            if ((westBlock.isFullBlock() || adjacentWestBlock.isFullBlock()) && !eastBlock.isFullBlock() && !adjacentEastBlock.isFullBlock())
            {
                value = EnumFacing.EAST;
            }

            if ((eastBlock.isFullBlock() || adjacentEastBlock.isFullBlock()) && !westBlock.isFullBlock() && !adjacentWestBlock.isFullBlock())
            {
                value = EnumFacing.WEST;
            }
        }

        state = state.withProperty(FACING, value);
        worldIn.setBlockState(pos, state, 3);
        return state;
    }

    public IBlockState correctFacing(World worldIn, BlockPos pos, IBlockState state)
    {
        EnumFacing facing = null;

        for (EnumFacing neighborFacing : EnumFacing.Plane.HORIZONTAL)
        {
            IBlockState blockState = worldIn.getBlockState(pos.offset(neighborFacing));

            if (blockState.getBlock() == this)
            {
                return state;
            }

            if (blockState.getBlock().isFullBlock())
            {
                if (facing != null)
                {
                    facing = null;
                    break;
                }

                facing = neighborFacing;
            }
        }

        if (facing != null)
        {
            return state.withProperty(FACING, facing.getOpposite());
        }

        EnumFacing value = state.getValue(FACING);

        if (worldIn.getBlockState(pos.offset(value)).getBlock().isFullBlock())
        {
            value = value.getOpposite();
        }

        if (worldIn.getBlockState(pos.offset(value)).getBlock().isFullBlock())
        {
            value = value.rotateY();
        }

        if (worldIn.getBlockState(pos.offset(value)).getBlock().isFullBlock())
        {
            value = value.getOpposite();
        }

        return state.withProperty(FACING, value);
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        int adjacentChestCount = 0;
        BlockPos blockPos = pos.west();
        BlockPos eastPos = pos.east();
        BlockPos northPos = pos.north();
        BlockPos southPos = pos.south();

        if (worldIn.getBlockState(blockPos).getBlock() == this)
        {
            if (this.isDoubleChest(worldIn, blockPos))
            {
                return false;
            }

            adjacentChestCount++;
        }

        if (worldIn.getBlockState(eastPos).getBlock() == this)
        {
            if (this.isDoubleChest(worldIn, eastPos))
            {
                return false;
            }

            adjacentChestCount++;
        }

        if (worldIn.getBlockState(northPos).getBlock() == this)
        {
            if (this.isDoubleChest(worldIn, northPos))
            {
                return false;
            }

            adjacentChestCount++;
        }

        if (worldIn.getBlockState(southPos).getBlock() == this)
        {
            if (this.isDoubleChest(worldIn, southPos))
            {
                return false;
            }

            adjacentChestCount++;
        }

        return adjacentChestCount <= 1;
    }

    private boolean isDoubleChest(World worldIn, BlockPos pos)
    {
        if (worldIn.getBlockState(pos).getBlock() != this)
        {
            return false;
        }

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            if (worldIn.getBlockState(pos.offset(facing)).getBlock() == this)
            {
                return true;
            }
        }

        return false;
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        super.onNeighborBlockChange(worldIn, pos, state, neighborBlock);
        TileEntity tileEntity = worldIn.getTileEntity(pos);

        if (tileEntity instanceof TileEntityChest)
        {
            tileEntity.updateContainingBlockInfo();
        }
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state)
    {
        TileEntity tileEntity = worldIn.getTileEntity(pos);

        if (tileEntity instanceof IInventory)
        {
            InventoryHelper.dropInventoryItems(worldIn, pos, (IInventory)tileEntity);
            worldIn.updateComparatorOutputLevel(pos, this);
        }

        super.breakBlock(worldIn, pos, state);
    }

    @Override
    public boolean onBlockActivated(
        World worldIn,
        BlockPos pos,
        IBlockState state,
        EntityPlayer playerIn,
        EnumFacing side,
        float hitX,
        float hitY,
        float hitZ
    )
    {
        if (worldIn.isRemote)
        {
            return true;
        }

        ILockableContainer lockableContainer = this.getLockableContainer(worldIn, pos);

        if (lockableContainer != null)
        {
            playerIn.displayGUIChest(lockableContainer);

            if (this.chestType == 0)
            {
                playerIn.triggerAchievement(StatList.chestOpenedStat);
            }
            else if (this.chestType == 1)
            {
                playerIn.triggerAchievement(StatList.trappedChestTriggeredStat);
            }
        }

        return true;
    }

    public ILockableContainer getLockableContainer(World worldIn, BlockPos pos)
    {
        TileEntity tileEntity = worldIn.getTileEntity(pos);

        if (!(tileEntity instanceof TileEntityChest))
        {
            return null;
        }

        ILockableContainer lockableContainer = (TileEntityChest)tileEntity;

        if (this.isBlocked(worldIn, pos))
        {
            return null;
        }

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            BlockPos blockPos = pos.offset(facing);
            Block block = worldIn.getBlockState(blockPos).getBlock();

            if (block == this)
            {
                if (this.isBlocked(worldIn, blockPos))
                {
                    return null;
                }

                TileEntity neighborTileEntity = worldIn.getTileEntity(blockPos);

                if (neighborTileEntity instanceof TileEntityChest)
                {
                    if (facing != EnumFacing.WEST && facing != EnumFacing.NORTH)
                    {
                        lockableContainer = new InventoryLargeChest("container.chestDouble", lockableContainer, (TileEntityChest)neighborTileEntity);
                    }
                    else
                    {
                        lockableContainer = new InventoryLargeChest("container.chestDouble", (TileEntityChest)neighborTileEntity, lockableContainer);
                    }
                }
            }
        }

        return lockableContainer;
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta)
    {
        return new TileEntityChest();
    }

    @Override
    public boolean canProvidePower()
    {
        return this.chestType == 1;
    }

    @Override
    public int getWeakPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        if (!this.canProvidePower())
        {
            return 0;
        }

        int playerCount = 0;
        TileEntity tileEntity = worldIn.getTileEntity(pos);

        if (tileEntity instanceof TileEntityChest)
        {
            playerCount = ((TileEntityChest)tileEntity).numPlayersUsing;
        }

        return MathHelper.clamp_int(playerCount, 0, 15);
    }

    @Override
    public int getStrongPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        return side == EnumFacing.UP ? this.getWeakPower(worldIn, pos, state, side) : 0;
    }

    private boolean isBlocked(World worldIn, BlockPos pos)
    {
        return this.isBelowSolidBlock(worldIn, pos) || this.isOcelotSittingOnChest(worldIn, pos);
    }

    private boolean isBelowSolidBlock(World worldIn, BlockPos pos)
    {
        return worldIn.getBlockState(pos.up()).getBlock().isNormalCube();
    }

    private boolean isOcelotSittingOnChest(World worldIn, BlockPos pos)
    {
        for (Entity entity : worldIn.getEntitiesWithinAABB(
                    EntityOcelot.class,
                    new AxisAlignedBB(
                        pos.getX(),
                        pos.getY() + 1,
                        pos.getZ(),
                        pos.getX() + 1,
                        pos.getY() + 2,
                        pos.getZ() + 1
                    )
                ))
        {
            EntityOcelot entityOcelot = (EntityOcelot)entity;

            if (entityOcelot.isSitting())
            {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean hasComparatorInputOverride()
    {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World worldIn, BlockPos pos)
    {
        return Container.calcRedstoneFromInventory(this.getLockableContainer(worldIn, pos));
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        EnumFacing front = EnumFacing.getFront(meta);

        if (front.getAxis() == EnumFacing.Axis.Y)
        {
            front = EnumFacing.NORTH;
        }

        return this.getDefaultState().withProperty(FACING, front);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(FACING).getIndex();
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, FACING);
    }
}
