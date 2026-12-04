package net.minecraft.item.crafting;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class RecipesMapCloning implements IRecipe
{
    @Override
    public boolean matches(InventoryCrafting inv, World worldIn)
    {
        int emptyMapCount = 0;
        ItemStack itemStack = null;

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                if (stackInSlot.getItem() == Items.filled_map)
                {
                    if (itemStack != null)
                    {
                        return false;
                    }

                    itemStack = stackInSlot;
                }
                else
                {
                    if (stackInSlot.getItem() != Items.map)
                    {
                        return false;
                    }

                    emptyMapCount++;
                }
            }
        }

        return itemStack != null && emptyMapCount > 0;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv)
    {
        int emptyMapCount = 0;
        ItemStack itemStack = null;

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                if (stackInSlot.getItem() == Items.filled_map)
                {
                    if (itemStack != null)
                    {
                        return null;
                    }

                    itemStack = stackInSlot;
                }
                else
                {
                    if (stackInSlot.getItem() != Items.map)
                    {
                        return null;
                    }

                    emptyMapCount++;
                }
            }
        }

        if (itemStack != null && emptyMapCount >= 1)
        {
            ItemStack clonedMaps = new ItemStack(Items.filled_map, emptyMapCount + 1, itemStack.getMetadata());

            if (itemStack.hasDisplayName())
            {
                clonedMaps.setStackDisplayName(itemStack.getDisplayName());
            }

            return clonedMaps;
        }
        else
        {
            return null;
        }
    }

    @Override
    public int getRecipeSize()
    {
        return 9;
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
