package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class ItemDoor extends Item
{
    private Block block;

    public ItemDoor(Block block)
    {
        this.block = block;
        this.setCreativeTab(CreativeTabs.tabRedstone);
    }

    @Override
    public boolean onItemUse(
        ItemStack stack,
        EntityPlayer playerIn,
        World worldIn,
        BlockPos pos,
        EnumFacing side,
        float hitX,
        float hitY,
        float hitZ
    )
    {
        if (side != EnumFacing.UP)
        {
            return false;
        }

        IBlockState blockState = worldIn.getBlockState(pos);
        Block block = blockState.getBlock();

        if (!block.isReplaceable(worldIn, pos))
        {
            pos = pos.offset(side);
        }

        if (!playerIn.canPlayerEdit(pos, side, stack))
        {
            return false;
        }

        if (!this.block.canPlaceBlockAt(worldIn, pos))
        {
            return false;
        }

        placeDoor(worldIn, pos, EnumFacing.fromAngle(playerIn.rotationYaw), this.block);
        stack.stackSize--;
        return true;
    }

    public static void placeDoor(World worldIn, BlockPos pos, EnumFacing facing, Block door)
    {
        BlockPos blockPos = pos.offset(facing.rotateY());
        BlockPos leftPos = pos.offset(facing.rotateYCCW());
        int leftSolidCount = (worldIn.getBlockState(leftPos).getBlock().isNormalCube() ? 1 : 0)
                + (worldIn.getBlockState(leftPos.up()).getBlock().isNormalCube() ? 1 : 0);
        int rightSolidCount = (worldIn.getBlockState(blockPos).getBlock().isNormalCube() ? 1 : 0)
                + (worldIn.getBlockState(blockPos.up()).getBlock().isNormalCube() ? 1 : 0);
        boolean hasDoorOnLeft = worldIn.getBlockState(leftPos).getBlock() == door
                       || worldIn.getBlockState(leftPos.up()).getBlock() == door;
        boolean hasDoorOnRight = worldIn.getBlockState(blockPos).getBlock() == door
                        || worldIn.getBlockState(blockPos.up()).getBlock() == door;
        boolean isHingeRight = false;

        if (hasDoorOnLeft && !hasDoorOnRight || rightSolidCount > leftSolidCount)
        {
            isHingeRight = true;
        }

        BlockPos upperPos = pos.up();
        IBlockState blockState = door.getDefaultState()
                                  .withProperty(BlockDoor.FACING, facing)
                                  .withProperty(BlockDoor.HINGE, isHingeRight ? BlockDoor.EnumHingePosition.RIGHT : BlockDoor.EnumHingePosition.LEFT);
        worldIn.setBlockState(pos, blockState.withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.LOWER), 2);
        worldIn.setBlockState(upperPos, blockState.withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER), 2);
        worldIn.notifyNeighborsOfStateChange(pos, door);
        worldIn.notifyNeighborsOfStateChange(upperPos, door);
    }
}
