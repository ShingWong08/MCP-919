package net.minecraft.block;

import java.util.List;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public abstract class BlockButton extends Block
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    private final boolean wooden;

    protected BlockButton(boolean wooden)
    {
        super(Material.circuits);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(POWERED, false));
        this.setTickRandomly(true);
        this.setCreativeTab(CreativeTabs.tabRedstone);
        this.wooden = wooden;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        return null;
    }

    @Override
    public int tickRate(World worldIn)
    {
        return this.wooden ? 30 : 20;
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
        return canPlaceBlock(worldIn, pos, side.getOpposite());
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        for (EnumFacing facing : EnumFacing.values())
        {
            if (canPlaceBlock(worldIn, pos, facing))
            {
                return true;
            }
        }

        return false;
    }

    /**
     * Check whether this block can be placed on the block in the given direction.
     */
    protected static boolean canPlaceBlock(World worldIn, BlockPos pos, EnumFacing direction)
    {
        BlockPos blockPos = pos.offset(direction);
        return direction == EnumFacing.DOWN ? World.doesBlockHaveSolidTopSurface(worldIn, blockPos) : worldIn.getBlockState(blockPos).getBlock().isNormalCube();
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
        return canPlaceBlock(worldIn, pos, facing.getOpposite())
               ? this.getDefaultState().withProperty(FACING, facing).withProperty(POWERED, false)
               : this.getDefaultState().withProperty(FACING, EnumFacing.DOWN).withProperty(POWERED, false);
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (this.checkForDrop(worldIn, pos, state)
                && !canPlaceBlock(worldIn, pos, state.getValue(FACING).getOpposite()))
        {
            this.dropBlockAsItem(worldIn, pos, state, 0);
            worldIn.setBlockToAir(pos);
        }
    }

    private boolean checkForDrop(World worldIn, BlockPos pos, IBlockState state)
    {
        if (this.canPlaceBlockAt(worldIn, pos))
        {
            return true;
        }

        this.dropBlockAsItem(worldIn, pos, state, 0);
        worldIn.setBlockToAir(pos);
        return false;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        this.updateBlockBounds(worldIn.getBlockState(pos));
    }

    private void updateBlockBounds(IBlockState state)
    {
        EnumFacing value = state.getValue(FACING);
        boolean isPowered = state.getValue(POWERED);
        float buttonHeight = 0.25F;
        float buttonBottom = 0.375F;
        float maxX = (isPowered ? 1 : 2) / 16.0F;
        float halfHeight = 0.125F;
        float halfWidth = 0.1875F;

        switch (value)
        {
            case EAST:
                this.setBlockBounds(0.0F, 0.375F, 0.3125F, maxX, 0.625F, 0.6875F);
                break;

            case WEST:
                this.setBlockBounds(1.0F - maxX, 0.375F, 0.3125F, 1.0F, 0.625F, 0.6875F);
                break;

            case SOUTH:
                this.setBlockBounds(0.3125F, 0.375F, 0.0F, 0.6875F, 0.625F, maxX);
                break;

            case NORTH:
                this.setBlockBounds(0.3125F, 0.375F, 1.0F - maxX, 0.6875F, 0.625F, 1.0F);
                break;

            case UP:
                this.setBlockBounds(0.3125F, 0.0F, 0.375F, 0.6875F, 0.0F + maxX, 0.625F);
                break;

            case DOWN:
                this.setBlockBounds(0.3125F, 1.0F - maxX, 0.375F, 0.6875F, 1.0F, 0.625F);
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
        if (state.getValue(POWERED))
        {
            return true;
        }

        worldIn.setBlockState(pos, state.withProperty(POWERED, true), 3);
        worldIn.markBlockRangeForRenderUpdate(pos, pos);
        worldIn.playSoundEffect(
            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "random.click", 0.3F, 0.6F
        );
        this.notifyNeighbors(worldIn, pos, state.getValue(FACING));
        worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn));
        return true;
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state)
    {
        if (state.getValue(POWERED))
        {
            this.notifyNeighbors(worldIn, pos, state.getValue(FACING));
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
    public void randomTick(World worldIn, BlockPos pos, IBlockState state, Random random)
    {
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (!worldIn.isRemote)
        {
            if (state.getValue(POWERED))
            {
                if (this.wooden)
                {
                    this.checkForArrows(worldIn, pos, state);
                }
                else
                {
                    worldIn.setBlockState(pos, state.withProperty(POWERED, false));
                    this.notifyNeighbors(worldIn, pos, state.getValue(FACING));
                    worldIn.playSoundEffect(
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "random.click", 0.3F, 0.5F
                    );
                    worldIn.markBlockRangeForRenderUpdate(pos, pos);
                }
            }
        }
    }

    @Override
    public void setBlockBoundsForItemRender()
    {
        float halfWidth = 0.1875F;
        float halfHeight = 0.125F;
        float halfDepth = 0.125F;
        this.setBlockBounds(0.5F - halfWidth, 0.5F - halfHeight, 0.5F - halfDepth, 0.5F + halfWidth, 0.5F + halfHeight, 0.5F + halfDepth);
    }

    @Override
    public void onEntityCollidedWithBlock(World worldIn, BlockPos pos, IBlockState state, Entity entityIn)
    {
        if (!worldIn.isRemote)
        {
            if (this.wooden)
            {
                if (!state.getValue(POWERED))
                {
                    this.checkForArrows(worldIn, pos, state);
                }
            }
        }
    }

    private void checkForArrows(World worldIn, BlockPos pos, IBlockState state)
    {
        this.updateBlockBounds(state);
        List<? extends Entity> entities = worldIn.getEntitiesWithinAABB(
                                          EntityArrow.class,
                                          new AxisAlignedBB(
                                              pos.getX() + this.minX,
                                              pos.getY() + this.minY,
                                              pos.getZ() + this.minZ,
                                              pos.getX() + this.maxX,
                                              pos.getY() + this.maxY,
                                              pos.getZ() + this.maxZ
                                          )
                                      );
        boolean hasArrows = !entities.isEmpty();
        boolean value = state.getValue(POWERED);

        if (hasArrows && !value)
        {
            worldIn.setBlockState(pos, state.withProperty(POWERED, true));
            this.notifyNeighbors(worldIn, pos, state.getValue(FACING));
            worldIn.markBlockRangeForRenderUpdate(pos, pos);
            worldIn.playSoundEffect(
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "random.click", 0.3F, 0.6F
            );
        }

        if (!hasArrows && value)
        {
            worldIn.setBlockState(pos, state.withProperty(POWERED, false));
            this.notifyNeighbors(worldIn, pos, state.getValue(FACING));
            worldIn.markBlockRangeForRenderUpdate(pos, pos);
            worldIn.playSoundEffect(
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "random.click", 0.3F, 0.5F
            );
        }

        if (hasArrows)
        {
            worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn));
        }
    }

    private void notifyNeighbors(World worldIn, BlockPos pos, EnumFacing facing)
    {
        worldIn.notifyNeighborsOfStateChange(pos, this);
        worldIn.notifyNeighborsOfStateChange(pos.offset(facing.getOpposite()), this);
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        EnumFacing facing;

        switch (meta & 7)
        {
            case 0:
                facing = EnumFacing.DOWN;
                break;

            case 1:
                facing = EnumFacing.EAST;
                break;

            case 2:
                facing = EnumFacing.WEST;
                break;

            case 3:
                facing = EnumFacing.SOUTH;
                break;

            case 4:
                facing = EnumFacing.NORTH;
                break;

            case 5:
            default:
                facing = EnumFacing.UP;
        }

        return this.getDefaultState().withProperty(FACING, facing).withProperty(POWERED, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        int meta;

        switch ((EnumFacing)state.getValue(FACING))
        {
            case EAST:
                meta = 1;
                break;

            case WEST:
                meta = 2;
                break;

            case SOUTH:
                meta = 3;
                break;

            case NORTH:
                meta = 4;
                break;

            case UP:
            default:
                meta = 5;
                break;

            case DOWN:
                meta = 0;
        }

        if (state.getValue(POWERED))
        {
            meta |= 8;
        }

        return meta;
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, FACING, POWERED);
    }
}
