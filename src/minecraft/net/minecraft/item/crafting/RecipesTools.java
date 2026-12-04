package net.minecraft.item.crafting;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class RecipesTools
{
    private String[][] recipePatterns = new String[][] {{"XXX", " # ", " # "}, {"X", "#", "#"}, {"XX", "X#", " #"}, {"XX", " #", " #"}};
    private Object[][] recipeItems = new Object[][]
    {
        {Blocks.planks, Blocks.cobblestone, Items.iron_ingot, Items.diamond, Items.gold_ingot},
        {Items.wooden_pickaxe, Items.stone_pickaxe, Items.iron_pickaxe, Items.diamond_pickaxe, Items.golden_pickaxe},
        {Items.wooden_shovel, Items.stone_shovel, Items.iron_shovel, Items.diamond_shovel, Items.golden_shovel},
        {Items.wooden_axe, Items.stone_axe, Items.iron_axe, Items.diamond_axe, Items.golden_axe},
        {Items.wooden_hoe, Items.stone_hoe, Items.iron_hoe, Items.diamond_hoe, Items.golden_hoe}
    };

    public void addRecipes(CraftingManager craftingManager)
    {
        for (int index = 0; index < this.recipeItems[0].length; index++)
        {
            Object object = this.recipeItems[0][index];

            for (int toolTypeIndex = 0; toolTypeIndex < this.recipeItems.length - 1; toolTypeIndex++)
            {
                Item item = (Item)this.recipeItems[toolTypeIndex + 1][index];
                craftingManager.addRecipe(new ItemStack(item), this.recipePatterns[toolTypeIndex], '#', Items.stick, 'X', object);
            }
        }

        craftingManager.addRecipe(new ItemStack(Items.shears), " #", "# ", '#', Items.iron_ingot);
    }
}
