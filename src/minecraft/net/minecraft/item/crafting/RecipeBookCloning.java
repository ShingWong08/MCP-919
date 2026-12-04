package net.minecraft.item.crafting;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemEditableBook;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public class RecipeBookCloning implements IRecipe
{
    @Override
    public boolean matches(InventoryCrafting inv, World worldIn)
    {
        int writableBookCount = 0;
        ItemStack itemStack = null;

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                if (stackInSlot.getItem() == Items.written_book)
                {
                    if (itemStack != null)
                    {
                        return false;
                    }

                    itemStack = stackInSlot;
                }
                else
                {
                    if (stackInSlot.getItem() != Items.writable_book)
                    {
                        return false;
                    }

                    writableBookCount++;
                }
            }
        }

        return itemStack != null && writableBookCount > 0;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv)
    {
        int amount = 0;
        ItemStack itemStack = null;

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                if (stackInSlot.getItem() == Items.written_book)
                {
                    if (itemStack != null)
                    {
                        return null;
                    }

                    itemStack = stackInSlot;
                }
                else
                {
                    if (stackInSlot.getItem() != Items.writable_book)
                    {
                        return null;
                    }

                    amount++;
                }
            }
        }

        if (itemStack != null && amount >= 1 && ItemEditableBook.getGeneration(itemStack) < 2)
        {
            ItemStack copiedBooks = new ItemStack(Items.written_book, amount);
            copiedBooks.setTagCompound((NBTTagCompound)itemStack.getTagCompound().copy());
            copiedBooks.getTagCompound().setInteger("generation", ItemEditableBook.getGeneration(itemStack) + 1);

            if (itemStack.hasDisplayName())
            {
                copiedBooks.setStackDisplayName(itemStack.getDisplayName());
            }

            return copiedBooks;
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

            if (stackInSlot != null && stackInSlot.getItem() instanceof ItemEditableBook)
            {
                itemStacks[index] = stackInSlot;
                break;
            }
        }

        return itemStacks;
    }
}
