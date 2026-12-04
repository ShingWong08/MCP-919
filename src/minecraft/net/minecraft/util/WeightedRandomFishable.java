package net.minecraft.util;

import java.util.Random;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;

public class WeightedRandomFishable extends WeightedRandom.Item
{
    private final ItemStack returnStack;
    private float maxDamagePercent;
    private boolean enchantable;

    public WeightedRandomFishable(ItemStack returnStackIn, int itemWeightIn)
    {
        super(itemWeightIn);
        this.returnStack = returnStackIn;
    }

    public ItemStack getItemStack(Random random)
    {
        ItemStack itemStack = this.returnStack.copy();

        if (this.maxDamagePercent > 0.0F)
        {
            int damageLimit = (int)(this.maxDamagePercent * this.returnStack.getMaxDamage());
            int meta = itemStack.getMaxDamage() - random.nextInt(random.nextInt(damageLimit) + 1);

            if (meta > damageLimit)
            {
                meta = damageLimit;
            }

            if (meta < 1)
            {
                meta = 1;
            }

            itemStack.setItemDamage(meta);
        }

        if (this.enchantable)
        {
            EnchantmentHelper.addRandomEnchantment(random, itemStack, 30);
        }

        return itemStack;
    }

    public WeightedRandomFishable setMaxDamagePercent(float maxDamagePercentIn)
    {
        this.maxDamagePercent = maxDamagePercentIn;
        return this;
    }

    public WeightedRandomFishable setEnchantable()
    {
        this.enchantable = true;
        return this;
    }
}
