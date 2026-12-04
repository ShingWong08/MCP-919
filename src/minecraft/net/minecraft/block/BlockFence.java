package net.minecraft.block;

import java.util.List;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemLead;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockFence extends Block
{
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");

    public BlockFence(Material materialIn)
    {
        this(materialIn, materialIn.getMaterialMapColor());
    }

    public BlockFence(Material materialIn, MapColor mapColorIn)
    {
        super(materialIn, mapColorIn);
        this.setDefaultState(
            this.blockState
            .getBaseState()
            .withProperty(NORTH, false)
            .withProperty(EAST, false)
            .withProperty(SOUTH, false)
            .withProperty(WEST, false)
        );
        this.setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    public void addCollisionBoxesToList(
        World worldIn, BlockPos pos, IBlockState state, AxisAlignedBB mask, List<AxisAlignedBB> list, Entity collidingEntity
    )
    {
        boolean canConnectTo = this.canConnectTo(worldIn, pos.north());
        boolean connectsSouth = this.canConnectTo(worldIn, pos.south());
        boolean connectsWest = this.canConnectTo(worldIn, pos.west());
        boolean connectsEast = this.canConnectTo(worldIn, pos.east());
        float minX = 0.375F;
        float maxX = 0.625F;
        float minZ = 0.375F;
        float maxZ = 0.625F;

        if (canConnectTo)
        {
            minZ = 0.0F;
        }

        if (connectsSouth)
        {
            maxZ = 1.0F;
        }

        if (canConnectTo || connectsSouth)
        {
            this.setBlockBounds(minX, 0.0F, minZ, maxX, 1.5F, maxZ);
            super.addCollisionBoxesToList(worldIn, pos, state, mask, list, collidingEntity);
        }

        minZ = 0.375F;
        maxZ = 0.625F;

        if (connectsWest)
        {
            minX = 0.0F;
        }

        if (connectsEast)
        {
            maxX = 1.0F;
        }

        if (connectsWest || connectsEast || !canConnectTo && !connectsSouth)
        {
            this.setBlockBounds(minX, 0.0F, minZ, maxX, 1.5F, maxZ);
            super.addCollisionBoxesToList(worldIn, pos, state, mask, list, collidingEntity);
        }

        if (canConnectTo)
        {
            minZ = 0.0F;
        }

        if (connectsSouth)
        {
            maxZ = 1.0F;
        }

        this.setBlockBounds(minX, 0.0F, minZ, maxX, 1.0F, maxZ);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess worldIn, BlockPos pos)
    {
        boolean canConnectTo = this.canConnectTo(worldIn, pos.north());
        boolean connectsSouth = this.canConnectTo(worldIn, pos.south());
        boolean connectsWest = this.canConnectTo(worldIn, pos.west());
        boolean connectsEast = this.canConnectTo(worldIn, pos.east());
        float minX = 0.375F;
        float maxX = 0.625F;
        float minZ = 0.375F;
        float maxZ = 0.625F;

        if (canConnectTo)
        {
            minZ = 0.0F;
        }

        if (connectsSouth)
        {
            maxZ = 1.0F;
        }

        if (connectsWest)
        {
            minX = 0.0F;
        }

        if (connectsEast)
        {
            maxX = 1.0F;
        }

        this.setBlockBounds(minX, 0.0F, minZ, maxX, 1.0F, maxZ);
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
    public boolean isPassable(IBlockAccess worldIn, BlockPos pos)
    {
        return false;
    }

    public boolean canConnectTo(IBlockAccess worldIn, BlockPos pos)
    {
        Block block = worldIn.getBlockState(pos).getBlock();

        if (block == Blocks.barrier)
        {
            return false;
        }
        else if ((!(block instanceof BlockFence) || block.blockMaterial != this.blockMaterial) && !(block instanceof BlockFenceGate))
        {
            return block.blockMaterial.isOpaque() && block.isFullCube() ? block.blockMaterial != Material.gourd : false;
        }
        else
        {
            return true;
        }
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        return true;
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
        return worldIn.isRemote ? true : ItemLead.attachToFence(playerIn, worldIn, pos);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos)
    {
        return state.withProperty(NORTH, this.canConnectTo(worldIn, pos.north()))
               .withProperty(EAST, this.canConnectTo(worldIn, pos.east()))
               .withProperty(SOUTH, this.canConnectTo(worldIn, pos.south()))
               .withProperty(WEST, this.canConnectTo(worldIn, pos.west()));
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, NORTH, EAST, WEST, SOUTH);
    }
}
