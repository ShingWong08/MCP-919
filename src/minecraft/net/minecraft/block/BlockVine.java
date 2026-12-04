package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.ColorizerFoliage;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockVine extends Block
{
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool[] ALL_FACES = new PropertyBool[] {UP, NORTH, SOUTH, WEST, EAST};

    public BlockVine()
    {
        super(Material.vine);
        this.setDefaultState(
            this.blockState
            .getBaseState()
            .withProperty(UP, false)
            .withProperty(NORTH, false)
            .withProperty(EAST, false)
            .withProperty(SOUTH, false)
            .withProperty(WEST, false)
        );
        this.setTickRandomly(true);
        this.setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos)
    {
        return state.withProperty(UP, worldIn.getBlockState(pos.up()).getBlock().isBlockNormalCube());
    }

    @Override
    public void setBlockBoundsForItemRender()
    {
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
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
    public boolean isReplaceable(World worldIn, BlockPos pos)
    {
        return true;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        float vineThickness = 0.0625F;
        float minX = 1.0F;
        float minY = 1.0F;
        float minZ = 1.0F;
        float maxX = 0.0F;
        float maxY = 0.0F;
        float maxZ = 0.0F;
        boolean isAttachedToSide = false;

        if (worldIn.getBlockState(pos).getValue(WEST))
        {
            maxX = Math.max(maxX, 0.0625F);
            minX = 0.0F;
            minY = 0.0F;
            maxY = 1.0F;
            minZ = 0.0F;
            maxZ = 1.0F;
            isAttachedToSide = true;
        }

        if (worldIn.getBlockState(pos).getValue(EAST))
        {
            minX = Math.min(minX, 0.9375F);
            maxX = 1.0F;
            minY = 0.0F;
            maxY = 1.0F;
            minZ = 0.0F;
            maxZ = 1.0F;
            isAttachedToSide = true;
        }

        if (worldIn.getBlockState(pos).getValue(NORTH))
        {
            maxZ = Math.max(maxZ, 0.0625F);
            minZ = 0.0F;
            minX = 0.0F;
            maxX = 1.0F;
            minY = 0.0F;
            maxY = 1.0F;
            isAttachedToSide = true;
        }

        if (worldIn.getBlockState(pos).getValue(SOUTH))
        {
            minZ = Math.min(minZ, 0.9375F);
            maxZ = 1.0F;
            minX = 0.0F;
            maxX = 1.0F;
            minY = 0.0F;
            maxY = 1.0F;
            isAttachedToSide = true;
        }

        if (!isAttachedToSide && this.canPlaceOn(worldIn.getBlockState(pos.up()).getBlock()))
        {
            minY = Math.min(minY, 0.9375F);
            maxY = 1.0F;
            minX = 0.0F;
            maxX = 1.0F;
            minZ = 0.0F;
            maxZ = 1.0F;
        }

        this.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        return null;
    }

    @Override
    public boolean canPlaceBlockOnSide(World worldIn, BlockPos pos, EnumFacing side)
    {
        switch (side)
        {
            case UP:
                return this.canPlaceOn(worldIn.getBlockState(pos.up()).getBlock());

            case NORTH:
            case SOUTH:
            case EAST:
            case WEST:
                return this.canPlaceOn(worldIn.getBlockState(pos.offset(side.getOpposite())).getBlock());

            default:
                return false;
        }
    }

    private boolean canPlaceOn(Block blockIn)
    {
        return blockIn.isFullCube() && blockIn.blockMaterial.blocksMovement();
    }

    private boolean recheckGrownSides(World worldIn, BlockPos pos, IBlockState state)
    {
        IBlockState blockState = state;

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            PropertyBool property = getPropertyFor(facing);

            if (state.getValue(property) && !this.canPlaceOn(worldIn.getBlockState(pos.offset(facing)).getBlock()))
            {
                IBlockState aboveState = worldIn.getBlockState(pos.up());

                if (aboveState.getBlock() != this || !aboveState.getValue(property))
                {
                    state = state.withProperty(property, false);
                }
            }
        }

        if (getNumGrownFaces(state) == 0)
        {
            return false;
        }

        if (blockState != state)
        {
            worldIn.setBlockState(pos, state, 2);
        }

        return true;
    }

    @Override
    public int getBlockColor()
    {
        return ColorizerFoliage.getFoliageColorBasic();
    }

    @Override
    public int getRenderColor(IBlockState state)
    {
        return ColorizerFoliage.getFoliageColorBasic();
    }

    @Override
    public int colorMultiplier(IBlockAccess worldIn, BlockPos pos, int renderPass)
    {
        return worldIn.getBiomeGenForCoords(pos).getFoliageColorAtPos(pos);
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (!worldIn.isRemote && !this.recheckGrownSides(worldIn, pos, state))
        {
            this.dropBlockAsItem(worldIn, pos, state, 0);
            worldIn.setBlockToAir(pos);
        }
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (!worldIn.isRemote)
        {
            if (worldIn.rand.nextInt(4) == 0)
            {
                int searchRadius = 4;
                int nearbyVineAllowance = 5;
                boolean isCrowded = false;
                label189:

                for (int index = -searchRadius; index <= searchRadius; index++)
                {
                    for (int offsetZ = -searchRadius; offsetZ <= searchRadius; offsetZ++)
                    {
                        for (int offsetY = -1; offsetY <= 1; offsetY++)
                        {
                            if (worldIn.getBlockState(pos.add(index, offsetY, offsetZ)).getBlock() == this)
                            {
                                if (--nearbyVineAllowance <= 0)
                                {
                                    isCrowded = true;
                                    break label189;
                                }
                            }
                        }
                    }
                }

                EnumFacing facing = EnumFacing.random(rand);
                BlockPos blockPos = pos.up();

                if (facing == EnumFacing.UP && pos.getY() < 255 && worldIn.isAirBlock(blockPos))
                {
                    if (!isCrowded)
                    {
                        IBlockState blockState = state;

                        for (EnumFacing upwardSideFacing : EnumFacing.Plane.HORIZONTAL)
                        {
                            if (rand.nextBoolean() || !this.canPlaceOn(worldIn.getBlockState(blockPos.offset(upwardSideFacing)).getBlock()))
                            {
                                blockState = blockState.withProperty(getPropertyFor(upwardSideFacing), false);
                            }
                        }

                        if (blockState.getValue(NORTH)
                                || blockState.getValue(EAST)
                                || blockState.getValue(SOUTH)
                                || blockState.getValue(WEST))
                        {
                            worldIn.setBlockState(blockPos, blockState, 2);
                        }
                    }
                }
                else if (!facing.getAxis().isHorizontal() || state.getValue(getPropertyFor(facing)))
                {
                    if (pos.getY() > 1)
                    {
                        BlockPos belowPos = pos.down();
                        IBlockState belowState = worldIn.getBlockState(belowPos);
                        Block belowBlock = belowState.getBlock();

                        if (belowBlock.blockMaterial == Material.air)
                        {
                            IBlockState belowGrowthState = state;

                            for (EnumFacing downwardSideFacing : EnumFacing.Plane.HORIZONTAL)
                            {
                                if (rand.nextBoolean())
                                {
                                    belowGrowthState = belowGrowthState.withProperty(getPropertyFor(downwardSideFacing), false);
                                }
                            }

                            if (belowGrowthState.getValue(NORTH)
                                    || belowGrowthState.getValue(EAST)
                                    || belowGrowthState.getValue(SOUTH)
                                    || belowGrowthState.getValue(WEST))
                            {
                                worldIn.setBlockState(belowPos, belowGrowthState, 2);
                            }
                        }
                        else if (belowBlock == this)
                        {
                            IBlockState mergedBelowState = belowState;

                            for (EnumFacing mergeSideFacing : EnumFacing.Plane.HORIZONTAL)
                            {
                                PropertyBool property = getPropertyFor(mergeSideFacing);

                                if (rand.nextBoolean() && state.getValue(property))
                                {
                                    mergedBelowState = mergedBelowState.withProperty(property, true);
                                }
                            }

                            if (mergedBelowState.getValue(NORTH)
                                    || mergedBelowState.getValue(EAST)
                                    || mergedBelowState.getValue(SOUTH)
                                    || mergedBelowState.getValue(WEST))
                            {
                                worldIn.setBlockState(belowPos, mergedBelowState, 2);
                            }
                        }
                    }
                }
                else if (!isCrowded)
                {
                    BlockPos targetPos = pos.offset(facing);
                    Block block = worldIn.getBlockState(targetPos).getBlock();

                    if (block.blockMaterial == Material.air)
                    {
                        EnumFacing clockwiseFacing = facing.rotateY();
                        EnumFacing counterClockwiseFacing = facing.rotateYCCW();
                        boolean value = state.getValue(getPropertyFor(clockwiseFacing));
                        boolean hasCounterClockwiseFace = state.getValue(getPropertyFor(counterClockwiseFacing));
                        BlockPos clockwisePos = targetPos.offset(clockwiseFacing);
                        BlockPos counterClockwisePos = targetPos.offset(counterClockwiseFacing);

                        if (value && this.canPlaceOn(worldIn.getBlockState(clockwisePos).getBlock()))
                        {
                            worldIn.setBlockState(targetPos, this.getDefaultState().withProperty(getPropertyFor(clockwiseFacing), true), 2);
                        }
                        else if (hasCounterClockwiseFace && this.canPlaceOn(worldIn.getBlockState(counterClockwisePos).getBlock()))
                        {
                            worldIn.setBlockState(targetPos, this.getDefaultState().withProperty(getPropertyFor(counterClockwiseFacing), true), 2);
                        }
                        else if (value
                                 && worldIn.isAirBlock(clockwisePos)
                                 && this.canPlaceOn(worldIn.getBlockState(pos.offset(clockwiseFacing)).getBlock()))
                        {
                            worldIn.setBlockState(clockwisePos, this.getDefaultState().withProperty(getPropertyFor(facing.getOpposite()), true), 2);
                        }
                        else if (hasCounterClockwiseFace
                                 && worldIn.isAirBlock(counterClockwisePos)
                                 && this.canPlaceOn(worldIn.getBlockState(pos.offset(counterClockwiseFacing)).getBlock()))
                        {
                            worldIn.setBlockState(counterClockwisePos, this.getDefaultState().withProperty(getPropertyFor(facing.getOpposite()), true), 2);
                        }
                        else if (this.canPlaceOn(worldIn.getBlockState(targetPos.up()).getBlock()))
                        {
                            worldIn.setBlockState(targetPos, this.getDefaultState(), 2);
                        }
                    }
                    else if (block.blockMaterial.isOpaque() && block.isFullCube())
                    {
                        worldIn.setBlockState(pos, state.withProperty(getPropertyFor(facing), true), 2);
                    }
                }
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
        IBlockState blockState = this.getDefaultState()
                                  .withProperty(UP, false)
                                  .withProperty(NORTH, false)
                                  .withProperty(EAST, false)
                                  .withProperty(SOUTH, false)
                                  .withProperty(WEST, false);
        return facing.getAxis().isHorizontal() ? blockState.withProperty(getPropertyFor(facing.getOpposite()), true) : blockState;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune)
    {
        return null;
    }

    @Override
    public int quantityDropped(Random random)
    {
        return 0;
    }

    @Override
    public void harvestBlock(World worldIn, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity te)
    {
        if (!worldIn.isRemote && player.getCurrentEquippedItem() != null && player.getCurrentEquippedItem().getItem() == Items.shears)
        {
            player.triggerAchievement(StatList.mineBlockStatArray[Block.getIdFromBlock(this)]);
            spawnAsEntity(worldIn, pos, new ItemStack(Blocks.vine, 1, 0));
        }
        else
        {
            super.harvestBlock(worldIn, player, pos, state, te);
        }
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return EnumWorldBlockLayer.CUTOUT;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState()
               .withProperty(SOUTH, (meta & 1) > 0)
               .withProperty(WEST, (meta & 2) > 0)
               .withProperty(NORTH, (meta & 4) > 0)
               .withProperty(EAST, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta = 0;

        if (state.getValue(SOUTH))
        {
            meta |= 1;
        }

        if (state.getValue(WEST))
        {
            meta |= 2;
        }

        if (state.getValue(NORTH))
        {
            meta |= 4;
        }

        if (state.getValue(EAST))
        {
            meta |= 8;
        }

        return meta;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, UP, NORTH, EAST, SOUTH, WEST);
    }

    public static PropertyBool getPropertyFor(EnumFacing side)
    {
        switch (side)
        {
            case UP:
                return UP;

            case NORTH:
                return NORTH;

            case SOUTH:
                return SOUTH;

            case EAST:
                return EAST;

            case WEST:
                return WEST;

            default:
                throw new IllegalArgumentException(side + " is an invalid choice");
        }
    }

    public static int getNumGrownFaces(IBlockState state)
    {
        int grownFaceCount = 0;

        for (PropertyBool propertyBool : ALL_FACES)
        {
            if (state.getValue(propertyBool))
            {
                grownFaceCount++;
            }
        }

        return grownFaceCount;
    }
}
