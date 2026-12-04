package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.InventoryEnderChest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public class BlockEnderChest extends BlockContainer
{
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    protected BlockEnderChest()
    {
        super(Material.rock);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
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
    public Item getItemDropped(IBlockState state, Random rand, int fortune)
    {
        return Item.getItemFromBlock(Blocks.obsidian);
    }

    @Override
    public int quantityDropped(Random random)
    {
        return 8;
    }

    @Override
    protected boolean canSilkHarvest()
    {
        return true;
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
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack)
    {
        worldIn.setBlockState(pos, state.withProperty(FACING, placer.getHorizontalFacing().getOpposite()), 2);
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
        InventoryEnderChest inventoryEnderChest = playerIn.getInventoryEnderChest();
        TileEntity tileEntity = worldIn.getTileEntity(pos);

        if (inventoryEnderChest == null || !(tileEntity instanceof TileEntityEnderChest))
        {
            return true;
        }

        if (worldIn.getBlockState(pos.up()).getBlock().isNormalCube())
        {
            return true;
        }

        if (worldIn.isRemote)
        {
            return true;
        }

        inventoryEnderChest.setChestTileEntity((TileEntityEnderChest)tileEntity);
        playerIn.displayGUIChest(inventoryEnderChest);
        playerIn.triggerAchievement(StatList.enderChestOpenedStat);
        return true;
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta)
    {
        return new TileEntityEnderChest();
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        for (int index = 0; index < 3; index++)
        {
            int directionX = rand.nextInt(2) * 2 - 1;
            int directionZ = rand.nextInt(2) * 2 - 1;
            double xCoord = pos.getX() + 0.5 + 0.25 * directionX;
            double yCoord = pos.getY() + rand.nextFloat();
            double zCoord = pos.getZ() + 0.5 + 0.25 * directionZ;
            double xOffset = rand.nextFloat() * directionX;
            double yOffset = (rand.nextFloat() - 0.5) * 0.125;
            double zOffset = rand.nextFloat() * directionZ;
            worldIn.spawnParticle(EnumParticleTypes.PORTAL, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset);
        }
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
