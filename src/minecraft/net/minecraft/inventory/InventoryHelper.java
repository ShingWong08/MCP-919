package net.minecraft.inventory;

import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class InventoryHelper
{
    private static final Random RANDOM = new Random();

    public static void dropInventoryItems(World worldIn, BlockPos pos, IInventory inventory)
    {
        dropInventoryItems(worldIn, pos.getX(), pos.getY(), pos.getZ(), inventory);
    }

    public static void dropInventoryItems(World worldIn, Entity entityAt, IInventory inventory)
    {
        dropInventoryItems(worldIn, entityAt.posX, entityAt.posY, entityAt.posZ, inventory);
    }

    private static void dropInventoryItems(World worldIn, double x, double y, double z, IInventory inventory)
    {
        for (int index = 0; index < inventory.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inventory.getStackInSlot(index);

            if (stackInSlot != null)
            {
                spawnItemStack(worldIn, x, y, z, stackInSlot);
            }
        }
    }

    private static void spawnItemStack(World worldIn, double x, double y, double z, ItemStack stack)
    {
        float offsetX = RANDOM.nextFloat() * 0.8F + 0.1F;
        float offsetY = RANDOM.nextFloat() * 0.8F + 0.1F;
        float offsetZ = RANDOM.nextFloat() * 0.8F + 0.1F;

        while (stack.stackSize > 0)
        {
            int amount = RANDOM.nextInt(21) + 10;

            if (amount > stack.stackSize)
            {
                amount = stack.stackSize;
            }

            stack.stackSize -= amount;
            EntityItem entityItem = new EntityItem(
                worldIn, x + offsetX, y + offsetY, z + offsetZ, new ItemStack(stack.getItem(), amount, stack.getMetadata())
            );

            if (stack.hasTagCompound())
            {
                entityItem.getEntityItem().setTagCompound((NBTTagCompound)stack.getTagCompound().copy());
            }

            float motionScale = 0.05F;
            entityItem.motionX = RANDOM.nextGaussian() * motionScale;
            entityItem.motionY = RANDOM.nextGaussian() * motionScale + 0.2F;
            entityItem.motionZ = RANDOM.nextGaussian() * motionScale;
            worldIn.spawnEntityInWorld(entityItem);
        }
    }
}
