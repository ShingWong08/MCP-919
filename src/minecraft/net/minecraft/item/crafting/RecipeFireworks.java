package net.minecraft.item.crafting;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

public class RecipeFireworks implements IRecipe
{
    private ItemStack resultItem;

    @Override
    public boolean matches(InventoryCrafting inv, World worldIn)
    {
        this.resultItem = null;
        int paperCount = 0;
        int gunpowderCount = 0;
        int dyeCount = 0;
        int chargeCount = 0;
        int modifierCount = 0;
        int shapeCount = 0;

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                if (stackInSlot.getItem() == Items.gunpowder)
                {
                    gunpowderCount++;
                }
                else if (stackInSlot.getItem() == Items.firework_charge)
                {
                    chargeCount++;
                }
                else if (stackInSlot.getItem() == Items.dye)
                {
                    dyeCount++;
                }
                else if (stackInSlot.getItem() == Items.paper)
                {
                    paperCount++;
                }
                else if (stackInSlot.getItem() == Items.glowstone_dust)
                {
                    modifierCount++;
                }
                else if (stackInSlot.getItem() == Items.diamond)
                {
                    modifierCount++;
                }
                else if (stackInSlot.getItem() == Items.fire_charge)
                {
                    shapeCount++;
                }
                else if (stackInSlot.getItem() == Items.feather)
                {
                    shapeCount++;
                }
                else if (stackInSlot.getItem() == Items.gold_nugget)
                {
                    shapeCount++;
                }
                else
                {
                    if (stackInSlot.getItem() != Items.skull)
                    {
                        return false;
                    }

                    shapeCount++;
                }
            }
        }

        modifierCount += dyeCount + shapeCount;

        if (gunpowderCount > 3 || paperCount > 1)
        {
            return false;
        }

        if (gunpowderCount >= 1 && paperCount == 1 && modifierCount == 0)
        {
            this.resultItem = new ItemStack(Items.fireworks);

            if (chargeCount > 0)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                NBTTagCompound fireworksTag = new NBTTagCompound();
                NBTTagList nbtTagList = new NBTTagList();

                for (int chargeSlot = 0; chargeSlot < inv.getSizeInventory(); chargeSlot++)
                {
                    ItemStack chargeStack = inv.getStackInSlot(chargeSlot);

                    if (chargeStack != null
                            && chargeStack.getItem() == Items.firework_charge
                            && chargeStack.hasTagCompound()
                            && chargeStack.getTagCompound().hasKey("Explosion", 10))
                    {
                        nbtTagList.appendTag(chargeStack.getTagCompound().getCompoundTag("Explosion"));
                    }
                }

                fireworksTag.setTag("Explosions", nbtTagList);
                fireworksTag.setByte("Flight", (byte)gunpowderCount);
                nbtTagCompound.setTag("Fireworks", fireworksTag);
                this.resultItem.setTagCompound(nbtTagCompound);
            }

            return true;
        }
        else if (gunpowderCount == 1 && paperCount == 0 && chargeCount == 0 && dyeCount > 0 && shapeCount <= 1)
        {
            this.resultItem = new ItemStack(Items.firework_charge);
            NBTTagCompound chargeItemTag = new NBTTagCompound();
            NBTTagCompound explosionTag = new NBTTagCompound();
            byte value = 0;
            List<Integer> list = Lists.newArrayList();

            for (int ingredientSlot = 0; ingredientSlot < inv.getSizeInventory(); ingredientSlot++)
            {
                ItemStack ingredientStack = inv.getStackInSlot(ingredientSlot);

                if (ingredientStack != null)
                {
                    if (ingredientStack.getItem() == Items.dye)
                    {
                        list.add(ItemDye.dyeColors[ingredientStack.getMetadata() & 15]);
                    }
                    else if (ingredientStack.getItem() == Items.glowstone_dust)
                    {
                        explosionTag.setBoolean("Flicker", true);
                    }
                    else if (ingredientStack.getItem() == Items.diamond)
                    {
                        explosionTag.setBoolean("Trail", true);
                    }
                    else if (ingredientStack.getItem() == Items.fire_charge)
                    {
                        value = 1;
                    }
                    else if (ingredientStack.getItem() == Items.feather)
                    {
                        value = 4;
                    }
                    else if (ingredientStack.getItem() == Items.gold_nugget)
                    {
                        value = 2;
                    }
                    else if (ingredientStack.getItem() == Items.skull)
                    {
                        value = 3;
                    }
                }
            }

            int[] ints = new int[list.size()];

            for (int colorIndex = 0; colorIndex < ints.length; colorIndex++)
            {
                ints[colorIndex] = list.get(colorIndex);
            }

            explosionTag.setIntArray("Colors", ints);
            explosionTag.setByte("Type", value);
            chargeItemTag.setTag("Explosion", explosionTag);
            this.resultItem.setTagCompound(chargeItemTag);
            return true;
        }
        else if (gunpowderCount == 0 && paperCount == 0 && chargeCount == 1 && dyeCount > 0 && dyeCount == modifierCount)
        {
            List<Integer> fadeColorList = Lists.newArrayList();

            for (int fadeSlot = 0; fadeSlot < inv.getSizeInventory(); fadeSlot++)
            {
                ItemStack fadeIngredient = inv.getStackInSlot(fadeSlot);

                if (fadeIngredient != null)
                {
                    if (fadeIngredient.getItem() == Items.dye)
                    {
                        fadeColorList.add(ItemDye.dyeColors[fadeIngredient.getMetadata() & 15]);
                    }
                    else if (fadeIngredient.getItem() == Items.firework_charge)
                    {
                        this.resultItem = fadeIngredient.copy();
                        this.resultItem.stackSize = 1;
                    }
                }
            }

            int[] fadeColors = new int[fadeColorList.size()];

            for (int fadeColorIndex = 0; fadeColorIndex < fadeColors.length; fadeColorIndex++)
            {
                fadeColors[fadeColorIndex] = fadeColorList.get(fadeColorIndex);
            }

            if (this.resultItem != null && this.resultItem.hasTagCompound())
            {
                NBTTagCompound compoundTag = this.resultItem.getTagCompound().getCompoundTag("Explosion");

                if (compoundTag == null)
                {
                    return false;
                }

                compoundTag.setIntArray("FadeColors", fadeColors);
                return true;
            }
            else
            {
                return false;
            }
        }
        else
        {
            return false;
        }
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv)
    {
        return this.resultItem.copy();
    }

    @Override
    public int getRecipeSize()
    {
        return 10;
    }

    @Override
    public ItemStack getRecipeOutput()
    {
        return this.resultItem;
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
