package net.minecraft.item;

import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class ItemMinecart extends Item
{
    private static final IBehaviorDispenseItem dispenserMinecartBehavior = new BehaviorDefaultDispenseItem()
    {
        private final BehaviorDefaultDispenseItem behaviourDefaultDispenseItem = new BehaviorDefaultDispenseItem();
        @Override
        public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
        {
            EnumFacing facing = BlockDispenser.getFacing(source.getBlockMetadata());
            World world = source.getWorld();
            double x = source.getX() + facing.getFrontOffsetX() * 1.125;
            double baseY = Math.floor(source.getY()) + facing.getFrontOffsetY();
            double z = source.getZ() + facing.getFrontOffsetZ() * 1.125;
            BlockPos blockPos = source.getBlockPos().offset(facing);
            IBlockState blockState = world.getBlockState(blockPos);
            BlockRailBase.EnumRailDirection blockrailbase$enumraildirection = blockState.getBlock() instanceof BlockRailBase
                ? blockState.getValue(((BlockRailBase)blockState.getBlock()).getShapeProperty())
                : BlockRailBase.EnumRailDirection.NORTH_SOUTH;
            double railOffsetY;

            if (BlockRailBase.isRailBlock(blockState))
            {
                if (blockrailbase$enumraildirection.isAscending())
                {
                    railOffsetY = 0.6;
                }
                else
                {
                    railOffsetY = 0.1;
                }
            }
            else
            {
                if (blockState.getBlock().getMaterial() != Material.air
                        || !BlockRailBase.isRailBlock(world.getBlockState(blockPos.down())))
                {
                    return this.behaviourDefaultDispenseItem.dispense(source, stack);
                }

                IBlockState belowState = world.getBlockState(blockPos.down());
                BlockRailBase.EnumRailDirection blockrailbase$enumraildirection1 = belowState.getBlock() instanceof BlockRailBase
                    ? belowState.getValue(((BlockRailBase)belowState.getBlock()).getShapeProperty())
                    : BlockRailBase.EnumRailDirection.NORTH_SOUTH;

                if (facing != EnumFacing.DOWN && blockrailbase$enumraildirection1.isAscending())
                {
                    railOffsetY = -0.4;
                }
                else
                {
                    railOffsetY = -0.9;
                }
            }

            EntityMinecart minecart = EntityMinecart.getMinecart(world, x, baseY + railOffsetY, z, ((ItemMinecart)stack.getItem()).minecartType);

            if (stack.hasDisplayName())
            {
                minecart.setCustomNameTag(stack.getDisplayName());
            }

            world.spawnEntityInWorld(minecart);
            stack.splitStack(1);
            return stack;
        }
        @Override
        protected void playDispenseSound(IBlockSource source)
        {
            source.getWorld().playAuxSFX(1000, source.getBlockPos(), 0);
        }
    };
    private final EntityMinecart.EnumMinecartType minecartType;

    public ItemMinecart(EntityMinecart.EnumMinecartType type)
    {
        this.maxStackSize = 1;
        this.minecartType = type;
        this.setCreativeTab(CreativeTabs.tabTransport);
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, dispenserMinecartBehavior);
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
        IBlockState blockState = worldIn.getBlockState(pos);

        if (BlockRailBase.isRailBlock(blockState))
        {
            if (!worldIn.isRemote)
            {
                BlockRailBase.EnumRailDirection blockrailbase$enumraildirection = blockState.getBlock() instanceof BlockRailBase
                    ? blockState.getValue(((BlockRailBase)blockState.getBlock()).getShapeProperty())
                    : BlockRailBase.EnumRailDirection.NORTH_SOUTH;
                double ascendingOffset = 0.0;

                if (blockrailbase$enumraildirection.isAscending())
                {
                    ascendingOffset = 0.5;
                }

                EntityMinecart minecart = EntityMinecart.getMinecart(
                                                    worldIn, pos.getX() + 0.5, pos.getY() + 0.0625 + ascendingOffset, pos.getZ() + 0.5, this.minecartType
                                                );

                if (stack.hasDisplayName())
                {
                    minecart.setCustomNameTag(stack.getDisplayName());
                }

                worldIn.spawnEntityInWorld(minecart);
            }

            stack.stackSize--;
            return true;
        }
        else
        {
            return false;
        }
    }
}
