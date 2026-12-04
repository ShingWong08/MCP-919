package net.minecraft.enchantment;

import net.minecraft.util.ResourceLocation;

public class EnchantmentKnockback extends Enchantment
{
    protected EnchantmentKnockback(int enchID, ResourceLocation resourceLocation, int enchWeight)
    {
        super(enchID, resourceLocation, enchWeight, EnumEnchantmentType.WEAPON);
        this.setName("knockback");
    }

    @Override
    public int getMinEnchantability(int enchantmentLevel)
    {
        return 5 + 20 * (enchantmentLevel - 1);
    }

    @Override
    public int getMaxEnchantability(int enchantmentLevel)
    {
        return super.getMinEnchantability(enchantmentLevel) + 50;
    }

    @Override
    public int getMaxLevel()
    {
        return 2;
    }
}
