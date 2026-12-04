package net.minecraft.block;

import com.google.common.cache.LoadingCache;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.BlockWorldState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockPortal extends BlockBreakable
{
    public static final PropertyEnum<EnumFacing.Axis> AXIS = PropertyEnum.create(
            "axis", EnumFacing.Axis.class, EnumFacing.Axis.X, EnumFacing.Axis.Z
        );

    public BlockPortal()
    {
        super(Material.portal, false);
        this.setDefaultState(this.blockState.getBaseState().withProperty(AXIS, EnumFacing.Axis.X));
        this.setTickRandomly(true);
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        super.updateTick(worldIn, pos, state, rand);

        if (worldIn.provider.isSurfaceWorld()
                && worldIn.getGameRules().getBoolean("doMobSpawning")
                && rand.nextInt(2000) < worldIn.getDifficulty().getDifficultyId())
        {
            int y = pos.getY();
            BlockPos blockPos = pos;

            while (!World.doesBlockHaveSolidTopSurface(worldIn, blockPos) && blockPos.getY() > 0)
            {
                blockPos = blockPos.down();
            }

            if (y > 0 && !worldIn.getBlockState(blockPos.up()).getBlock().isNormalCube())
            {
                Entity entity = ItemMonsterPlacer.spawnCreature(
                                    worldIn, 57, blockPos.getX() + 0.5, blockPos.getY() + 1.1, blockPos.getZ() + 0.5
                                );

                if (entity != null)
                {
                    entity.timeUntilPortal = entity.getPortalCooldown();
                }
            }
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        return null;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        EnumFacing.Axis enumfacing$axis = worldIn.getBlockState(pos).getValue(AXIS);
        float halfWidthX = 0.125F;
        float halfWidthZ = 0.125F;

        if (enumfacing$axis == EnumFacing.Axis.X)
        {
            halfWidthX = 0.5F;
        }

        if (enumfacing$axis == EnumFacing.Axis.Z)
        {
            halfWidthZ = 0.5F;
        }

        this.setBlockBounds(0.5F - halfWidthX, 0.0F, 0.5F - halfWidthZ, 0.5F + halfWidthX, 1.0F, 0.5F + halfWidthZ);
    }

    public static int getMetaForAxis(EnumFacing.Axis axis)
    {
        if (axis == EnumFacing.Axis.X)
        {
            return 1;
        }
        else
        {
            return axis == EnumFacing.Axis.Z ? 2 : 0;
        }
    }

    @Override
    public boolean isFullCube()
    {
        return false;
    }

    public boolean trySpawnPortal(World worldIn, BlockPos blockPos)
    {
        BlockPortal.Size blockportal$size = new BlockPortal.Size(worldIn, blockPos, EnumFacing.Axis.X);

        if (blockportal$size.isValid() && blockportal$size.portalBlockCount == 0)
        {
            blockportal$size.placePortalBlocks();
            return true;
        }
        else
        {
            BlockPortal.Size blockportal$size1 = new BlockPortal.Size(worldIn, blockPos, EnumFacing.Axis.Z);

            if (blockportal$size1.isValid() && blockportal$size1.portalBlockCount == 0)
            {
                blockportal$size1.placePortalBlocks();
                return true;
            }
            else
            {
                return false;
            }
        }
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        EnumFacing.Axis enumfacing$axis = state.getValue(AXIS);

        if (enumfacing$axis == EnumFacing.Axis.X)
        {
            BlockPortal.Size blockportal$size = new BlockPortal.Size(worldIn, pos, EnumFacing.Axis.X);

            if (!blockportal$size.isValid() || blockportal$size.portalBlockCount < blockportal$size.width * blockportal$size.height)
            {
                worldIn.setBlockState(pos, Blocks.air.getDefaultState());
            }
        }
        else if (enumfacing$axis == EnumFacing.Axis.Z)
        {
            BlockPortal.Size blockportal$size1 = new BlockPortal.Size(worldIn, pos, EnumFacing.Axis.Z);

            if (!blockportal$size1.isValid() || blockportal$size1.portalBlockCount < blockportal$size1.width * blockportal$size1.height)
            {
                worldIn.setBlockState(pos, Blocks.air.getDefaultState());
            }
        }
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        EnumFacing.Axis enumfacing$axis = null;
        IBlockState blockState = worldIn.getBlockState(pos);

        if (worldIn.getBlockState(pos).getBlock() == this)
        {
            enumfacing$axis = blockState.getValue(AXIS);

            if (enumfacing$axis == null)
            {
                return false;
            }

            if (enumfacing$axis == EnumFacing.Axis.Z && side != EnumFacing.EAST && side != EnumFacing.WEST)
            {
                return false;
            }

            if (enumfacing$axis == EnumFacing.Axis.X && side != EnumFacing.SOUTH && side != EnumFacing.NORTH)
            {
                return false;
            }
        }

        boolean hasPortalWest = worldIn.getBlockState(pos.west()).getBlock() == this
                       && worldIn.getBlockState(pos.west(2)).getBlock() != this;
        boolean hasPortalEast = worldIn.getBlockState(pos.east()).getBlock() == this
                        && worldIn.getBlockState(pos.east(2)).getBlock() != this;
        boolean hasPortalNorth = worldIn.getBlockState(pos.north()).getBlock() == this
                        && worldIn.getBlockState(pos.north(2)).getBlock() != this;
        boolean hasPortalSouth = worldIn.getBlockState(pos.south()).getBlock() == this
                        && worldIn.getBlockState(pos.south(2)).getBlock() != this;
        boolean rendersEastWestFaces = hasPortalWest || hasPortalEast || enumfacing$axis == EnumFacing.Axis.X;
        boolean rendersNorthSouthFaces = hasPortalNorth || hasPortalSouth || enumfacing$axis == EnumFacing.Axis.Z;

        if (rendersEastWestFaces && side == EnumFacing.WEST)
        {
            return true;
        }
        else if (rendersEastWestFaces && side == EnumFacing.EAST)
        {
            return true;
        }
        else
        {
            return rendersNorthSouthFaces && side == EnumFacing.NORTH ? true : rendersNorthSouthFaces && side == EnumFacing.SOUTH;
        }
    }

    @Override
    public int quantityDropped(Random random)
    {
        return 0;
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return EnumWorldBlockLayer.TRANSLUCENT;
    }

    @Override
    public void onEntityCollidedWithBlock(World worldIn, BlockPos pos, IBlockState state, Entity entityIn)
    {
        if (entityIn.ridingEntity == null && entityIn.riddenByEntity == null)
        {
            entityIn.setPortal(pos);
        }
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (rand.nextInt(100) == 0)
        {
            worldIn.playSound(
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                "portal.portal",
                0.5F,
                rand.nextFloat() * 0.4F + 0.8F,
                false
            );
        }

        for (int index = 0; index < 4; index++)
        {
            double xCoord = pos.getX() + rand.nextFloat();
            double yCoord = pos.getY() + rand.nextFloat();
            double zCoord = pos.getZ() + rand.nextFloat();
            double xOffset = (rand.nextFloat() - 0.5) * 0.5;
            double yOffset = (rand.nextFloat() - 0.5) * 0.5;
            double zOffset = (rand.nextFloat() - 0.5) * 0.5;
            int directionSign = rand.nextInt(2) * 2 - 1;

            if (worldIn.getBlockState(pos.west()).getBlock() != this
                    && worldIn.getBlockState(pos.east()).getBlock() != this)
            {
                xCoord = pos.getX() + 0.5 + 0.25 * directionSign;
                xOffset = rand.nextFloat() * 2.0F * directionSign;
            }
            else
            {
                zCoord = pos.getZ() + 0.5 + 0.25 * directionSign;
                zOffset = rand.nextFloat() * 2.0F * directionSign;
            }

            worldIn.spawnParticle(EnumParticleTypes.PORTAL, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset);
        }
    }

    @Override
    public Item getItem(World worldIn, BlockPos pos)
    {
        return null;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(AXIS, (meta & 3) == 2 ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return getMetaForAxis(state.getValue(AXIS));
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, AXIS);
    }

    public BlockPattern.PatternHelper createPatternHelper(World world, BlockPos blockPos)
    {
        EnumFacing.Axis enumfacing$axis = EnumFacing.Axis.Z;
        BlockPortal.Size blockportal$size = new BlockPortal.Size(world, blockPos, EnumFacing.Axis.X);
        LoadingCache<BlockPos, BlockWorldState> loadingCache = BlockPattern.createLoadingCache(world, true);

        if (!blockportal$size.isValid())
        {
            enumfacing$axis = EnumFacing.Axis.X;
            blockportal$size = new BlockPortal.Size(world, blockPos, EnumFacing.Axis.Z);
        }

        if (!blockportal$size.isValid())
        {
            return new BlockPattern.PatternHelper(blockPos, EnumFacing.NORTH, EnumFacing.UP, loadingCache, 1, 1, 1);
        }

        int[] ints = new int[EnumFacing.AxisDirection.values().length];
        EnumFacing facing = blockportal$size.rightDir.rotateYCCW();
        BlockPos topLeftPos = blockportal$size.bottomLeft.up(blockportal$size.getHeight() - 1);

        for (EnumFacing.AxisDirection enumfacing$axisdirection : EnumFacing.AxisDirection.values())
        {
            BlockPattern.PatternHelper blockpattern$patternhelper = new BlockPattern.PatternHelper(
                facing.getAxisDirection() == enumfacing$axisdirection
                ? topLeftPos
                : topLeftPos.offset(blockportal$size.rightDir, blockportal$size.getWidth() - 1),
                EnumFacing.getFacingFromAxis(enumfacing$axisdirection, enumfacing$axis),
                EnumFacing.UP,
                loadingCache,
                blockportal$size.getWidth(),
                blockportal$size.getHeight(),
                1
            );

            for (int index = 0; index < blockportal$size.getWidth(); index++)
            {
                for (int heightIndex = 0; heightIndex < blockportal$size.getHeight(); heightIndex++)
                {
                    BlockWorldState blockWorldState = blockpattern$patternhelper.translateOffset(index, heightIndex, 1);

                    if (blockWorldState.getBlockState() != null && blockWorldState.getBlockState().getBlock().getMaterial() != Material.air)
                    {
                        ints[enumfacing$axisdirection.ordinal()]++;
                    }
                }
            }
        }

        EnumFacing.AxisDirection enumfacing$axisdirection1 = EnumFacing.AxisDirection.POSITIVE;

        for (EnumFacing.AxisDirection enumfacing$axisdirection2 : EnumFacing.AxisDirection.values())
        {
            if (ints[enumfacing$axisdirection2.ordinal()] < ints[enumfacing$axisdirection1.ordinal()])
            {
                enumfacing$axisdirection1 = enumfacing$axisdirection2;
            }
        }

        return new BlockPattern.PatternHelper(
                   facing.getAxisDirection() == enumfacing$axisdirection1
                   ? topLeftPos
                   : topLeftPos.offset(blockportal$size.rightDir, blockportal$size.getWidth() - 1),
                   EnumFacing.getFacingFromAxis(enumfacing$axisdirection1, enumfacing$axis),
                   EnumFacing.UP,
                   loadingCache,
                   blockportal$size.getWidth(),
                   blockportal$size.getHeight(),
                   1
               );
    }

    public static class Size
    {
        private final World world;
        private final EnumFacing.Axis axis;
        private final EnumFacing rightDir;
        private final EnumFacing leftDir;
        private int portalBlockCount = 0;
        private BlockPos bottomLeft;
        private int height;
        private int width;

        public Size(World worldIn, BlockPos blockPos, EnumFacing.Axis axis)
        {
            this.world = worldIn;
            this.axis = axis;

            if (axis == EnumFacing.Axis.X)
            {
                this.leftDir = EnumFacing.EAST;
                this.rightDir = EnumFacing.WEST;
            }
            else
            {
                this.leftDir = EnumFacing.NORTH;
                this.rightDir = EnumFacing.SOUTH;
            }

            BlockPos startPos = blockPos;

            while (
                blockPos.getY() > startPos.getY() - 21
                && blockPos.getY() > 0
                && this.isEmptyBlock(worldIn.getBlockState(blockPos.down()).getBlock())
            )
            {
                blockPos = blockPos.down();
            }

            int distanceToLeftEdge = this.getDistanceUntilEdge(blockPos, this.leftDir) - 1;

            if (distanceToLeftEdge >= 0)
            {
                this.bottomLeft = blockPos.offset(this.leftDir, distanceToLeftEdge);
                this.width = this.getDistanceUntilEdge(this.bottomLeft, this.rightDir);

                if (this.width < 2 || this.width > 21)
                {
                    this.bottomLeft = null;
                    this.width = 0;
                }
            }

            if (this.bottomLeft != null)
            {
                this.height = this.calculatePortalHeight();
            }
        }

        protected int getDistanceUntilEdge(BlockPos pos, EnumFacing directionIn)
        {
            int distance;

            for (distance = 0; distance < 22; distance++)
            {
                BlockPos blockPos = pos.offset(directionIn, distance);

                if (!this.isEmptyBlock(this.world.getBlockState(blockPos).getBlock())
                        || this.world.getBlockState(blockPos.down()).getBlock() != Blocks.obsidian)
                {
                    break;
                }
            }

            Block block = this.world.getBlockState(pos.offset(directionIn, distance)).getBlock();
            return block == Blocks.obsidian ? distance : 0;
        }

        public int getHeight()
        {
            return this.height;
        }

        public int getWidth()
        {
            return this.width;
        }

        protected int calculatePortalHeight()
        {
            label56:

            for (this.height = 0; this.height < 21; this.height++)
            {
                for (int index = 0; index < this.width; index++)
                {
                    BlockPos blockPos = this.bottomLeft.offset(this.rightDir, index).up(this.height);
                    Block block = this.world.getBlockState(blockPos).getBlock();

                    if (!this.isEmptyBlock(block))
                    {
                        break label56;
                    }

                    if (block == Blocks.portal)
                    {
                        this.portalBlockCount++;
                    }

                    if (index == 0)
                    {
                        block = this.world.getBlockState(blockPos.offset(this.leftDir)).getBlock();

                        if (block != Blocks.obsidian)
                        {
                            break label56;
                        }
                    }
                    else if (index == this.width - 1)
                    {
                        block = this.world.getBlockState(blockPos.offset(this.rightDir)).getBlock();

                        if (block != Blocks.obsidian)
                        {
                            break label56;
                        }
                    }
                }
            }

            for (int topFrameOffset = 0; topFrameOffset < this.width; topFrameOffset++)
            {
                if (this.world.getBlockState(this.bottomLeft.offset(this.rightDir, topFrameOffset).up(this.height)).getBlock()
                        != Blocks.obsidian)
                {
                    this.height = 0;
                    break;
                }
            }

            if (this.height <= 21 && this.height >= 3)
            {
                return this.height;
            }

            this.bottomLeft = null;
            this.width = 0;
            this.height = 0;
            return 0;
        }

        protected boolean isEmptyBlock(Block blockIn)
        {
            return blockIn.blockMaterial == Material.air || blockIn == Blocks.fire || blockIn == Blocks.portal;
        }

        public boolean isValid()
        {
            return this.bottomLeft != null && this.width >= 2 && this.width <= 21 && this.height >= 3 && this.height <= 21;
        }

        public void placePortalBlocks()
        {
            for (int index = 0; index < this.width; index++)
            {
                BlockPos blockPos = this.bottomLeft.offset(this.rightDir, index);

                for (int heightOffset = 0; heightOffset < this.height; heightOffset++)
                {
                    this.world
                    .setBlockState(
                        blockPos.up(heightOffset), Blocks.portal.getDefaultState().withProperty(BlockPortal.AXIS, this.axis), 2
                    );
                }
            }
        }
    }
}
