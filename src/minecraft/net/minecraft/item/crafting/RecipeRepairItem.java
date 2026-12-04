package net.minecraft.item.crafting;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class RecipeRepairItem implements IRecipe
{
    @Override
    public boolean matches(InventoryCrafting inv, World worldIn)
    {
        List<ItemStack> list = Lists.newArrayList();

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                list.add(stackInSlot);

                if (list.size() > 1)
                {
                    ItemStack itemStack = list.get(0);

                    if (stackInSlot.getItem() != itemStack.getItem()
                            || itemStack.stackSize != 1
                            || stackInSlot.stackSize != 1
                            || !itemStack.getItem().isDamageable())
                    {
                        return false;
                    }
                }
            }
        }

        return list.size() == 2;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv)
    {
        List<ItemStack> list = Lists.newArrayList();

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                list.add(stackInSlot);

                if (list.size() > 1)
                {
                    ItemStack itemStack = list.get(0);

                    if (stackInSlot.getItem() != itemStack.getItem()
                            || itemStack.stackSize != 1
                            || stackInSlot.stackSize != 1
                            || !itemStack.getItem().isDamageable())
                    {
                        return null;
                    }
                }
            }
        }

        if (list.size() == 2)
        {
            ItemStack firstStack = list.get(0);
            ItemStack secondStack = list.get(1);

            if (firstStack.getItem() == secondStack.getItem()
                    && firstStack.stackSize == 1
                    && secondStack.stackSize == 1
                    && firstStack.getItem().isDamageable())
            {
                Item item = firstStack.getItem();
                int firstDurability = item.getMaxDamage() - firstStack.getItemDamage();
                int secondDurability = item.getMaxDamage() - secondStack.getItemDamage();
                int repairedDurability = firstDurability + secondDurability + item.getMaxDamage() * 5 / 100;
                int meta = item.getMaxDamage() - repairedDurability;

                if (meta < 0)
                {
                    meta = 0;
                }

                return new ItemStack(firstStack.getItem(), 1, meta);
            }
        }

        return null;
    }

    @Override
    public int getRecipeSize()
    {
        return 4;
    }

    @Override
    public ItemStack getRecipeOutput()
    {
        return null;
    }

    @Override
    public ItemStack[] getRemainingItems(InventoryCrafting inv)
    {
        ItemStack[] itemStacks = new ItemStack[inv.getSizeInventory()];

        for (int index = 0; index < itemStacks.length; index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null && stackInSlot.getItem().hasContainerItem())
            {
                itemStacks[index] = new ItemStack(stackInSlot.getItem().getContainerItem());
            }
        }

        return itemStacks;
    }
}
