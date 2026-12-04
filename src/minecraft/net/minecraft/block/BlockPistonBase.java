package net.minecraft.block;

import java.util.List;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockPistonStructureHelper;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityPiston;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockPistonBase extends Block
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    public static final PropertyBool EXTENDED = PropertyBool.create("extended");
    private final boolean isSticky;

    public BlockPistonBase(boolean isSticky)
    {
        super(Material.piston);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(EXTENDED, false));
        this.isSticky = isSticky;
        this.setStepSound(soundTypePiston);
        this.setHardness(0.5F);
        this.setCreativeTab(CreativeTabs.tabRedstone);
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack)
    {
        worldIn.setBlockState(pos, state.withProperty(FACING, getFacingFromEntity(worldIn, pos, placer)), 2);

        if (!worldIn.isRemote)
        {
            this.checkForMove(worldIn, pos, state);
        }
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (!worldIn.isRemote)
        {
            this.checkForMove(worldIn, pos, state);
        }
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        if (!worldIn.isRemote && worldIn.getTileEntity(pos) == null)
        {
            this.checkForMove(worldIn, pos, state);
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
        return this.getDefaultState().withProperty(FACING, getFacingFromEntity(worldIn, pos, placer)).withProperty(EXTENDED, false);
    }

    private void checkForMove(World worldIn, BlockPos pos, IBlockState state)
    {
        EnumFacing value = state.getValue(FACING);
        boolean shouldBeExtended = this.shouldBeExtended(worldIn, pos, value);

        if (shouldBeExtended && !state.getValue(EXTENDED))
        {
            if (new BlockPistonStructureHelper(worldIn, pos, value, true).canMove())
            {
                worldIn.addBlockEvent(pos, this, 0, value.getIndex());
            }
        }
        else if (!shouldBeExtended && state.getValue(EXTENDED))
        {
            worldIn.setBlockState(pos, state.withProperty(EXTENDED, false), 2);
            worldIn.addBlockEvent(pos, this, 1, value.getIndex());
        }
    }

    private boolean shouldBeExtended(World worldIn, BlockPos pos, EnumFacing facing)
    {
        for (EnumFacing sideFacing : EnumFacing.values())
        {
            if (sideFacing != facing && worldIn.isSidePowered(pos.offset(sideFacing), sideFacing))
            {
                return true;
            }
        }

        if (worldIn.isSidePowered(pos, EnumFacing.DOWN))
        {
            return true;
        }

        BlockPos blockPos = pos.up();

        for (EnumFacing aboveSideFacing : EnumFacing.values())
        {
            if (aboveSideFacing != EnumFacing.DOWN && worldIn.isSidePowered(blockPos.offset(aboveSideFacing), aboveSideFacing))
            {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean onBlockEventReceived(World worldIn, BlockPos pos, IBlockState state, int eventID, int eventParam)
    {
        EnumFacing value = state.getValue(FACING);

        if (!worldIn.isRemote)
        {
            boolean shouldBeExtended = this.shouldBeExtended(worldIn, pos, value);

            if (shouldBeExtended && eventID == 1)
            {
                worldIn.setBlockState(pos, state.withProperty(EXTENDED, true), 2);
                return false;
            }

            if (!shouldBeExtended && eventID == 0)
            {
                return false;
            }
        }

        if (eventID == 0)
        {
            if (!this.doMove(worldIn, pos, value, true))
            {
                return false;
            }

            worldIn.setBlockState(pos, state.withProperty(EXTENDED, true), 2);
            worldIn.playSoundEffect(
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                "tile.piston.out",
                0.5F,
                worldIn.rand.nextFloat() * 0.25F + 0.6F
            );
        }
        else if (eventID == 1)
        {
            TileEntity tileEntity = worldIn.getTileEntity(pos.offset(value));

            if (tileEntity instanceof TileEntityPiston)
            {
                ((TileEntityPiston)tileEntity).clearPistonTileEntity();
            }

            worldIn.setBlockState(
                pos,
                Blocks.piston_extension
                .getDefaultState()
                .withProperty(BlockPistonMoving.FACING, value)
                .withProperty(
                    BlockPistonMoving.TYPE,
                    this.isSticky ? BlockPistonExtension.EnumPistonType.STICKY : BlockPistonExtension.EnumPistonType.DEFAULT
                ),
                3
            );
            worldIn.setTileEntity(pos, BlockPistonMoving.newTileEntity(this.getStateFromMeta(eventParam), value, false, true));

            if (this.isSticky)
            {
                BlockPos blockPos = pos.add(value.getFrontOffsetX() * 2, value.getFrontOffsetY() * 2, value.getFrontOffsetZ() * 2);
                Block block = worldIn.getBlockState(blockPos).getBlock();
                boolean hasFinishedExtension = false;

                if (block == Blocks.piston_extension)
                {
                    TileEntity pulledTileEntity = worldIn.getTileEntity(blockPos);

                    if (pulledTileEntity instanceof TileEntityPiston)
                    {
                        TileEntityPiston tileEntityPiston = (TileEntityPiston)pulledTileEntity;

                        if (tileEntityPiston.getFacing() == value && tileEntityPiston.isExtending())
                        {
                            tileEntityPiston.clearPistonTileEntity();
                            hasFinishedExtension = true;
                        }
                    }
                }

                if (!hasFinishedExtension
                        && block.getMaterial() != Material.air
                        && canPush(block, worldIn, blockPos, value.getOpposite(), false)
                        && (block.getMobilityFlag() == 0 || block == Blocks.piston || block == Blocks.sticky_piston))
                {
                    this.doMove(worldIn, pos, value, false);
                }
            }
            else
            {
                worldIn.setBlockToAir(pos.offset(value));
            }

            worldIn.playSoundEffect(
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                "tile.piston.in",
                0.5F,
                worldIn.rand.nextFloat() * 0.15F + 0.6F
            );
        }

        return true;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        IBlockState blockState = worldIn.getBlockState(pos);

        if (blockState.getBlock() == this && blockState.getValue(EXTENDED))
        {
            float headThickness = 0.25F;
            EnumFacing value = blockState.getValue(FACING);

            if (value != null)
            {
                switch (value)
                {
                    case DOWN:
                        this.setBlockBounds(0.0F, 0.25F, 0.0F, 1.0F, 1.0F, 1.0F);
                        break;

                    case UP:
                        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.75F, 1.0F);
                        break;

                    case NORTH:
                        this.setBlockBounds(0.0F, 0.0F, 0.25F, 1.0F, 1.0F, 1.0F);
                        break;

                    case SOUTH:
                        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.75F);
                        break;

                    case WEST:
                        this.setBlockBounds(0.25F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
                        break;

                    case EAST:
                        this.setBlockBounds(0.0F, 0.0F, 0.0F, 0.75F, 1.0F, 1.0F);
                }
            }
        }
        else
        {
            this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    @Override
    public void setBlockBoundsForItemRender()
    {
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void addCollisionBoxesToList(
        World worldIn, BlockPos pos, IBlockState state, AxisAlignedBB mask, List<AxisAlignedBB> list, Entity collidingEntity
    )
    {
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        super.addCollisionBoxesToList(worldIn, pos, state, mask, list, collidingEntity);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        this.setBlockBoundsBasedOnState(worldIn, pos);
        return super.getCollisionBoundingBox(worldIn, pos, state);
    }

    @Override
    public boolean isFullCube()
    {
        return false;
    }

    public static EnumFacing getFacing(int meta)
    {
        int index = meta & 7;
        return index > 5 ? null : EnumFacing.getFront(index);
    }

    public static EnumFacing getFacingFromEntity(World worldIn, BlockPos clickedBlock, EntityLivingBase entityIn)
    {
        if (MathHelper.abs((float)entityIn.posX - clickedBlock.getX()) < 2.0F
                && MathHelper.abs((float)entityIn.posZ - clickedBlock.getZ()) < 2.0F)
        {
            double eyeY = entityIn.posY + entityIn.getEyeHeight();

            if (eyeY - clickedBlock.getY() > 2.0)
            {
                return EnumFacing.UP;
            }

            if (clickedBlock.getY() - eyeY > 0.0)
            {
                return EnumFacing.DOWN;
            }
        }

        return entityIn.getHorizontalFacing().getOpposite();
    }

    public static boolean canPush(Block blockIn, World worldIn, BlockPos pos, EnumFacing direction, boolean allowDestroy)
    {
        if (blockIn == Blocks.obsidian)
        {
            return false;
        }

        if (!worldIn.getWorldBorder().contains(pos))
        {
            return false;
        }

        if (pos.getY() >= 0 && (direction != EnumFacing.DOWN || pos.getY() != 0))
        {
            if (pos.getY() <= worldIn.getHeight() - 1
                    && (direction != EnumFacing.UP || pos.getY() != worldIn.getHeight() - 1))
            {
                if (blockIn != Blocks.piston && blockIn != Blocks.sticky_piston)
                {
                    if (blockIn.getBlockHardness(worldIn, pos) == -1.0F)
                    {
                        return false;
                    }

                    if (blockIn.getMobilityFlag() == 2)
                    {
                        return false;
                    }

                    if (blockIn.getMobilityFlag() == 1)
                    {
                        if (!allowDestroy)
                        {
                            return false;
                        }

                        return true;
                    }
                }
                else if (worldIn.getBlockState(pos).getValue(EXTENDED))
                {
                    return false;
                }

                return !(blockIn instanceof ITileEntityProvider);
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

    private boolean doMove(World worldIn, BlockPos pos, EnumFacing direction, boolean extending)
    {
        if (!extending)
        {
            worldIn.setBlockToAir(pos.offset(direction));
        }

        BlockPistonStructureHelper blockPistonStructureHelper = new BlockPistonStructureHelper(worldIn, pos, direction, extending);
        List<BlockPos> blocksToMove = blockPistonStructureHelper.getBlocksToMove();
        List<BlockPos> blocksToDestroy = blockPistonStructureHelper.getBlocksToDestroy();

        if (!blockPistonStructureHelper.canMove())
        {
            return false;
        }

        int blockIndex = blocksToMove.size() + blocksToDestroy.size();
        Block[] blocks = new Block[blockIndex];
        EnumFacing facing = extending ? direction : direction.getOpposite();

        for (int index = blocksToDestroy.size() - 1; index >= 0; index--)
        {
            BlockPos blockPos = blocksToDestroy.get(index);
            Block block = worldIn.getBlockState(blockPos).getBlock();
            block.dropBlockAsItem(worldIn, blockPos, worldIn.getBlockState(blockPos), 0);
            worldIn.setBlockToAir(blockPos);
            blocks[--blockIndex] = block;
        }

        for (int moveIndex = blocksToMove.size() - 1; moveIndex >= 0; moveIndex--)
        {
            BlockPos movingPos = blocksToMove.get(moveIndex);
            IBlockState blockState = worldIn.getBlockState(movingPos);
            Block movingBlock = blockState.getBlock();
            int meta = movingBlock.getMetaFromState(blockState);
            worldIn.setBlockToAir(movingPos);
            movingPos = movingPos.offset(facing);
            worldIn.setBlockState(movingPos, Blocks.piston_extension.getDefaultState().withProperty(FACING, direction), 4);
            worldIn.setTileEntity(movingPos, BlockPistonMoving.newTileEntity(blockState, direction, extending, false));
            blocks[--blockIndex] = movingBlock;
        }

        BlockPos headPos = pos.offset(direction);

        if (extending)
        {
            BlockPistonExtension.EnumPistonType blockpistonextension$enumpistontype = this.isSticky
                ? BlockPistonExtension.EnumPistonType.STICKY
                : BlockPistonExtension.EnumPistonType.DEFAULT;
            IBlockState pistonHeadState = Blocks.piston_head
                                       .getDefaultState()
                                       .withProperty(BlockPistonExtension.FACING, direction)
                                       .withProperty(BlockPistonExtension.TYPE, blockpistonextension$enumpistontype);
            IBlockState movingPistonState = Blocks.piston_extension
                                       .getDefaultState()
                                       .withProperty(BlockPistonMoving.FACING, direction)
                                       .withProperty(
                                           BlockPistonMoving.TYPE, this.isSticky ? BlockPistonExtension.EnumPistonType.STICKY : BlockPistonExtension.EnumPistonType.DEFAULT
                                       );
            worldIn.setBlockState(headPos, movingPistonState, 4);
            worldIn.setTileEntity(headPos, BlockPistonMoving.newTileEntity(pistonHeadState, direction, true, false));
        }

        for (int notifyDestroyedIndex = blocksToDestroy.size() - 1; notifyDestroyedIndex >= 0; notifyDestroyedIndex--)
        {
            worldIn.notifyNeighborsOfStateChange(blocksToDestroy.get(notifyDestroyedIndex), blocks[blockIndex++]);
        }

        for (int notifyMovedIndex = blocksToMove.size() - 1; notifyMovedIndex >= 0; notifyMovedIndex--)
        {
            worldIn.notifyNeighborsOfStateChange(blocksToMove.get(notifyMovedIndex), blocks[blockIndex++]);
        }

        if (extending)
        {
            worldIn.notifyNeighborsOfStateChange(headPos, Blocks.piston_head);
            worldIn.notifyNeighborsOfStateChange(pos, this);
        }

        return true;
    }

    @Override
    public IBlockState getStateForEntityRender(IBlockState state)
    {
        return this.getDefaultState().withProperty(FACING, EnumFacing.UP);
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(FACING, getFacing(meta)).withProperty(EXTENDED, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta = 0;
        meta |= state.getValue(FACING).getIndex();

        if (state.getValue(EXTENDED))
        {
            meta |= 8;
        }

        return meta;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, FACING, EXTENDED);
    }
}
