package net.minecraft.item.crafting;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ShapelessRecipes implements IRecipe
{
    private final ItemStack recipeOutput;
    private final List<ItemStack> recipeItems;

    public ShapelessRecipes(ItemStack output, List<ItemStack> inputList)
    {
        this.recipeOutput = output;
        this.recipeItems = inputList;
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
        List<ItemStack> list = Lists.newArrayList(this.recipeItems);

        for (int index = 0; index < inv.getHeight(); index++)
        {
            for (int column = 0; column < inv.getWidth(); column++)
            {
                ItemStack stackInRowAndColumn = inv.getStackInRowAndColumn(column, index);

                if (stackInRowAndColumn != null)
                {
                    boolean foundIngredient = false;

                    for (ItemStack itemStack : list)
                    {
                        if (stackInRowAndColumn.getItem() == itemStack.getItem()
                                && (itemStack.getMetadata() == 32767 || stackInRowAndColumn.getMetadata() == itemStack.getMetadata()))
                        {
                            foundIngredient = true;
                            list.remove(itemStack);
                            break;
                        }
                    }

                    if (!foundIngredient)
                    {
                        return false;
                    }
                }
            }
        }

        return list.isEmpty();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv)
    {
        return this.recipeOutput.copy();
    }

    @Override
    public int getRecipeSize()
    {
        return this.recipeItems.size();
    }
}
