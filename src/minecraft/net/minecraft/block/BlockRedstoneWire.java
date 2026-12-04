package net.minecraft.block;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockRedstoneWire extends Block
{
    public static final PropertyEnum<BlockRedstoneWire.EnumAttachPosition> NORTH = PropertyEnum.create(
            "north", BlockRedstoneWire.EnumAttachPosition.class
        );
    public static final PropertyEnum<BlockRedstoneWire.EnumAttachPosition> EAST = PropertyEnum.create(
            "east", BlockRedstoneWire.EnumAttachPosition.class
        );
    public static final PropertyEnum<BlockRedstoneWire.EnumAttachPosition> SOUTH = PropertyEnum.create(
            "south", BlockRedstoneWire.EnumAttachPosition.class
        );
    public static final PropertyEnum<BlockRedstoneWire.EnumAttachPosition> WEST = PropertyEnum.create(
            "west", BlockRedstoneWire.EnumAttachPosition.class
        );
    public static final PropertyInteger POWER = PropertyInteger.create("power", 0, 15);
    private boolean canProvidePower = true;
    private final Set<BlockPos> blocksNeedingUpdate = Sets.newHashSet();

    public BlockRedstoneWire()
    {
        super(Material.circuits);
        this.setDefaultState(
            this.blockState
            .getBaseState()
            .withProperty(NORTH, BlockRedstoneWire.EnumAttachPosition.NONE)
            .withProperty(EAST, BlockRedstoneWire.EnumAttachPosition.NONE)
            .withProperty(SOUTH, BlockRedstoneWire.EnumAttachPosition.NONE)
            .withProperty(WEST, BlockRedstoneWire.EnumAttachPosition.NONE)
            .withProperty(POWER, 0)
        );
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos)
    {
        state = state.withProperty(WEST, this.getAttachPosition(worldIn, pos, EnumFacing.WEST));
        state = state.withProperty(EAST, this.getAttachPosition(worldIn, pos, EnumFacing.EAST));
        state = state.withProperty(NORTH, this.getAttachPosition(worldIn, pos, EnumFacing.NORTH));
        return state.withProperty(SOUTH, this.getAttachPosition(worldIn, pos, EnumFacing.SOUTH));
    }

    private BlockRedstoneWire.EnumAttachPosition getAttachPosition(IBlockAccess worldIn, BlockPos pos, EnumFacing direction)
    {
        BlockPos blockPos = pos.offset(direction);
        Block block = worldIn.getBlockState(pos.offset(direction)).getBlock();

        if (!canConnectTo(worldIn.getBlockState(blockPos), direction)
                && (block.isBlockNormalCube() || !canConnectUpwardsTo(worldIn.getBlockState(blockPos.down()))))
        {
            Block blockAbove = worldIn.getBlockState(pos.up()).getBlock();
            return !blockAbove.isBlockNormalCube() && block.isBlockNormalCube() && canConnectUpwardsTo(worldIn.getBlockState(blockPos.up()))
                   ? BlockRedstoneWire.EnumAttachPosition.UP
                   : BlockRedstoneWire.EnumAttachPosition.NONE;
        }
        else
        {
            return BlockRedstoneWire.EnumAttachPosition.SIDE;
        }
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
    public int colorMultiplier(IBlockAccess worldIn, BlockPos pos, int renderPass)
    {
        IBlockState blockState = worldIn.getBlockState(pos);
        return blockState.getBlock() != this
               ? super.colorMultiplier(worldIn, pos, renderPass)
               : this.colorMultiplier(blockState.getValue(POWER));
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        return World.doesBlockHaveSolidTopSurface(worldIn, pos.down())
               || worldIn.getBlockState(pos.down()).getBlock() == Blocks.glowstone;
    }

    private IBlockState updateSurroundingRedstone(World worldIn, BlockPos pos, IBlockState state)
    {
        state = this.calculateCurrentChanges(worldIn, pos, pos, state);
        List<BlockPos> list = Lists.newArrayList(this.blocksNeedingUpdate);
        this.blocksNeedingUpdate.clear();

        for (BlockPos blockPos : list)
        {
            worldIn.notifyNeighborsOfStateChange(blockPos, this);
        }

        return state;
    }

    private IBlockState calculateCurrentChanges(World worldIn, BlockPos pos1, BlockPos pos2, IBlockState state)
    {
        IBlockState blockState = state;
        int value = blockState.getValue(POWER);
        int strength = 0;
        strength = this.getMaxCurrentStrength(worldIn, pos2, strength);
        this.canProvidePower = false;
        int indirectPower = worldIn.isBlockIndirectlyGettingPowered(pos1);
        this.canProvidePower = true;

        if (indirectPower > 0 && indirectPower > strength - 1)
        {
            strength = indirectPower;
        }

        int maxNeighborStrength = 0;

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            BlockPos blockPos = pos1.offset(facing);
            boolean isNotSourcePos = blockPos.getX() != pos2.getX() || blockPos.getZ() != pos2.getZ();

            if (isNotSourcePos)
            {
                maxNeighborStrength = this.getMaxCurrentStrength(worldIn, blockPos, maxNeighborStrength);
            }

            if (worldIn.getBlockState(blockPos).getBlock().isNormalCube()
                    && !worldIn.getBlockState(pos1.up()).getBlock().isNormalCube())
            {
                if (isNotSourcePos && pos1.getY() >= pos2.getY())
                {
                    maxNeighborStrength = this.getMaxCurrentStrength(worldIn, blockPos.up(), maxNeighborStrength);
                }
            }
            else if (!worldIn.getBlockState(blockPos).getBlock().isNormalCube() && isNotSourcePos && pos1.getY() <= pos2.getY())
            {
                maxNeighborStrength = this.getMaxCurrentStrength(worldIn, blockPos.down(), maxNeighborStrength);
            }
        }

        if (maxNeighborStrength > strength)
        {
            strength = maxNeighborStrength - 1;
        }
        else if (strength > 0)
        {
            strength--;
        }
        else
        {
            strength = 0;
        }

        if (indirectPower > strength - 1)
        {
            strength = indirectPower;
        }

        if (value != strength)
        {
            state = state.withProperty(POWER, strength);

            if (worldIn.getBlockState(pos1) == blockState)
            {
                worldIn.setBlockState(pos1, state, 2);
            }

            this.blocksNeedingUpdate.add(pos1);

            for (EnumFacing neighborFacing : EnumFacing.values())
            {
                this.blocksNeedingUpdate.add(pos1.offset(neighborFacing));
            }
        }

        return state;
    }

    private void notifyWireNeighborsOfStateChange(World worldIn, BlockPos pos)
    {
        if (worldIn.getBlockState(pos).getBlock() == this)
        {
            worldIn.notifyNeighborsOfStateChange(pos, this);

            for (EnumFacing facing : EnumFacing.values())
            {
                worldIn.notifyNeighborsOfStateChange(pos.offset(facing), this);
            }
        }
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        if (!worldIn.isRemote)
        {
            this.updateSurroundingRedstone(worldIn, pos, state);

            for (EnumFacing facing : EnumFacing.Plane.VERTICAL)
            {
                worldIn.notifyNeighborsOfStateChange(pos.offset(facing), this);
            }

            for (EnumFacing horizontalFacing : EnumFacing.Plane.HORIZONTAL)
            {
                this.notifyWireNeighborsOfStateChange(worldIn, pos.offset(horizontalFacing));
            }

            for (EnumFacing diagonalFacing : EnumFacing.Plane.HORIZONTAL)
            {
                BlockPos blockPos = pos.offset(diagonalFacing);

                if (worldIn.getBlockState(blockPos).getBlock().isNormalCube())
                {
                    this.notifyWireNeighborsOfStateChange(worldIn, blockPos.up());
                }
                else
                {
                    this.notifyWireNeighborsOfStateChange(worldIn, blockPos.down());
                }
            }
        }
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state)
    {
        super.breakBlock(worldIn, pos, state);

        if (!worldIn.isRemote)
        {
            for (EnumFacing facing : EnumFacing.values())
            {
                worldIn.notifyNeighborsOfStateChange(pos.offset(facing), this);
            }

            this.updateSurroundingRedstone(worldIn, pos, state);

            for (EnumFacing horizontalFacing : EnumFacing.Plane.HORIZONTAL)
            {
                this.notifyWireNeighborsOfStateChange(worldIn, pos.offset(horizontalFacing));
            }

            for (EnumFacing diagonalFacing : EnumFacing.Plane.HORIZONTAL)
            {
                BlockPos blockPos = pos.offset(diagonalFacing);

                if (worldIn.getBlockState(blockPos).getBlock().isNormalCube())
                {
                    this.notifyWireNeighborsOfStateChange(worldIn, blockPos.up());
                }
                else
                {
                    this.notifyWireNeighborsOfStateChange(worldIn, blockPos.down());
                }
            }
        }
    }

    private int getMaxCurrentStrength(World worldIn, BlockPos pos, int strength)
    {
        if (worldIn.getBlockState(pos).getBlock() != this)
        {
            return strength;
        }

        int value = worldIn.getBlockState(pos).getValue(POWER);
        return value > strength ? value : strength;
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (!worldIn.isRemote)
        {
            if (this.canPlaceBlockAt(worldIn, pos))
            {
                this.updateSurroundingRedstone(worldIn, pos, state);
            }
            else
            {
                this.dropBlockAsItem(worldIn, pos, state, 0);
                worldIn.setBlockToAir(pos);
            }
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune)
    {
        return Items.redstone;
    }

    @Override
    public int getStrongPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        return !this.canProvidePower ? 0 : this.getWeakPower(worldIn, pos, state, side);
    }

    @Override
    public int getWeakPower(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing side)
    {
        if (!this.canProvidePower)
        {
            return 0;
        }

        int value = state.getValue(POWER);

        if (value == 0)
        {
            return 0;
        }

        if (side == EnumFacing.UP)
        {
            return value;
        }

        EnumSet<EnumFacing> set = EnumSet.noneOf(EnumFacing.class);

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            if (this.isPowerSourceAt(worldIn, pos, facing))
            {
                set.add(facing);
            }
        }

        if (side.getAxis().isHorizontal() && set.isEmpty())
        {
            return value;
        }
        else
        {
            return set.contains(side) && !set.contains(side.rotateYCCW()) && !set.contains(side.rotateY()) ? value : 0;
        }
    }

    private boolean isPowerSourceAt(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        BlockPos blockPos = pos.offset(side);
        IBlockState blockState = worldIn.getBlockState(blockPos);
        Block block = blockState.getBlock();
        boolean isNormalCube = block.isNormalCube();
        boolean isBlockAboveNormalCube = worldIn.getBlockState(pos.up()).getBlock().isNormalCube();

        if (!isBlockAboveNormalCube && isNormalCube && canConnectUpwardsTo(worldIn, blockPos.up()))
        {
            return true;
        }
        else if (canConnectTo(blockState, side))
        {
            return true;
        }
        else
        {
            return block == Blocks.powered_repeater && blockState.getValue(BlockRedstoneDiode.FACING) == side
                   ? true
                   : !isNormalCube && canConnectUpwardsTo(worldIn, blockPos.down());
        }
    }

    protected static boolean canConnectUpwardsTo(IBlockAccess worldIn, BlockPos pos)
    {
        return canConnectUpwardsTo(worldIn.getBlockState(pos));
    }

    protected static boolean canConnectUpwardsTo(IBlockState state)
    {
        return canConnectTo(state, null);
    }

    protected static boolean canConnectTo(IBlockState blockState, EnumFacing side)
    {
        Block block = blockState.getBlock();

        if (block == Blocks.redstone_wire)
        {
            return true;
        }
        else if (Blocks.unpowered_repeater.isAssociated(block))
        {
            EnumFacing value = blockState.getValue(BlockRedstoneRepeater.FACING);
            return value == side || value.getOpposite() == side;
        }
        else
        {
            return block.canProvidePower() && side != null;
        }
    }

    @Override
    public boolean canProvidePower()
    {
        return this.canProvidePower;
    }

    private int colorMultiplier(int powerLevel)
    {
        float powerFraction = powerLevel / 15.0F;
        float red = powerFraction * 0.6F + 0.4F;

        if (powerLevel == 0)
        {
            red = 0.3F;
        }

        float green = powerFraction * powerFraction * 0.7F - 0.5F;
        float blue = powerFraction * powerFraction * 0.6F - 0.7F;

        if (green < 0.0F)
        {
            green = 0.0F;
        }

        if (blue < 0.0F)
        {
            blue = 0.0F;
        }

        int redByte = MathHelper.clamp_int((int)(red * 255.0F), 0, 255);
        int greenByte = MathHelper.clamp_int((int)(green * 255.0F), 0, 255);
        int blueByte = MathHelper.clamp_int((int)(blue * 255.0F), 0, 255);
        return 0xFF000000 | redByte << 16 | greenByte << 8 | blueByte;
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        int value = state.getValue(POWER);

        if (value != 0)
        {
            double xCoord = pos.getX() + 0.5 + (rand.nextFloat() - 0.5) * 0.2;
            double yCoord = pos.getY() + 0.0625F;
            double zCoord = pos.getZ() + 0.5 + (rand.nextFloat() - 0.5) * 0.2;
            float powerFraction = value / 15.0F;
            float xOffset = powerFraction * 0.6F + 0.4F;
            float yOffset = Math.max(0.0F, powerFraction * powerFraction * 0.7F - 0.5F);
            float zOffset = Math.max(0.0F, powerFraction * powerFraction * 0.6F - 0.7F);
            worldIn.spawnParticle(EnumParticleTypes.REDSTONE, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset);
        }
    }

    @Override
    public Item getItem(World worldIn, BlockPos pos)
    {
        return Items.redstone;
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return EnumWorldBlockLayer.CUTOUT;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(POWER, meta);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(POWER);
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, NORTH, EAST, SOUTH, WEST, POWER);
    }

    enum EnumAttachPosition implements IStringSerializable
    {
        UP("up"),
        SIDE("side"),
        NONE("none");

        private final String name;

        EnumAttachPosition(String name)
        {
            this.name = name;
        }

        @Override
        public String toString()
        {
            return this.getName();
        }

        @Override
        public String getName()
        {
            return this.name;
        }
    }
}
