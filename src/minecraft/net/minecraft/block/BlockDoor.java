package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockDoor extends Block
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public static final PropertyBool OPEN = PropertyBool.create("open");
    public static final PropertyEnum<BlockDoor.EnumHingePosition> HINGE = PropertyEnum.create("hinge", BlockDoor.EnumHingePosition.class);
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyEnum<BlockDoor.EnumDoorHalf> HALF = PropertyEnum.create("half", BlockDoor.EnumDoorHalf.class);

    protected BlockDoor(Material materialIn)
    {
        super(materialIn);
        this.setDefaultState(
            this.blockState
            .getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(OPEN, false)
            .withProperty(HINGE, BlockDoor.EnumHingePosition.LEFT)
            .withProperty(POWERED, false)
            .withProperty(HALF, BlockDoor.EnumDoorHalf.LOWER)
        );
    }

    @Override
    public String getLocalizedName()
    {
        return StatCollector.translateToLocal((this.getUnlocalizedName() + ".name").replaceAll("tile", "item"));
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess worldIn, BlockPos pos)
    {
        return isOpen(combineMetadata(worldIn, pos));
    }

    @Override
    public boolean isFullCube()
    {
        return false;
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(World worldIn, BlockPos pos)
    {
        this.setBlockBoundsBasedOnState(worldIn, pos);
        return super.getSelectedBoundingBox(worldIn, pos);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        this.setBlockBoundsBasedOnState(worldIn, pos);
        return super.getCollisionBoundingBox(worldIn, pos, state);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        this.setBoundBasedOnMeta(combineMetadata(worldIn, pos));
    }

    private void setBoundBasedOnMeta(int combinedMeta)
    {
        float maxZ = 0.1875F;
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 1.0F);
        EnumFacing facing = getFacing(combinedMeta);
        boolean isDoorOpen = isOpen(combinedMeta);
        boolean isLeftHinged = isHingeLeft(combinedMeta);

        if (isDoorOpen)
        {
            if (facing == EnumFacing.EAST)
            {
                if (!isLeftHinged)
                {
                    this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, maxZ);
                }
                else
                {
                    this.setBlockBounds(0.0F, 0.0F, 1.0F - maxZ, 1.0F, 1.0F, 1.0F);
                }
            }
            else if (facing == EnumFacing.SOUTH)
            {
                if (!isLeftHinged)
                {
                    this.setBlockBounds(1.0F - maxZ, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
                }
                else
                {
                    this.setBlockBounds(0.0F, 0.0F, 0.0F, maxZ, 1.0F, 1.0F);
                }
            }
            else if (facing == EnumFacing.WEST)
            {
                if (!isLeftHinged)
                {
                    this.setBlockBounds(0.0F, 0.0F, 1.0F - maxZ, 1.0F, 1.0F, 1.0F);
                }
                else
                {
                    this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, maxZ);
                }
            }
            else if (facing == EnumFacing.NORTH)
            {
                if (!isLeftHinged)
                {
                    this.setBlockBounds(0.0F, 0.0F, 0.0F, maxZ, 1.0F, 1.0F);
                }
                else
                {
                    this.setBlockBounds(1.0F - maxZ, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
                }
            }
        }
        else if (facing == EnumFacing.EAST)
        {
            this.setBlockBounds(0.0F, 0.0F, 0.0F, maxZ, 1.0F, 1.0F);
        }
        else if (facing == EnumFacing.SOUTH)
        {
            this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, maxZ);
        }
        else if (facing == EnumFacing.WEST)
        {
            this.setBlockBounds(1.0F - maxZ, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
        else if (facing == EnumFacing.NORTH)
        {
            this.setBlockBounds(0.0F, 0.0F, 1.0F - maxZ, 1.0F, 1.0F, 1.0F);
        }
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
        if (this.blockMaterial == Material.iron)
        {
            return true;
        }

        BlockPos blockPos = state.getValue(HALF) == BlockDoor.EnumDoorHalf.LOWER ? pos : pos.down();
        IBlockState blockState = pos.equals(blockPos) ? state : worldIn.getBlockState(blockPos);

        if (blockState.getBlock() != this)
        {
            return false;
        }

        state = blockState.cycleProperty(OPEN);
        worldIn.setBlockState(blockPos, state, 2);
        worldIn.markBlockRangeForRenderUpdate(blockPos, pos);
        worldIn.playAuxSFXAtEntity(playerIn, state.getValue(OPEN) ? 1003 : 1006, pos, 0);
        return true;
    }

    public void toggleDoor(World worldIn, BlockPos pos, boolean open)
    {
        IBlockState blockState = worldIn.getBlockState(pos);

        if (blockState.getBlock() == this)
        {
            BlockPos blockPos = blockState.getValue(HALF) == BlockDoor.EnumDoorHalf.LOWER ? pos : pos.down();
            IBlockState lowerHalfState = pos == blockPos ? blockState : worldIn.getBlockState(blockPos);

            if (lowerHalfState.getBlock() == this && lowerHalfState.getValue(OPEN) != open)
            {
                worldIn.setBlockState(blockPos, lowerHalfState.withProperty(OPEN, open), 2);
                worldIn.markBlockRangeForRenderUpdate(blockPos, pos);
                worldIn.playAuxSFXAtEntity(null, open ? 1003 : 1006, pos, 0);
            }
        }
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (state.getValue(HALF) == BlockDoor.EnumDoorHalf.UPPER)
        {
            BlockPos blockPos = pos.down();
            IBlockState blockState = worldIn.getBlockState(blockPos);

            if (blockState.getBlock() != this)
            {
                worldIn.setBlockToAir(pos);
            }
            else if (neighborBlock != this)
            {
                this.onNeighborBlockChange(worldIn, blockPos, blockState, neighborBlock);
            }
        }
        else
        {
            boolean isDestroyed = false;
            BlockPos upperPos = pos.up();
            IBlockState upperState = worldIn.getBlockState(upperPos);

            if (upperState.getBlock() != this)
            {
                worldIn.setBlockToAir(pos);
                isDestroyed = true;
            }

            if (!World.doesBlockHaveSolidTopSurface(worldIn, pos.down()))
            {
                worldIn.setBlockToAir(pos);
                isDestroyed = true;

                if (upperState.getBlock() == this)
                {
                    worldIn.setBlockToAir(upperPos);
                }
            }

            if (isDestroyed)
            {
                if (!worldIn.isRemote)
                {
                    this.dropBlockAsItem(worldIn, pos, state, 0);
                }
            }
            else
            {
                boolean value = worldIn.isBlockPowered(pos) || worldIn.isBlockPowered(upperPos);

                if ((value || neighborBlock.canProvidePower()) && neighborBlock != this && value != upperState.getValue(POWERED))
                {
                    worldIn.setBlockState(upperPos, upperState.withProperty(POWERED, value), 2);

                    if (value != state.getValue(OPEN))
                    {
                        worldIn.setBlockState(pos, state.withProperty(OPEN, value), 2);
                        worldIn.markBlockRangeForRenderUpdate(pos, pos);
                        worldIn.playAuxSFXAtEntity(null, value ? 1003 : 1006, pos, 0);
                    }
                }
            }
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune)
    {
        return state.getValue(HALF) == BlockDoor.EnumDoorHalf.UPPER ? null : this.getItem();
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World worldIn, BlockPos pos, Vec3 start, Vec3 end)
    {
        this.setBlockBoundsBasedOnState(worldIn, pos);
        return super.collisionRayTrace(worldIn, pos, start, end);
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        return pos.getY() >= 255
               ? false
               : World.doesBlockHaveSolidTopSurface(worldIn, pos.down())
               && super.canPlaceBlockAt(worldIn, pos)
               && super.canPlaceBlockAt(worldIn, pos.up());
    }

    @Override
    public int getMobilityFlag()
    {
        return 1;
    }

    public static int combineMetadata(IBlockAccess worldIn, BlockPos pos)
    {
        IBlockState blockState = worldIn.getBlockState(pos);
        int meta = blockState.getBlock().getMetaFromState(blockState);
        boolean isUpperHalf = isTop(meta);
        IBlockState lowerState = worldIn.getBlockState(pos.down());
        int lowerMeta = lowerState.getBlock().getMetaFromState(lowerState);
        int lowerHalfMeta = isUpperHalf ? lowerMeta : meta;
        IBlockState upperState = worldIn.getBlockState(pos.up());
        int upperMeta = upperState.getBlock().getMetaFromState(upperState);
        int upperHalfMeta = isUpperHalf ? meta : upperMeta;
        boolean isHingeRight = (upperHalfMeta & 1) != 0;
        boolean isPowered = (upperHalfMeta & 2) != 0;
        return removeHalfBit(lowerHalfMeta) | (isUpperHalf ? 8 : 0) | (isHingeRight ? 16 : 0) | (isPowered ? 32 : 0);
    }

    @Override
    public Item getItem(World worldIn, BlockPos pos)
    {
        return this.getItem();
    }

    private Item getItem()
    {
        if (this == Blocks.iron_door)
        {
            return Items.iron_door;
        }
        else if (this == Blocks.spruce_door)
        {
            return Items.spruce_door;
        }
        else if (this == Blocks.birch_door)
        {
            return Items.birch_door;
        }
        else if (this == Blocks.jungle_door)
        {
            return Items.jungle_door;
        }
        else if (this == Blocks.acacia_door)
        {
            return Items.acacia_door;
        }
        else
        {
            return this == Blocks.dark_oak_door ? Items.dark_oak_door : Items.oak_door;
        }
    }

    @Override
    public void onBlockHarvested(World worldIn, BlockPos pos, IBlockState state, EntityPlayer player)
    {
        BlockPos blockPos = pos.down();

        if (player.capabilities.isCreativeMode
                && state.getValue(HALF) == BlockDoor.EnumDoorHalf.UPPER
                && worldIn.getBlockState(blockPos).getBlock() == this)
        {
            worldIn.setBlockToAir(blockPos);
        }
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return EnumWorldBlockLayer.CUTOUT;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos)
    {
        if (state.getValue(HALF) == BlockDoor.EnumDoorHalf.LOWER)
        {
            IBlockState blockState = worldIn.getBlockState(pos.up());

            if (blockState.getBlock() == this)
            {
                state = state.withProperty(HINGE, blockState.getValue(HINGE))
                              .withProperty(POWERED, blockState.getValue(POWERED));
            }
        }
        else
        {
            IBlockState lowerHalfState = worldIn.getBlockState(pos.down());

            if (lowerHalfState.getBlock() == this)
            {
                state = state.withProperty(FACING, lowerHalfState.getValue(FACING))
                              .withProperty(OPEN, lowerHalfState.getValue(OPEN));
            }
        }

        return state;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return (meta & 8) > 0
               ? this.getDefaultState()
               .withProperty(HALF, BlockDoor.EnumDoorHalf.UPPER)
               .withProperty(HINGE, (meta & 1) > 0 ? BlockDoor.EnumHingePosition.RIGHT : BlockDoor.EnumHingePosition.LEFT)
               .withProperty(POWERED, (meta & 2) > 0)
               : this.getDefaultState()
               .withProperty(HALF, BlockDoor.EnumDoorHalf.LOWER)
               .withProperty(FACING, EnumFacing.getHorizontal(meta & 3).rotateYCCW())
               .withProperty(OPEN, (meta & 4) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta = 0;

        if (state.getValue(HALF) == BlockDoor.EnumDoorHalf.UPPER)
        {
            meta |= 8;

            if (state.getValue(HINGE) == BlockDoor.EnumHingePosition.RIGHT)
            {
                meta |= 1;
            }

            if (state.getValue(POWERED))
            {
                meta |= 2;
            }
        }
        else
        {
            meta |= state.getValue(FACING).rotateY().getHorizontalIndex();

            if (state.getValue(OPEN))
            {
                meta |= 4;
            }
        }

        return meta;
    }

    protected static int removeHalfBit(int meta)
    {
        return meta & 7;
    }

    public static boolean isOpen(IBlockAccess worldIn, BlockPos pos)
    {
        return isOpen(combineMetadata(worldIn, pos));
    }

    public static EnumFacing getFacing(IBlockAccess worldIn, BlockPos pos)
    {
        return getFacing(combineMetadata(worldIn, pos));
    }

    public static EnumFacing getFacing(int combinedMeta)
    {
        return EnumFacing.getHorizontal(combinedMeta & 3).rotateYCCW();
    }

    protected static boolean isOpen(int combinedMeta)
    {
        return (combinedMeta & 4) != 0;
    }

    protected static boolean isTop(int meta)
    {
        return (meta & 8) != 0;
    }

    protected static boolean isHingeLeft(int combinedMeta)
    {
        return (combinedMeta & 16) != 0;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, HALF, FACING, OPEN, HINGE, POWERED);
    }

    public enum EnumDoorHalf implements IStringSerializable
    {
        UPPER,
        LOWER;

        @Override
        public String toString()
        {
            return this.getName();
        }

        @Override
        public String getName()
        {
            return this == UPPER ? "upper" : "lower";
        }
    }

    public enum EnumHingePosition implements IStringSerializable
    {
        LEFT,
        RIGHT;

        @Override
        public String toString()
        {
            return this.getName();
        }

        @Override
        public String getName()
        {
            return this == LEFT ? "left" : "right";
        }
    }
}
