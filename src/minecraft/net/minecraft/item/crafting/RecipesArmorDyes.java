package net.minecraft.item.crafting;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class RecipesArmorDyes implements IRecipe
{
    @Override
    public boolean matches(InventoryCrafting inv, World worldIn)
    {
        ItemStack itemStack = null;
        List<ItemStack> list = Lists.newArrayList();

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                if (stackInSlot.getItem() instanceof ItemArmor)
                {
                    ItemArmor itemArmor = (ItemArmor)stackInSlot.getItem();

                    if (itemArmor.getArmorMaterial() != ItemArmor.ArmorMaterial.LEATHER || itemStack != null)
                    {
                        return false;
                    }

                    itemStack = stackInSlot;
                }
                else
                {
                    if (stackInSlot.getItem() != Items.dye)
                    {
                        return false;
                    }

                    list.add(stackInSlot);
                }
            }
        }

        return itemStack != null && !list.isEmpty();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv)
    {
        ItemStack itemStack = null;
        int[] ints = new int[3];
        int totalBrightness = 0;
        int colorCount = 0;
        ItemArmor itemArmor = null;

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                if (stackInSlot.getItem() instanceof ItemArmor)
                {
                    itemArmor = (ItemArmor)stackInSlot.getItem();

                    if (itemArmor.getArmorMaterial() != ItemArmor.ArmorMaterial.LEATHER || itemStack != null)
                    {
                        return null;
                    }

                    itemStack = stackInSlot.copy();
                    itemStack.stackSize = 1;

                    if (itemArmor.hasColor(stackInSlot))
                    {
                        int color = itemArmor.getColor(itemStack);
                        float red = (color >> 16 & 0xFF) / 255.0F;
                        float green = (color >> 8 & 0xFF) / 255.0F;
                        float blue = (color & 0xFF) / 255.0F;
                        totalBrightness = (int)(totalBrightness + Math.max(red, Math.max(green, blue)) * 255.0F);
                        ints[0] = (int)(ints[0] + red * 255.0F);
                        ints[1] = (int)(ints[1] + green * 255.0F);
                        ints[2] = (int)(ints[2] + blue * 255.0F);
                        colorCount++;
                    }
                }
                else
                {
                    if (stackInSlot.getItem() != Items.dye)
                    {
                        return null;
                    }

                    float[] dyeRgb = EntitySheep.getDyeRgb(EnumDyeColor.byDyeDamage(stackInSlot.getMetadata()));
                    int dyeRed = (int)(dyeRgb[0] * 255.0F);
                    int dyeGreen = (int)(dyeRgb[1] * 255.0F);
                    int dyeBlue = (int)(dyeRgb[2] * 255.0F);
                    totalBrightness += Math.max(dyeRed, Math.max(dyeGreen, dyeBlue));
                    ints[0] += dyeRed;
                    ints[1] += dyeGreen;
                    ints[2] += dyeBlue;
                    colorCount++;
                }
            }
        }

        if (itemArmor == null)
        {
            return null;
        }

        int mixedRed = ints[0] / colorCount;
        int mixedGreen = ints[1] / colorCount;
        int mixedBlue = ints[2] / colorCount;
        float averageBrightness = (float)totalBrightness / colorCount;
        float maxMixedComponent = Math.max(mixedRed, Math.max(mixedGreen, mixedBlue));
        mixedRed = (int)(mixedRed * averageBrightness / maxMixedComponent);
        mixedGreen = (int)(mixedGreen * averageBrightness / maxMixedComponent);
        mixedBlue = (int)(mixedBlue * averageBrightness / maxMixedComponent);
        int mixedColor = mixedRed;
        mixedColor = (mixedColor << 8) + mixedGreen;
        mixedColor = (mixedColor << 8) + mixedBlue;
        itemArmor.setColor(itemStack, mixedColor);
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
}
