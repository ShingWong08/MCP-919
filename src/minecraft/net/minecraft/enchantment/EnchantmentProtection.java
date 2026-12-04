package net.minecraft.enchantment;

import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class EnchantmentProtection extends Enchantment
{
    private static final String[] protectionName = new String[] {"all", "fire", "fall", "explosion", "projectile"};
    private static final int[] baseEnchantability = new int[] {1, 10, 5, 5, 3};
    private static final int[] levelEnchantability = new int[] {11, 8, 6, 8, 6};
    private static final int[] thresholdEnchantability = new int[] {20, 12, 10, 12, 15};
    public final int protectionType;

    public EnchantmentProtection(int enchID, ResourceLocation resourceLocation, int enchWeight, int protectionType)
    {
        super(enchID, resourceLocation, enchWeight, EnumEnchantmentType.ARMOR);
        this.protectionType = protectionType;

        if (protectionType == 2)
        {
            this.type = EnumEnchantmentType.ARMOR_FEET;
        }
    }

    @Override
    public int getMinEnchantability(int enchantmentLevel)
    {
        return baseEnchantability[this.protectionType] + (enchantmentLevel - 1) * levelEnchantability[this.protectionType];
    }

    @Override
    public int getMaxEnchantability(int enchantmentLevel)
    {
        return this.getMinEnchantability(enchantmentLevel) + thresholdEnchantability[this.protectionType];
    }

    @Override
    public int getMaxLevel()
    {
        return 4;
    }

    @Override
    public int calcModifierDamage(int level, DamageSource source)
    {
        if (source.canHarmInCreative())
        {
            return 0;
        }
        else
        {
            float baseProtection = (6 + level * level) / 3.0F;

            if (this.protectionType == 0)
            {
                return MathHelper.floor_float(baseProtection * 0.75F);
            }
            else if (this.protectionType == 1 && source.isFireDamage())
            {
                return MathHelper.floor_float(baseProtection * 1.25F);
            }
            else if (this.protectionType == 2 && source == DamageSource.fall)
            {
                return MathHelper.floor_float(baseProtection * 2.5F);
            }
            else if (this.protectionType == 3 && source.isExplosion())
            {
                return MathHelper.floor_float(baseProtection * 1.5F);
            }
            else
            {
                return this.protectionType == 4 && source.isProjectile() ? MathHelper.floor_float(baseProtection * 1.5F) : 0;
            }
        }
    }

    @Override
    public String getName()
    {
        return "enchantment.protect." + protectionName[this.protectionType];
    }

    @Override
    public boolean canApplyTogether(Enchantment ench)
    {
        if (ench instanceof EnchantmentProtection)
        {
            EnchantmentProtection enchantmentProtection = (EnchantmentProtection)ench;
            return enchantmentProtection.protectionType == this.protectionType ? false : this.protectionType == 2 || enchantmentProtection.protectionType == 2;
        }
        else
        {
            return super.canApplyTogether(ench);
        }
    }

    public static int getFireTimeForEntity(Entity livingEntity, int level)
    {
        int maxEnchantmentLevel = EnchantmentHelper.getMaxEnchantmentLevel(Enchantment.fireProtection.effectId, livingEntity.getInventory());

        if (maxEnchantmentLevel > 0)
        {
            level -= MathHelper.floor_float(level * (maxEnchantmentLevel * 0.15F));
        }

        return level;
    }

    public static double getBlastDamageReduction(Entity entityLivingBaseIn, double damage)
    {
        int maxEnchantmentLevel = EnchantmentHelper.getMaxEnchantmentLevel(Enchantment.blastProtection.effectId, entityLivingBaseIn.getInventory());

        if (maxEnchantmentLevel > 0)
        {
            damage -= MathHelper.floor_double(damage * (maxEnchantmentLevel * 0.15F));
        }

        return damage;
    }
}
