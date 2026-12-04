package net.minecraft.enchantment;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.WeightedRandom;

public class EnchantmentHelper
{
    private static final Random enchantmentRand = new Random();
    private static final EnchantmentHelper.ModifierDamage enchantmentModifierDamage = new EnchantmentHelper.ModifierDamage();
    private static final EnchantmentHelper.ModifierLiving enchantmentModifierLiving = new EnchantmentHelper.ModifierLiving();
    private static final EnchantmentHelper.HurtIterator ENCHANTMENT_ITERATOR_HURT = new EnchantmentHelper.HurtIterator();
    private static final EnchantmentHelper.DamageIterator ENCHANTMENT_ITERATOR_DAMAGE = new EnchantmentHelper.DamageIterator();

    public static int getEnchantmentLevel(int enchID, ItemStack stack)
    {
        if (stack == null)
        {
            return 0;
        }

        NBTTagList enchantmentTagList = stack.getEnchantmentTagList();

        if (enchantmentTagList == null)
        {
            return 0;
        }

        for (int index = 0; index < enchantmentTagList.tagCount(); index++)
        {
            int enchantmentId = enchantmentTagList.getCompoundTagAt(index).getShort("id");
            int enchantmentLevel = enchantmentTagList.getCompoundTagAt(index).getShort("lvl");

            if (enchantmentId == enchID)
            {
                return enchantmentLevel;
            }
        }

        return 0;
    }

    public static Map<Integer, Integer> getEnchantments(ItemStack stack)
    {
        Map<Integer, Integer> map = Maps.newLinkedHashMap();
        NBTTagList nbtTagList = stack.getItem() == Items.enchanted_book ? Items.enchanted_book.getEnchantments(stack) : stack.getEnchantmentTagList();

        if (nbtTagList != null)
        {
            for (int index = 0; index < nbtTagList.tagCount(); index++)
            {
                int enchantmentId = nbtTagList.getCompoundTagAt(index).getShort("id");
                int enchantmentLevel = nbtTagList.getCompoundTagAt(index).getShort("lvl");
                map.put(enchantmentId, enchantmentLevel);
            }
        }

        return map;
    }

    public static void setEnchantments(Map<Integer, Integer> enchMap, ItemStack stack)
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (int enchID : enchMap.keySet())
        {
            Enchantment enchantment = Enchantment.getEnchantmentById(enchID);

            if (enchantment != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setShort("id", (short)enchID);
                nbtTagCompound.setShort("lvl", (short)enchMap.get(enchID).intValue());
                nbtTagList.appendTag(nbtTagCompound);

                if (stack.getItem() == Items.enchanted_book)
                {
                    Items.enchanted_book.addEnchantment(stack, new EnchantmentData(enchantment, enchMap.get(enchID)));
                }
            }
        }

        if (nbtTagList.tagCount() > 0)
        {
            if (stack.getItem() != Items.enchanted_book)
            {
                stack.setTagInfo("ench", nbtTagList);
            }
        }
        else if (stack.hasTagCompound())
        {
            stack.getTagCompound().removeTag("ench");
        }
    }

    public static int getMaxEnchantmentLevel(int enchID, ItemStack[] stacks)
    {
        if (stacks == null)
        {
            return 0;
        }

        int maxLevel = 0;

        for (ItemStack itemStack : stacks)
        {
            int enchantmentLevel = getEnchantmentLevel(enchID, itemStack);

            if (enchantmentLevel > maxLevel)
            {
                maxLevel = enchantmentLevel;
            }
        }

        return maxLevel;
    }

    private static void applyEnchantmentModifier(EnchantmentHelper.IModifier modifier, ItemStack stack)
    {
        if (stack != null)
        {
            NBTTagList enchantmentTagList = stack.getEnchantmentTagList();

            if (enchantmentTagList != null)
            {
                for (int index = 0; index < enchantmentTagList.tagCount(); index++)
                {
                    int enchID = enchantmentTagList.getCompoundTagAt(index).getShort("id");
                    int enchantmentLevel = enchantmentTagList.getCompoundTagAt(index).getShort("lvl");

                    if (Enchantment.getEnchantmentById(enchID) != null)
                    {
                        modifier.calculateModifier(Enchantment.getEnchantmentById(enchID), enchantmentLevel);
                    }
                }
            }
        }
    }

    private static void applyEnchantmentModifierArray(EnchantmentHelper.IModifier modifier, ItemStack[] stacks)
    {
        for (ItemStack itemStack : stacks)
        {
            applyEnchantmentModifier(modifier, itemStack);
        }
    }

    public static int getEnchantmentModifierDamage(ItemStack[] stacks, DamageSource source)
    {
        enchantmentModifierDamage.damageModifier = 0;
        enchantmentModifierDamage.source = source;
        applyEnchantmentModifierArray(enchantmentModifierDamage, stacks);

        if (enchantmentModifierDamage.damageModifier > 25)
        {
            enchantmentModifierDamage.damageModifier = 25;
        }
        else if (enchantmentModifierDamage.damageModifier < 0)
        {
            enchantmentModifierDamage.damageModifier = 0;
        }

        return (enchantmentModifierDamage.damageModifier + 1 >> 1) + enchantmentRand.nextInt((enchantmentModifierDamage.damageModifier >> 1) + 1);
    }

    public static float getModifierForCreature(ItemStack stack, EnumCreatureAttribute creatureAttribute)
    {
        enchantmentModifierLiving.livingModifier = 0.0F;
        enchantmentModifierLiving.entityLiving = creatureAttribute;
        applyEnchantmentModifier(enchantmentModifierLiving, stack);
        return enchantmentModifierLiving.livingModifier;
    }

    public static void applyThornEnchantments(EntityLivingBase user, Entity attacker)
    {
        ENCHANTMENT_ITERATOR_HURT.attacker = attacker;
        ENCHANTMENT_ITERATOR_HURT.user = user;

        if (user != null)
        {
            applyEnchantmentModifierArray(ENCHANTMENT_ITERATOR_HURT, user.getInventory());
        }

        if (attacker instanceof EntityPlayer)
        {
            applyEnchantmentModifier(ENCHANTMENT_ITERATOR_HURT, user.getHeldItem());
        }
    }

    public static void applyArthropodEnchantments(EntityLivingBase user, Entity target)
    {
        ENCHANTMENT_ITERATOR_DAMAGE.user = user;
        ENCHANTMENT_ITERATOR_DAMAGE.target = target;

        if (user != null)
        {
            applyEnchantmentModifierArray(ENCHANTMENT_ITERATOR_DAMAGE, user.getInventory());
        }

        if (user instanceof EntityPlayer)
        {
            applyEnchantmentModifier(ENCHANTMENT_ITERATOR_DAMAGE, user.getHeldItem());
        }
    }

    public static int getKnockbackModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.knockback.effectId, player.getHeldItem());
    }

    public static int getFireAspectModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.fireAspect.effectId, player.getHeldItem());
    }

    public static int getRespiration(Entity player)
    {
        return getMaxEnchantmentLevel(Enchantment.respiration.effectId, player.getInventory());
    }

    public static int getDepthStriderModifier(Entity player)
    {
        return getMaxEnchantmentLevel(Enchantment.depthStrider.effectId, player.getInventory());
    }

    public static int getEfficiencyModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.efficiency.effectId, player.getHeldItem());
    }

    public static boolean getSilkTouchModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.silkTouch.effectId, player.getHeldItem()) > 0;
    }

    public static int getFortuneModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.fortune.effectId, player.getHeldItem());
    }

    public static int getLuckOfSeaModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.luckOfTheSea.effectId, player.getHeldItem());
    }

    public static int getLureModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.lure.effectId, player.getHeldItem());
    }

    public static int getLootingModifier(EntityLivingBase player)
    {
        return getEnchantmentLevel(Enchantment.looting.effectId, player.getHeldItem());
    }

    public static boolean getAquaAffinityModifier(EntityLivingBase player)
    {
        return getMaxEnchantmentLevel(Enchantment.aquaAffinity.effectId, player.getInventory()) > 0;
    }

    public static ItemStack getEnchantedItem(Enchantment enchantment, EntityLivingBase entityLivingBase)
    {
        for (ItemStack itemStack : entityLivingBase.getInventory())
        {
            if (itemStack != null && getEnchantmentLevel(enchantment.effectId, itemStack) > 0)
            {
                return itemStack;
            }
        }

        return null;
    }

    public static int calcItemStackEnchantability(Random rand, int enchantNum, int power, ItemStack stack)
    {
        Item item = stack.getItem();
        int itemEnchantability = item.getItemEnchantability();

        if (itemEnchantability <= 0)
        {
            return 0;
        }

        if (power > 15)
        {
            power = 15;
        }

        int baseLevel = rand.nextInt(8) + 1 + (power >> 1) + rand.nextInt(power + 1);

        if (enchantNum == 0)
        {
            return Math.max(baseLevel / 3, 1);
        }
        else
        {
            return enchantNum == 1 ? baseLevel * 2 / 3 + 1 : Math.max(baseLevel, power * 2);
        }
    }

    public static ItemStack addRandomEnchantment(Random random, ItemStack itemStack, int enchantLevel)
    {
        List<EnchantmentData> list = buildEnchantmentList(random, itemStack, enchantLevel);
        boolean isBook = itemStack.getItem() == Items.book;

        if (isBook)
        {
            itemStack.setItem(Items.enchanted_book);
        }

        if (list != null)
        {
            for (EnchantmentData enchantmentData : list)
            {
                if (isBook)
                {
                    Items.enchanted_book.addEnchantment(itemStack, enchantmentData);
                }
                else
                {
                    itemStack.addEnchantment(enchantmentData.enchantmentobj, enchantmentData.enchantmentLevel);
                }
            }
        }

        return itemStack;
    }

    public static List<EnchantmentData> buildEnchantmentList(Random randomIn, ItemStack itemStackIn, int enchantLevel)
    {
        Item item = itemStackIn.getItem();
        int itemEnchantability = item.getItemEnchantability();

        if (itemEnchantability <= 0)
        {
            return null;
        }

        itemEnchantability /= 2;
        itemEnchantability = 1 + randomIn.nextInt((itemEnchantability >> 1) + 1) + randomIn.nextInt((itemEnchantability >> 1) + 1);
        int boostedLevel = itemEnchantability + enchantLevel;
        float randomBonus = (randomIn.nextFloat() + randomIn.nextFloat() - 1.0F) * 0.15F;
        int adjustedLevel = (int)(boostedLevel * (1.0F + randomBonus) + 0.5F);

        if (adjustedLevel < 1)
        {
            adjustedLevel = 1;
        }

        List<EnchantmentData> list = null;
        Map<Integer, EnchantmentData> map = mapEnchantmentData(adjustedLevel, itemStackIn);

        if (map != null && !map.isEmpty())
        {
            EnchantmentData randomItem = WeightedRandom.getRandomItem(randomIn, map.values());

            if (randomItem != null)
            {
                list = Lists.newArrayList();
                list.add(randomItem);

                for (int index = adjustedLevel; randomIn.nextInt(50) <= index; index >>= 1)
                {
                    Iterator<Integer> iterator = map.keySet().iterator();

                    while (iterator.hasNext())
                    {
                        Integer integer = iterator.next();
                        boolean isCompatible = true;

                        for (EnchantmentData enchantmentData : list)
                        {
                            if (!enchantmentData.enchantmentobj.canApplyTogether(Enchantment.getEnchantmentById(integer)))
                            {
                                isCompatible = false;
                                break;
                            }
                        }

                        if (!isCompatible)
                        {
                            iterator.remove();
                        }
                    }

                    if (!map.isEmpty())
                    {
                        EnchantmentData extraEnchantment = WeightedRandom.getRandomItem(randomIn, map.values());
                        list.add(extraEnchantment);
                    }
                }
            }
        }

        return list;
    }

    public static Map<Integer, EnchantmentData> mapEnchantmentData(int enchantLevel, ItemStack itemStack)
    {
        Item item = itemStack.getItem();
        Map<Integer, EnchantmentData> map = null;
        boolean isBook = itemStack.getItem() == Items.book;

        for (Enchantment enchantment : Enchantment.enchantmentsBookList)
        {
            if (enchantment != null && (enchantment.type.canEnchantItem(item) || isBook))
            {
                for (int index = enchantment.getMinLevel(); index <= enchantment.getMaxLevel(); index++)
                {
                    if (enchantLevel >= enchantment.getMinEnchantability(index) && enchantLevel <= enchantment.getMaxEnchantability(index))
                    {
                        if (map == null)
                        {
                            map = Maps.newHashMap();
                        }

                        map.put(enchantment.effectId, new EnchantmentData(enchantment, index));
                    }
                }
            }
        }

        return map;
    }

    static final class DamageIterator implements EnchantmentHelper.IModifier
    {
        public EntityLivingBase user;
        public Entity target;

        private DamageIterator()
        {
        }

        @Override
        public void calculateModifier(Enchantment enchantmentIn, int enchantmentLevel)
        {
            enchantmentIn.onEntityDamaged(this.user, this.target, enchantmentLevel);
        }
    }

    static final class HurtIterator implements EnchantmentHelper.IModifier
    {
        public EntityLivingBase user;
        public Entity attacker;

        private HurtIterator()
        {
        }

        @Override
        public void calculateModifier(Enchantment enchantmentIn, int enchantmentLevel)
        {
            enchantmentIn.onUserHurt(this.user, this.attacker, enchantmentLevel);
        }
    }

    interface IModifier
    {
        void calculateModifier(Enchantment enchantmentIn, int enchantmentLevel);
    }

    static final class ModifierDamage implements EnchantmentHelper.IModifier
    {
        public int damageModifier;
        public DamageSource source;

        private ModifierDamage()
        {
        }

        @Override
        public void calculateModifier(Enchantment enchantmentIn, int enchantmentLevel)
        {
            this.damageModifier = this.damageModifier + enchantmentIn.calcModifierDamage(enchantmentLevel, this.source);
        }
    }

    static final class ModifierLiving implements EnchantmentHelper.IModifier
    {
        public float livingModifier;
        public EnumCreatureAttribute entityLiving;

        private ModifierLiving()
        {
        }

        @Override
        public void calculateModifier(Enchantment enchantmentIn, int enchantmentLevel)
        {
            this.livingModifier = this.livingModifier + enchantmentIn.calcDamageByCreature(enchantmentLevel, this.entityLiving);
        }
    }
}
