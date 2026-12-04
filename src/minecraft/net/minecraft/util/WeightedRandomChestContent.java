package net.minecraft.util;

import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityDispenser;

public class WeightedRandomChestContent extends WeightedRandom.Item
{
    private ItemStack theItemId;
    private int minStackSize;
    private int maxStackSize;

    public WeightedRandomChestContent(Item item, int meta, int minimumChance, int maximumChance, int itemWeightIn)
    {
        super(itemWeightIn);
        this.theItemId = new ItemStack(item, 1, meta);
        this.minStackSize = minimumChance;
        this.maxStackSize = maximumChance;
    }

    public WeightedRandomChestContent(ItemStack stack, int minimumChance, int maximumChance, int itemWeightIn)
    {
        super(itemWeightIn);
        this.theItemId = stack;
        this.minStackSize = minimumChance;
        this.maxStackSize = maximumChance;
    }

    public static void generateChestContents(Random random, List<WeightedRandomChestContent> listIn, IInventory inv, int max)
    {
        for (int index = 0; index < max; index++)
        {
            WeightedRandomChestContent randomItem = WeightedRandom.getRandomItem(random, listIn);
            int stackSize = randomItem.minStackSize
                    + random.nextInt(randomItem.maxStackSize - randomItem.minStackSize + 1);

            if (randomItem.theItemId.getMaxStackSize() >= stackSize)
            {
                ItemStack itemStack = randomItem.theItemId.copy();
                itemStack.stackSize = stackSize;
                inv.setInventorySlotContents(random.nextInt(inv.getSizeInventory()), itemStack);
            }
            else
            {
                for (int itemIndex = 0; itemIndex < stackSize; itemIndex++)
                {
                    ItemStack singleStack = randomItem.theItemId.copy();
                    singleStack.stackSize = 1;
                    inv.setInventorySlotContents(random.nextInt(inv.getSizeInventory()), singleStack);
                }
            }
        }
    }

    public static void generateDispenserContents(Random random, List<WeightedRandomChestContent> listIn, TileEntityDispenser dispenser, int max)
    {
        for (int index = 0; index < max; index++)
        {
            WeightedRandomChestContent randomItem = WeightedRandom.getRandomItem(random, listIn);
            int stackSize = randomItem.minStackSize
                    + random.nextInt(randomItem.maxStackSize - randomItem.minStackSize + 1);

            if (randomItem.theItemId.getMaxStackSize() >= stackSize)
            {
                ItemStack itemStack = randomItem.theItemId.copy();
                itemStack.stackSize = stackSize;
                dispenser.setInventorySlotContents(random.nextInt(dispenser.getSizeInventory()), itemStack);
            }
            else
            {
                for (int itemIndex = 0; itemIndex < stackSize; itemIndex++)
                {
                    ItemStack singleStack = randomItem.theItemId.copy();
                    singleStack.stackSize = 1;
                    dispenser.setInventorySlotContents(random.nextInt(dispenser.getSizeInventory()), singleStack);
                }
            }
        }
    }

    public static List<WeightedRandomChestContent> copyAndAppend(List<WeightedRandomChestContent> baseContents, WeightedRandomChestContent... weightedRandomChestContents)
    {
        List<WeightedRandomChestContent> list = Lists.newArrayList(baseContents);
        Collections.addAll(list, weightedRandomChestContents);
        return list;
    }
}
