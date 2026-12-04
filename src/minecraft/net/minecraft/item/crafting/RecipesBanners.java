package net.minecraft.item.crafting;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.world.World;

public class RecipesBanners
{
    void addRecipes(CraftingManager craftingManager)
    {
        for (EnumDyeColor dyeColor : EnumDyeColor.values())
        {
            craftingManager.addRecipe(
                new ItemStack(Items.banner, 1, dyeColor.getDyeDamage()),
                "###",
                "###",
                " | ",
                '#',
                new ItemStack(Blocks.wool, 1, dyeColor.getMetadata()),
                '|',
                Items.stick
            );
        }

        craftingManager.addRecipe(new RecipesBanners.RecipeDuplicatePattern());
        craftingManager.addRecipe(new RecipesBanners.RecipeAddPattern());
    }

    static class RecipeAddPattern implements IRecipe
    {
        private RecipeAddPattern()
        {
        }

        @Override
        public boolean matches(InventoryCrafting inv, World worldIn)
        {
            boolean foundBanner = false;

            for (int index = 0; index < inv.getSizeInventory(); index++)
            {
                ItemStack stackInSlot = inv.getStackInSlot(index);

                if (stackInSlot != null && stackInSlot.getItem() == Items.banner)
                {
                    if (foundBanner)
                    {
                        return false;
                    }

                    if (TileEntityBanner.getPatterns(stackInSlot) >= 6)
                    {
                        return false;
                    }

                    foundBanner = true;
                }
            }

            return !foundBanner ? false : this.findMatchingPattern(inv) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv)
        {
            ItemStack itemStack = null;

            for (int index = 0; index < inv.getSizeInventory(); index++)
            {
                ItemStack stackInSlot = inv.getStackInSlot(index);

                if (stackInSlot != null && stackInSlot.getItem() == Items.banner)
                {
                    itemStack = stackInSlot.copy();
                    itemStack.stackSize = 1;
                    break;
                }
            }

            TileEntityBanner.EnumBannerPattern tileentitybanner$enumbannerpattern = this.findMatchingPattern(inv);

            if (tileentitybanner$enumbannerpattern != null)
            {
                int value = 0;

                for (int slotIndex = 0; slotIndex < inv.getSizeInventory(); slotIndex++)
                {
                    ItemStack dyeStack = inv.getStackInSlot(slotIndex);

                    if (dyeStack != null && dyeStack.getItem() == Items.dye)
                    {
                        value = dyeStack.getMetadata();
                        break;
                    }
                }

                NBTTagCompound subCompound = itemStack.getSubCompound("BlockEntityTag", true);
                NBTTagList nbtTagList = null;

                if (subCompound.hasKey("Patterns", 9))
                {
                    nbtTagList = subCompound.getTagList("Patterns", 10);
                }
                else
                {
                    nbtTagList = new NBTTagList();
                    subCompound.setTag("Patterns", nbtTagList);
                }

                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setString("Pattern", tileentitybanner$enumbannerpattern.getPatternID());
                nbtTagCompound.setInteger("Color", value);
                nbtTagList.appendTag(nbtTagCompound);
            }

            return itemStack;
        }

        @Override
        public int getRecipeSize()
        {
            return 10;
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

        private TileEntityBanner.EnumBannerPattern findMatchingPattern(InventoryCrafting inventoryCrafting)
        {
            for (TileEntityBanner.EnumBannerPattern tileentitybanner$enumbannerpattern : TileEntityBanner.EnumBannerPattern.values())
            {
                if (tileentitybanner$enumbannerpattern.hasValidCrafting())
                {
                    boolean patternMatches = true;

                    if (tileentitybanner$enumbannerpattern.hasCraftingStack())
                    {
                        boolean foundPatternItem = false;
                        boolean foundDye = false;

                        for (int index = 0; index < inventoryCrafting.getSizeInventory() && patternMatches; index++)
                        {
                            ItemStack stackInSlot = inventoryCrafting.getStackInSlot(index);

                            if (stackInSlot != null && stackInSlot.getItem() != Items.banner)
                            {
                                if (stackInSlot.getItem() == Items.dye)
                                {
                                    if (foundDye)
                                    {
                                        patternMatches = false;
                                        break;
                                    }

                                    foundDye = true;
                                }
                                else
                                {
                                    if (foundPatternItem || !stackInSlot.isItemEqual(tileentitybanner$enumbannerpattern.getCraftingStack()))
                                    {
                                        patternMatches = false;
                                        break;
                                    }

                                    foundPatternItem = true;
                                }
                            }
                        }

                        if (!foundPatternItem)
                        {
                            patternMatches = false;
                        }
                    }
                    else if (inventoryCrafting.getSizeInventory()
                             == tileentitybanner$enumbannerpattern.getCraftingLayers().length * tileentitybanner$enumbannerpattern.getCraftingLayers()[0].length())
                    {
                        int dyeMetadata = -1;

                        for (int slotIndex = 0; slotIndex < inventoryCrafting.getSizeInventory() && patternMatches; slotIndex++)
                        {
                            int row = slotIndex / 3;
                            int column = slotIndex % 3;
                            ItemStack gridStack = inventoryCrafting.getStackInSlot(slotIndex);

                            if (gridStack != null && gridStack.getItem() != Items.banner)
                            {
                                if (gridStack.getItem() != Items.dye)
                                {
                                    patternMatches = false;
                                    break;
                                }

                                if (dyeMetadata != -1 && dyeMetadata != gridStack.getMetadata())
                                {
                                    patternMatches = false;
                                    break;
                                }

                                if (tileentitybanner$enumbannerpattern.getCraftingLayers()[row].charAt(column) == ' ')
                                {
                                    patternMatches = false;
                                    break;
                                }

                                dyeMetadata = gridStack.getMetadata();
                            }
                            else if (tileentitybanner$enumbannerpattern.getCraftingLayers()[row].charAt(column) != ' ')
                            {
                                patternMatches = false;
                                break;
                            }
                        }
                    }
                    else
                    {
                        patternMatches = false;
                    }

                    if (patternMatches)
                    {
                        return tileentitybanner$enumbannerpattern;
                    }
                }
            }

            return null;
        }
    }

    static class RecipeDuplicatePattern implements IRecipe
    {
        private RecipeDuplicatePattern()
        {
        }

        @Override
        public boolean matches(InventoryCrafting inv, World worldIn)
        {
            ItemStack itemStack = null;
            ItemStack plainBanner = null;

            for (int index = 0; index < inv.getSizeInventory(); index++)
            {
                ItemStack stackInSlot = inv.getStackInSlot(index);

                if (stackInSlot != null)
                {
                    if (stackInSlot.getItem() != Items.banner)
                    {
                        return false;
                    }

                    if (itemStack != null && plainBanner != null)
                    {
                        return false;
                    }

                    int baseColor = TileEntityBanner.getBaseColor(stackInSlot);
                    boolean hasPatterns = TileEntityBanner.getPatterns(stackInSlot) > 0;

                    if (itemStack != null)
                    {
                        if (hasPatterns)
                        {
                            return false;
                        }

                        if (baseColor != TileEntityBanner.getBaseColor(itemStack))
                        {
                            return false;
                        }

                        plainBanner = stackInSlot;
                    }
                    else if (plainBanner != null)
                    {
                        if (!hasPatterns)
                        {
                            return false;
                        }

                        if (baseColor != TileEntityBanner.getBaseColor(plainBanner))
                        {
                            return false;
                        }

                        itemStack = stackInSlot;
                    }
                    else if (hasPatterns)
                    {
                        itemStack = stackInSlot;
                    }
                    else
                    {
                        plainBanner = stackInSlot;
                    }
                }
            }

            return itemStack != null && plainBanner != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv)
        {
            for (int index = 0; index < inv.getSizeInventory(); index++)
            {
                ItemStack stackInSlot = inv.getStackInSlot(index);

                if (stackInSlot != null && TileEntityBanner.getPatterns(stackInSlot) > 0)
                {
                    ItemStack itemStack = stackInSlot.copy();
                    itemStack.stackSize = 1;
                    return itemStack;
                }
            }

            return null;
        }

        @Override
        public int getRecipeSize()
        {
            return 2;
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

                if (stackInSlot != null)
                {
                    if (stackInSlot.getItem().hasContainerItem())
                    {
                        itemStacks[index] = new ItemStack(stackInSlot.getItem().getContainerItem());
                    }
                    else if (stackInSlot.hasTagCompound() && TileEntityBanner.getPatterns(stackInSlot) > 0)
                    {
                        itemStacks[index] = stackInSlot.copy();
                        itemStacks[index].stackSize = 1;
                    }
                }
            }

            return itemStacks;
        }
    }
}
