package net.minecraft.block;

import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockWallSign extends BlockSign
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    public BlockWallSign()
    {
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        EnumFacing value = worldIn.getBlockState(pos).getValue(FACING);
        float minY = 0.28125F;
        float maxY = 0.78125F;
        float minX = 0.0F;
        float maxX = 1.0F;
        float maxZ = 0.125F;
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);

        switch (value)
        {
            case NORTH:
                this.setBlockBounds(minX, minY, 1.0F - maxZ, maxX, maxY, 1.0F);
                break;

            case SOUTH:
                this.setBlockBounds(minX, minY, 0.0F, maxX, maxY, maxZ);
                break;

            case WEST:
                this.setBlockBounds(1.0F - maxZ, minY, minX, 1.0F, maxY, maxX);
                break;

            case EAST:
                this.setBlockBounds(0.0F, minY, minX, maxZ, maxY, maxX);
        }
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        EnumFacing value = state.getValue(FACING);

        if (!worldIn.getBlockState(pos.offset(value.getOpposite())).getBlock().getMaterial().isSolid())
        {
            this.dropBlockAsItem(worldIn, pos, state, 0);
            worldIn.setBlockToAir(pos);
        }

        super.onNeighborBlockChange(worldIn, pos, state, neighborBlock);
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
