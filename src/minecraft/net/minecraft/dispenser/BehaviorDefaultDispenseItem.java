package net.minecraft.dispenser;

import net.minecraft.block.BlockDispenser;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class BehaviorDefaultDispenseItem implements IBehaviorDispenseItem
{
    @Override
    public final ItemStack dispense(IBlockSource source, ItemStack stack)
    {
        ItemStack itemStack = this.dispenseStack(source, stack);
        this.playDispenseSound(source);
        this.spawnDispenseParticles(source, BlockDispenser.getFacing(source.getBlockMetadata()));
        return itemStack;
    }

    protected ItemStack dispenseStack(IBlockSource source, ItemStack stack)
    {
        EnumFacing facing = BlockDispenser.getFacing(source.getBlockMetadata());
        IPosition dispensePosition = BlockDispenser.getDispensePosition(source);
        ItemStack itemStack = stack.splitStack(1);
        doDispense(source.getWorld(), itemStack, 6, facing, dispensePosition);
        return stack;
    }

    public static void doDispense(World worldIn, ItemStack stack, int speed, EnumFacing facing, IPosition position)
    {
        double x = position.getX();
        double y = position.getY();
        double z = position.getZ();

        if (facing.getAxis() == EnumFacing.Axis.Y)
        {
            y -= 0.125;
        }
        else
        {
            y -= 0.15625;
        }

        EntityItem entityItem = new EntityItem(worldIn, x, y, z, stack);
        double forwardVelocity = worldIn.rand.nextDouble() * 0.1 + 0.2;
        entityItem.motionX = facing.getFrontOffsetX() * forwardVelocity;
        entityItem.motionY = 0.2F;
        entityItem.motionZ = facing.getFrontOffsetZ() * forwardVelocity;
        entityItem.motionX = entityItem.motionX + worldIn.rand.nextGaussian() * 0.0075F * speed;
        entityItem.motionY = entityItem.motionY + worldIn.rand.nextGaussian() * 0.0075F * speed;
        entityItem.motionZ = entityItem.motionZ + worldIn.rand.nextGaussian() * 0.0075F * speed;
        worldIn.spawnEntityInWorld(entityItem);
    }

    protected void playDispenseSound(IBlockSource source)
    {
        source.getWorld().playAuxSFX(1000, source.getBlockPos(), 0);
    }

    protected void spawnDispenseParticles(IBlockSource source, EnumFacing facingIn)
    {
        source.getWorld().playAuxSFX(2000, source.getBlockPos(), this.getWorldEventDataFrom(facingIn));
    }

    private int getWorldEventDataFrom(EnumFacing facingIn)
    {
        return facingIn.getFrontOffsetX() + 1 + (facingIn.getFrontOffsetZ() + 1) * 3;
    }
}
