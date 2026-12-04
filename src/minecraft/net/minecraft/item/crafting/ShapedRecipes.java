package net.minecraft.item.crafting;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public class ShapedRecipes implements IRecipe
{
    private final int recipeWidth;
    private final int recipeHeight;
    private final ItemStack[] recipeItems;
    private final ItemStack recipeOutput;
    private boolean copyIngredientNBT;

    public ShapedRecipes(int width, int height, ItemStack[] itemStacks, ItemStack output)
    {
        this.recipeWidth = width;
        this.recipeHeight = height;
        this.recipeItems = itemStacks;
        this.recipeOutput = output;
    }

    @Override
    public ItemStack getRecipeOutput()
    {
        return this.recipeOutput;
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

    @Override
    public boolean matches(InventoryCrafting inv, World worldIn)
    {
        for (int index = 0; index <= 3 - this.recipeWidth; index++)
        {
            for (int offsetY = 0; offsetY <= 3 - this.recipeHeight; offsetY++)
            {
                if (this.checkMatch(inv, index, offsetY, true))
                {
                    return true;
                }

                if (this.checkMatch(inv, index, offsetY, false))
                {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean checkMatch(InventoryCrafting craftingInventory, int width, int height, boolean isMirrored)
    {
        for (int index = 0; index < 3; index++)
        {
            for (int gridY = 0; gridY < 3; gridY++)
            {
                int recipeX = index - width;
                int recipeY = gridY - height;
                ItemStack itemStack = null;

                if (recipeX >= 0 && recipeY >= 0 && recipeX < this.recipeWidth && recipeY < this.recipeHeight)
                {
                    if (isMirrored)
                    {
                        itemStack = this.recipeItems[this.recipeWidth - recipeX - 1 + recipeY * this.recipeWidth];
                    }
                    else
                    {
                        itemStack = this.recipeItems[recipeX + recipeY * this.recipeWidth];
                    }
                }

                ItemStack stackInRowAndColumn = craftingInventory.getStackInRowAndColumn(index, gridY);

                if (stackInRowAndColumn != null || itemStack != null)
                {
                    if (stackInRowAndColumn == null && itemStack != null || stackInRowAndColumn != null && itemStack == null)
                    {
                        return false;
                    }

                    if (itemStack.getItem() != stackInRowAndColumn.getItem())
                    {
                        return false;
                    }

                    if (itemStack.getMetadata() != 32767 && itemStack.getMetadata() != stackInRowAndColumn.getMetadata())
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv)
    {
        ItemStack itemStack = this.getRecipeOutput().copy();

        if (this.copyIngredientNBT)
        {
            for (int index = 0; index < inv.getSizeInventory(); index++)
            {
                ItemStack stackInSlot = inv.getStackInSlot(index);

                if (stackInSlot != null && stackInSlot.hasTagCompound())
                {
                    itemStack.setTagCompound((NBTTagCompound)stackInSlot.getTagCompound().copy());
                }
            }
        }

        return itemStack;
    }

    @Override
    public int getRecipeSize()
    {
        return this.recipeWidth * this.recipeHeight;
    }
}
