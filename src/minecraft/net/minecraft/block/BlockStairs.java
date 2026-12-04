package net.minecraft.block;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockStairs extends Block
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public static final PropertyEnum<BlockStairs.EnumHalf> HALF = PropertyEnum.create("half", BlockStairs.EnumHalf.class);
    public static final PropertyEnum<BlockStairs.EnumShape> SHAPE = PropertyEnum.create("shape", BlockStairs.EnumShape.class);

    /**
     * For each stair orientation (horizontal facing index, plus 4 for upside-down stairs), the indices of the two block
     * octants the stairs leave empty, which ray tracing skips.
     */
    private static final int[][] emptyOctantsByOrientation = new int[][] {{4, 5}, {5, 7}, {6, 7}, {4, 6}, {0, 1}, {1, 3}, {2, 3}, {0, 2}};
    private final Block modelBlock;
    private final IBlockState modelState;
    private boolean hasRaytraced;
    private int rayTracePass;

    protected BlockStairs(IBlockState modelState)
    {
        super(modelState.getBlock().blockMaterial);
        this.setDefaultState(
            this.blockState
            .getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(HALF, BlockStairs.EnumHalf.BOTTOM)
            .withProperty(SHAPE, BlockStairs.EnumShape.STRAIGHT)
        );
        this.modelBlock = modelState.getBlock();
        this.modelState = modelState;
        this.setHardness(this.modelBlock.blockHardness);
        this.setResistance(this.modelBlock.blockResistance / 3.0F);
        this.setStepSound(this.modelBlock.stepSound);
        this.setLightOpacity(255);
        this.setCreativeTab(CreativeTabs.tabBlock);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        if (this.hasRaytraced)
        {
            this.setBlockBounds(
                0.5F * (this.rayTracePass % 2),
                0.5F * (this.rayTracePass / 4 % 2),
                0.5F * (this.rayTracePass / 2 % 2),
                0.5F + 0.5F * (this.rayTracePass % 2),
                0.5F + 0.5F * (this.rayTracePass / 4 % 2),
                0.5F + 0.5F * (this.rayTracePass / 2 % 2)
            );
        }
        else
        {
            this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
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

    public void setBaseCollisionBounds(IBlockAccess worldIn, BlockPos pos)
    {
        if (worldIn.getBlockState(pos).getValue(HALF) == BlockStairs.EnumHalf.TOP)
        {
            this.setBlockBounds(0.0F, 0.5F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
        else
        {
            this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
        }
    }

    public static boolean isBlockStairs(Block blockIn)
    {
        return blockIn instanceof BlockStairs;
    }

    public static boolean isSameStair(IBlockAccess worldIn, BlockPos pos, IBlockState state)
    {
        IBlockState blockState = worldIn.getBlockState(pos);
        Block block = blockState.getBlock();
        return isBlockStairs(block)
               && blockState.getValue(HALF) == state.getValue(HALF)
               && blockState.getValue(FACING) == state.getValue(FACING);
    }

    /**
     * Returns 0 for no outer corner, 1 for an outer-right corner or 2 for an outer-left corner, based on a
     * perpendicular stair on the raised side.
     */
    public int getOuterShape(IBlockAccess blockAccess, BlockPos pos)
    {
        IBlockState blockState = blockAccess.getBlockState(pos);
        EnumFacing value = blockState.getValue(FACING);
        BlockStairs.EnumHalf blockstairs$enumhalf = blockState.getValue(HALF);
        boolean isTopHalf = blockstairs$enumhalf == BlockStairs.EnumHalf.TOP;

        if (value == EnumFacing.EAST)
        {
            IBlockState eastState = blockAccess.getBlockState(pos.east());
            Block block = eastState.getBlock();

            if (isBlockStairs(block) && blockstairs$enumhalf == eastState.getValue(HALF))
            {
                EnumFacing eastFacing = eastState.getValue(FACING);

                if (eastFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }

                if (eastFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }
            }
        }
        else if (value == EnumFacing.WEST)
        {
            IBlockState westState = blockAccess.getBlockState(pos.west());
            Block westBlock = westState.getBlock();

            if (isBlockStairs(westBlock) && blockstairs$enumhalf == westState.getValue(HALF))
            {
                EnumFacing westFacing = westState.getValue(FACING);

                if (westFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }

                if (westFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }
            }
        }
        else if (value == EnumFacing.SOUTH)
        {
            IBlockState southState = blockAccess.getBlockState(pos.south());
            Block southBlock = southState.getBlock();

            if (isBlockStairs(southBlock) && blockstairs$enumhalf == southState.getValue(HALF))
            {
                EnumFacing southFacing = southState.getValue(FACING);

                if (southFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }

                if (southFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }
            }
        }
        else if (value == EnumFacing.NORTH)
        {
            IBlockState northState = blockAccess.getBlockState(pos.north());
            Block northBlock = northState.getBlock();

            if (isBlockStairs(northBlock) && blockstairs$enumhalf == northState.getValue(HALF))
            {
                EnumFacing northFacing = northState.getValue(FACING);

                if (northFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }

                if (northFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }
            }
        }

        return 0;
    }

    /**
     * Returns 0 for no inner corner, 1 for an inner-right corner or 2 for an inner-left corner, based on a
     * perpendicular stair on the lower side.
     */
    public int getInnerShape(IBlockAccess blockAccess, BlockPos pos)
    {
        IBlockState blockState = blockAccess.getBlockState(pos);
        EnumFacing value = blockState.getValue(FACING);
        BlockStairs.EnumHalf blockstairs$enumhalf = blockState.getValue(HALF);
        boolean isTopHalf = blockstairs$enumhalf == BlockStairs.EnumHalf.TOP;

        if (value == EnumFacing.EAST)
        {
            IBlockState westState = blockAccess.getBlockState(pos.west());
            Block block = westState.getBlock();

            if (isBlockStairs(block) && blockstairs$enumhalf == westState.getValue(HALF))
            {
                EnumFacing westFacing = westState.getValue(FACING);

                if (westFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }

                if (westFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }
            }
        }
        else if (value == EnumFacing.WEST)
        {
            IBlockState eastState = blockAccess.getBlockState(pos.east());
            Block eastBlock = eastState.getBlock();

            if (isBlockStairs(eastBlock) && blockstairs$enumhalf == eastState.getValue(HALF))
            {
                EnumFacing eastFacing = eastState.getValue(FACING);

                if (eastFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }

                if (eastFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }
            }
        }
        else if (value == EnumFacing.SOUTH)
        {
            IBlockState northState = blockAccess.getBlockState(pos.north());
            Block northBlock = northState.getBlock();

            if (isBlockStairs(northBlock) && blockstairs$enumhalf == northState.getValue(HALF))
            {
                EnumFacing northFacing = northState.getValue(FACING);

                if (northFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }

                if (northFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }
            }
        }
        else if (value == EnumFacing.NORTH)
        {
            IBlockState southState = blockAccess.getBlockState(pos.south());
            Block southBlock = southState.getBlock();

            if (isBlockStairs(southBlock) && blockstairs$enumhalf == southState.getValue(HALF))
            {
                EnumFacing southFacing = southState.getValue(FACING);

                if (southFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    return isTopHalf ? 1 : 2;
                }

                if (southFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    return isTopHalf ? 2 : 1;
                }
            }
        }

        return 0;
    }

    /**
     * Sets the block bounds to the raised step of the stairs, trimmed to a quarter for an outer corner, and returns
     * true if the step was not trimmed.
     */
    public boolean setStepBounds(IBlockAccess blockAccess, BlockPos pos)
    {
        IBlockState blockState = blockAccess.getBlockState(pos);
        EnumFacing value = blockState.getValue(FACING);
        BlockStairs.EnumHalf blockstairs$enumhalf = blockState.getValue(HALF);
        boolean isTopHalf = blockstairs$enumhalf == BlockStairs.EnumHalf.TOP;
        float minY = 0.5F;
        float maxY = 1.0F;

        if (isTopHalf)
        {
            minY = 0.0F;
            maxY = 0.5F;
        }

        float minX = 0.0F;
        float maxX = 1.0F;
        float minZ = 0.0F;
        float maxZ = 0.5F;
        boolean isFullStep = true;

        if (value == EnumFacing.EAST)
        {
            minX = 0.5F;
            maxZ = 1.0F;
            IBlockState eastState = blockAccess.getBlockState(pos.east());
            Block block = eastState.getBlock();

            if (isBlockStairs(block) && blockstairs$enumhalf == eastState.getValue(HALF))
            {
                EnumFacing eastFacing = eastState.getValue(FACING);

                if (eastFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    maxZ = 0.5F;
                    isFullStep = false;
                }
                else if (eastFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    minZ = 0.5F;
                    isFullStep = false;
                }
            }
        }
        else if (value == EnumFacing.WEST)
        {
            maxX = 0.5F;
            maxZ = 1.0F;
            IBlockState westState = blockAccess.getBlockState(pos.west());
            Block westBlock = westState.getBlock();

            if (isBlockStairs(westBlock) && blockstairs$enumhalf == westState.getValue(HALF))
            {
                EnumFacing westFacing = westState.getValue(FACING);

                if (westFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    maxZ = 0.5F;
                    isFullStep = false;
                }
                else if (westFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    minZ = 0.5F;
                    isFullStep = false;
                }
            }
        }
        else if (value == EnumFacing.SOUTH)
        {
            minZ = 0.5F;
            maxZ = 1.0F;
            IBlockState southState = blockAccess.getBlockState(pos.south());
            Block southBlock = southState.getBlock();

            if (isBlockStairs(southBlock) && blockstairs$enumhalf == southState.getValue(HALF))
            {
                EnumFacing southFacing = southState.getValue(FACING);

                if (southFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    maxX = 0.5F;
                    isFullStep = false;
                }
                else if (southFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    minX = 0.5F;
                    isFullStep = false;
                }
            }
        }
        else if (value == EnumFacing.NORTH)
        {
            IBlockState northState = blockAccess.getBlockState(pos.north());
            Block northBlock = northState.getBlock();

            if (isBlockStairs(northBlock) && blockstairs$enumhalf == northState.getValue(HALF))
            {
                EnumFacing northFacing = northState.getValue(FACING);

                if (northFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    maxX = 0.5F;
                    isFullStep = false;
                }
                else if (northFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    minX = 0.5F;
                    isFullStep = false;
                }
            }
        }

        this.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
        return isFullStep;
    }

    /**
     * Sets the block bounds to the extra quarter step of an inner-corner stair and returns true if a perpendicular
     * stair on the lower side makes this an inner corner.
     */
    public boolean setInnerCornerBounds(IBlockAccess blockAccess, BlockPos pos)
    {
        IBlockState blockState = blockAccess.getBlockState(pos);
        EnumFacing value = blockState.getValue(FACING);
        BlockStairs.EnumHalf blockstairs$enumhalf = blockState.getValue(HALF);
        boolean isTopHalf = blockstairs$enumhalf == BlockStairs.EnumHalf.TOP;
        float minY = 0.5F;
        float maxY = 1.0F;

        if (isTopHalf)
        {
            minY = 0.0F;
            maxY = 0.5F;
        }

        float minX = 0.0F;
        float maxX = 0.5F;
        float minZ = 0.5F;
        float maxZ = 1.0F;
        boolean hasInnerCorner = false;

        if (value == EnumFacing.EAST)
        {
            IBlockState westState = blockAccess.getBlockState(pos.west());
            Block block = westState.getBlock();

            if (isBlockStairs(block) && blockstairs$enumhalf == westState.getValue(HALF))
            {
                EnumFacing westFacing = westState.getValue(FACING);

                if (westFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    minZ = 0.0F;
                    maxZ = 0.5F;
                    hasInnerCorner = true;
                }
                else if (westFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    minZ = 0.5F;
                    maxZ = 1.0F;
                    hasInnerCorner = true;
                }
            }
        }
        else if (value == EnumFacing.WEST)
        {
            IBlockState eastState = blockAccess.getBlockState(pos.east());
            Block eastBlock = eastState.getBlock();

            if (isBlockStairs(eastBlock) && blockstairs$enumhalf == eastState.getValue(HALF))
            {
                minX = 0.5F;
                maxX = 1.0F;
                EnumFacing eastFacing = eastState.getValue(FACING);

                if (eastFacing == EnumFacing.NORTH && !isSameStair(blockAccess, pos.north(), blockState))
                {
                    minZ = 0.0F;
                    maxZ = 0.5F;
                    hasInnerCorner = true;
                }
                else if (eastFacing == EnumFacing.SOUTH && !isSameStair(blockAccess, pos.south(), blockState))
                {
                    minZ = 0.5F;
                    maxZ = 1.0F;
                    hasInnerCorner = true;
                }
            }
        }
        else if (value == EnumFacing.SOUTH)
        {
            IBlockState northState = blockAccess.getBlockState(pos.north());
            Block northBlock = northState.getBlock();

            if (isBlockStairs(northBlock) && blockstairs$enumhalf == northState.getValue(HALF))
            {
                minZ = 0.0F;
                maxZ = 0.5F;
                EnumFacing northFacing = northState.getValue(FACING);

                if (northFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    hasInnerCorner = true;
                }
                else if (northFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    minX = 0.5F;
                    maxX = 1.0F;
                    hasInnerCorner = true;
                }
            }
        }
        else if (value == EnumFacing.NORTH)
        {
            IBlockState southState = blockAccess.getBlockState(pos.south());
            Block southBlock = southState.getBlock();

            if (isBlockStairs(southBlock) && blockstairs$enumhalf == southState.getValue(HALF))
            {
                EnumFacing southFacing = southState.getValue(FACING);

                if (southFacing == EnumFacing.WEST && !isSameStair(blockAccess, pos.west(), blockState))
                {
                    hasInnerCorner = true;
                }
                else if (southFacing == EnumFacing.EAST && !isSameStair(blockAccess, pos.east(), blockState))
                {
                    minX = 0.5F;
                    maxX = 1.0F;
                    hasInnerCorner = true;
                }
            }
        }

        if (hasInnerCorner)
        {
            this.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
        }

        return hasInnerCorner;
    }

    @Override
    public void addCollisionBoxesToList(
        World worldIn, BlockPos pos, IBlockState state, AxisAlignedBB mask, List<AxisAlignedBB> list, Entity collidingEntity
    )
    {
        this.setBaseCollisionBounds(worldIn, pos);
        super.addCollisionBoxesToList(worldIn, pos, state, mask, list, collidingEntity);
        boolean isFullStep = this.setStepBounds(worldIn, pos);
        super.addCollisionBoxesToList(worldIn, pos, state, mask, list, collidingEntity);

        if (isFullStep && this.setInnerCornerBounds(worldIn, pos))
        {
            super.addCollisionBoxesToList(worldIn, pos, state, mask, list, collidingEntity);
        }

        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        this.modelBlock.randomDisplayTick(worldIn, pos, state, rand);
    }

    @Override
    public void onBlockClicked(World worldIn, BlockPos pos, EntityPlayer playerIn)
    {
        this.modelBlock.onBlockClicked(worldIn, pos, playerIn);
    }

    @Override
    public void onBlockDestroyedByPlayer(World worldIn, BlockPos pos, IBlockState state)
    {
        this.modelBlock.onBlockDestroyedByPlayer(worldIn, pos, state);
    }

    @Override
    public int getMixedBrightnessForBlock(IBlockAccess worldIn, BlockPos pos)
    {
        return this.modelBlock.getMixedBrightnessForBlock(worldIn, pos);
    }

    @Override
    public float getExplosionResistance(Entity exploder)
    {
        return this.modelBlock.getExplosionResistance(exploder);
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return this.modelBlock.getBlockLayer();
    }

    @Override
    public int tickRate(World worldIn)
    {
        return this.modelBlock.tickRate(worldIn);
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(World worldIn, BlockPos pos)
    {
        return this.modelBlock.getSelectedBoundingBox(worldIn, pos);
    }

    @Override
    public Vec3 modifyAcceleration(World worldIn, BlockPos pos, Entity entityIn, Vec3 motion)
    {
        return this.modelBlock.modifyAcceleration(worldIn, pos, entityIn, motion);
    }

    @Override
    public boolean isCollidable()
    {
        return this.modelBlock.isCollidable();
    }

    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid)
    {
        return this.modelBlock.canCollideCheck(state, hitIfLiquid);
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        return this.modelBlock.canPlaceBlockAt(worldIn, pos);
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        this.onNeighborBlockChange(worldIn, pos, this.modelState, Blocks.air);
        this.modelBlock.onBlockAdded(worldIn, pos, this.modelState);
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state)
    {
        this.modelBlock.breakBlock(worldIn, pos, this.modelState);
    }

    @Override
    public void onEntityCollidedWithBlock(World worldIn, BlockPos pos, Entity entityIn)
    {
        this.modelBlock.onEntityCollidedWithBlock(worldIn, pos, entityIn);
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        this.modelBlock.updateTick(worldIn, pos, state, rand);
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
        return this.modelBlock.onBlockActivated(worldIn, pos, this.modelState, playerIn, EnumFacing.DOWN, 0.0F, 0.0F, 0.0F);
    }

    @Override
    public void onBlockDestroyedByExplosion(World worldIn, BlockPos pos, Explosion explosionIn)
    {
        this.modelBlock.onBlockDestroyedByExplosion(worldIn, pos, explosionIn);
    }

    @Override
    public MapColor getMapColor(IBlockState state)
    {
        return this.modelBlock.getMapColor(this.modelState);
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
        IBlockState blockState = super.onBlockPlaced(worldIn, pos, facing, hitX, hitY, hitZ, meta, placer);
        blockState = blockState.withProperty(FACING, placer.getHorizontalFacing()).withProperty(SHAPE, BlockStairs.EnumShape.STRAIGHT);
        return facing != EnumFacing.DOWN && (facing == EnumFacing.UP || !(hitY > 0.5))
               ? blockState.withProperty(HALF, BlockStairs.EnumHalf.BOTTOM)
               : blockState.withProperty(HALF, BlockStairs.EnumHalf.TOP);
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World worldIn, BlockPos pos, Vec3 start, Vec3 end)
    {
        MovingObjectPosition[] movingObjectPositions = new MovingObjectPosition[8];
        IBlockState blockState = worldIn.getBlockState(pos);
        int horizontalIndex = blockState.getValue(FACING).getHorizontalIndex();
        boolean isTopHalf = blockState.getValue(HALF) == BlockStairs.EnumHalf.TOP;
        int[] ints = emptyOctantsByOrientation[horizontalIndex + (isTopHalf ? 4 : 0)];
        this.hasRaytraced = true;

        for (int index = 0; index < 8; index++)
        {
            this.rayTracePass = index;

            if (Arrays.binarySearch(ints, index) < 0)
            {
                movingObjectPositions[index] = super.collisionRayTrace(worldIn, pos, start, end);
            }
        }

        for (int emptyOctant : ints)
        {
            movingObjectPositions[emptyOctant] = null;
        }

        MovingObjectPosition movingObjectPosition = null;
        double maxDistanceSqToEnd = 0.0;

        for (MovingObjectPosition octantHit : movingObjectPositions)
        {
            if (octantHit != null)
            {
                double distanceSqToEnd = octantHit.hitVec.squareDistanceTo(end);

                if (distanceSqToEnd > maxDistanceSqToEnd)
                {
                    movingObjectPosition = octantHit;
                    maxDistanceSqToEnd = distanceSqToEnd;
                }
            }
        }

        return movingObjectPosition;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        IBlockState blockState = this.getDefaultState()
                                  .withProperty(HALF, (meta & 4) > 0 ? BlockStairs.EnumHalf.TOP : BlockStairs.EnumHalf.BOTTOM);
        return blockState.withProperty(FACING, EnumFacing.getFront(5 - (meta & 3)));
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta = 0;

        if (state.getValue(HALF) == BlockStairs.EnumHalf.TOP)
        {
            meta |= 4;
        }

        return meta | 5 - state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos)
    {
        if (this.setStepBounds(worldIn, pos))
        {
            switch (this.getInnerShape(worldIn, pos))
            {
                case 0:
                    state = state.withProperty(SHAPE, BlockStairs.EnumShape.STRAIGHT);
                    break;

                case 1:
                    state = state.withProperty(SHAPE, BlockStairs.EnumShape.INNER_RIGHT);
                    break;

                case 2:
                    state = state.withProperty(SHAPE, BlockStairs.EnumShape.INNER_LEFT);
            }
        }
        else
        {
            switch (this.getOuterShape(worldIn, pos))
            {
                case 0:
                    state = state.withProperty(SHAPE, BlockStairs.EnumShape.STRAIGHT);
                    break;

                case 1:
                    state = state.withProperty(SHAPE, BlockStairs.EnumShape.OUTER_RIGHT);
                    break;

                case 2:
                    state = state.withProperty(SHAPE, BlockStairs.EnumShape.OUTER_LEFT);
            }
        }

        return state;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, FACING, HALF, SHAPE);
    }

    public enum EnumHalf implements IStringSerializable
    {
        TOP("top"),
        BOTTOM("bottom");

        private final String name;

        EnumHalf(String name)
        {
            this.name = name;
        }

        @Override
        public String toString()
        {
            return this.name;
        }

        @Override
        public String getName()
        {
            return this.name;
        }
    }

    public enum EnumShape implements IStringSerializable
    {
        STRAIGHT("straight"),
        INNER_LEFT("inner_left"),
        INNER_RIGHT("inner_right"),
        OUTER_LEFT("outer_left"),
        OUTER_RIGHT("outer_right");

        private final String name;

        EnumShape(String name)
        {
            this.name = name;
        }

        @Override
        public String toString()
        {
            return this.name;
        }

        @Override
        public String getName()
        {
            return this.name;
        }
    }
}
