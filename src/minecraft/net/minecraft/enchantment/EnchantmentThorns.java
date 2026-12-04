package net.minecraft.enchantment;

import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

public class EnchantmentThorns extends Enchantment
{
    public EnchantmentThorns(int enchID, ResourceLocation resourceLocation, int enchWeight)
    {
        super(enchID, resourceLocation, enchWeight, EnumEnchantmentType.ARMOR_TORSO);
        this.setName("thorns");
    }

    @Override
    public int getMinEnchantability(int enchantmentLevel)
    {
        return 10 + 20 * (enchantmentLevel - 1);
    }

    @Override
    public int getMaxEnchantability(int enchantmentLevel)
    {
        return super.getMinEnchantability(enchantmentLevel) + 50;
    }

    @Override
    public int getMaxLevel()
    {
        return 3;
    }

    @Override
    public boolean canApply(ItemStack stack)
    {
        return stack.getItem() instanceof ItemArmor ? true : super.canApply(stack);
    }

    @Override
    public void onUserHurt(EntityLivingBase user, Entity attacker, int level)
    {
        Random rng = user.getRNG();
        ItemStack enchantedItem = EnchantmentHelper.getEnchantedItem(Enchantment.thorns, user);

        if (shouldHit(level, rng))
        {
            if (attacker != null)
            {
                attacker.attackEntityFrom(DamageSource.causeThornsDamage(user), getDamage(level, rng));
                attacker.playSound("damage.thorns", 0.5F, 1.0F);
            }

            if (enchantedItem != null)
            {
                enchantedItem.damageItem(3, user);
            }
        }
        else if (enchantedItem != null)
        {
            enchantedItem.damageItem(1, user);
        }
    }

    public static boolean shouldHit(int level, Random rnd)
    {
        return level <= 0 ? false : rnd.nextFloat() < 0.15F * level;
    }

    public static int getDamage(int level, Random rnd)
    {
        return level > 10 ? level - 10 : 1 + rnd.nextInt(4);
    }
}
