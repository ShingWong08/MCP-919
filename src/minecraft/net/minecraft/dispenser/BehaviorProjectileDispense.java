package net.minecraft.dispenser;

import net.minecraft.block.BlockDispenser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public abstract class BehaviorProjectileDispense extends BehaviorDefaultDispenseItem
{
    @Override
    public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
    {
        World world = source.getWorld();
        IPosition dispensePosition = BlockDispenser.getDispensePosition(source);
        EnumFacing facing = BlockDispenser.getFacing(source.getBlockMetadata());
        IProjectile projectileEntity = this.getProjectileEntity(world, dispensePosition);
        projectileEntity.setThrowableHeading(facing.getFrontOffsetX(), facing.getFrontOffsetY() + 0.1F, facing.getFrontOffsetZ(), this.getProjectileVelocity(), this.getProjectileInaccuracy());
        world.spawnEntityInWorld((Entity)projectileEntity);
        stack.splitStack(1);
        return stack;
    }

    @Override
    protected void playDispenseSound(IBlockSource source)
    {
        source.getWorld().playAuxSFX(1002, source.getBlockPos(), 0);
    }

    protected abstract IProjectile getProjectileEntity(World worldIn, IPosition position);

    /**
     * Returns the random spread (inaccuracy) applied to a projectile fired from a dispenser.
     */
    protected float getProjectileInaccuracy()
    {
        return 6.0F;
    }

    /**
     * Returns the launch velocity of a projectile fired from a dispenser.
     */
    protected float getProjectileVelocity()
    {
        return 1.1F;
    }
}
