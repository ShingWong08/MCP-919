package net.minecraft.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

public class ItemPotion extends Item
{
    private Map<Integer, List<PotionEffect>> effectCache = Maps.newHashMap();
    private static final Map<List<PotionEffect>, Integer> SUB_ITEMS_CACHE = Maps.newLinkedHashMap();

    public ItemPotion()
    {
        this.setMaxStackSize(1);
        this.setHasSubtypes(true);
        this.setMaxDamage(0);
        this.setCreativeTab(CreativeTabs.tabBrewing);
    }

    public List<PotionEffect> getEffects(ItemStack stack)
    {
        if (stack.hasTagCompound() && stack.getTagCompound().hasKey("CustomPotionEffects", 9))
        {
            List<PotionEffect> customEffects = Lists.newArrayList();
            NBTTagList tagList = stack.getTagCompound().getTagList("CustomPotionEffects", 10);

            for (int index = 0; index < tagList.tagCount(); index++)
            {
                NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
                PotionEffect potionEffect = PotionEffect.readCustomPotionEffectFromNBT(compoundTagAt);

                if (potionEffect != null)
                {
                    customEffects.add(potionEffect);
                }
            }

            return customEffects;
        }
        else
        {
            List<PotionEffect> list = this.effectCache.get(stack.getMetadata());

            if (list == null)
            {
                list = PotionHelper.getPotionEffects(stack.getMetadata(), false);
                this.effectCache.put(stack.getMetadata(), list);
            }

            return list;
        }
    }

    public List<PotionEffect> getEffects(int meta)
    {
        List<PotionEffect> list = this.effectCache.get(meta);

        if (list == null)
        {
            list = PotionHelper.getPotionEffects(meta, false);
            this.effectCache.put(meta, list);
        }

        return list;
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World worldIn, EntityPlayer playerIn)
    {
        if (!playerIn.capabilities.isCreativeMode)
        {
            stack.stackSize--;
        }

        if (!worldIn.isRemote)
        {
            List<PotionEffect> effects = this.getEffects(stack);

            if (effects != null)
            {
                for (PotionEffect potionEffect : effects)
                {
                    playerIn.addPotionEffect(new PotionEffect(potionEffect));
                }
            }
        }

        playerIn.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(this)]);

        if (!playerIn.capabilities.isCreativeMode)
        {
            if (stack.stackSize <= 0)
            {
                return new ItemStack(Items.glass_bottle);
            }

            playerIn.inventory.addItemStackToInventory(new ItemStack(Items.glass_bottle));
        }

        return stack;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack)
    {
        return 32;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack)
    {
        return EnumAction.DRINK;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStackIn, World worldIn, EntityPlayer playerIn)
    {
        if (isSplash(itemStackIn.getMetadata()))
        {
            if (!playerIn.capabilities.isCreativeMode)
            {
                itemStackIn.stackSize--;
            }

            worldIn.playSoundAtEntity(playerIn, "random.bow", 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));

            if (!worldIn.isRemote)
            {
                worldIn.spawnEntityInWorld(new EntityPotion(worldIn, playerIn, itemStackIn));
            }

            playerIn.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(this)]);
            return itemStackIn;
        }
        else
        {
            playerIn.setItemInUse(itemStackIn, this.getMaxItemUseDuration(itemStackIn));
            return itemStackIn;
        }
    }

    public static boolean isSplash(int meta)
    {
        return (meta & 16384) != 0;
    }

    public int getColorFromDamage(int meta)
    {
        return PotionHelper.getLiquidColor(meta, false);
    }

    @Override
    public int getColorFromItemStack(ItemStack stack, int renderPass)
    {
        return renderPass > 0 ? 16777215 : this.getColorFromDamage(stack.getMetadata());
    }

    public boolean isEffectInstant(int meta)
    {
        List<PotionEffect> effects = this.getEffects(meta);

        if (effects != null && !effects.isEmpty())
        {
            for (PotionEffect potionEffect : effects)
            {
                if (Potion.potionTypes[potionEffect.getPotionID()].isInstant())
                {
                    return true;
                }
            }

            return false;
        }
        else
        {
            return false;
        }
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack)
    {
        if (stack.getMetadata() == 0)
        {
            return StatCollector.translateToLocal("item.emptyPotion.name").trim();
        }

        String string = "";

        if (isSplash(stack.getMetadata()))
        {
            string = StatCollector.translateToLocal("potion.prefix.grenade").trim() + " ";
        }

        List<PotionEffect> effects = Items.potionitem.getEffects(stack);

        if (effects != null && !effects.isEmpty())
        {
            String effectName = effects.get(0).getEffectName();
            effectName = effectName + ".postfix";
            return string + StatCollector.translateToLocal(effectName).trim();
        }
        else
        {
            String potionPrefix = PotionHelper.getPotionPrefix(stack.getMetadata());
            return StatCollector.translateToLocal(potionPrefix).trim() + " " + super.getItemStackDisplayName(stack);
        }
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer playerIn, List<String> tooltip, boolean advanced)
    {
        if (stack.getMetadata() != 0)
        {
            List<PotionEffect> effects = Items.potionitem.getEffects(stack);
            Multimap<String, AttributeModifier> multimap = HashMultimap.create();

            if (effects != null && !effects.isEmpty())
            {
                for (PotionEffect potionEffect : effects)
                {
                    String string = StatCollector.translateToLocal(potionEffect.getEffectName()).trim();
                    Potion potion = Potion.potionTypes[potionEffect.getPotionID()];
                    Map<IAttribute, AttributeModifier> attributeModifierMap = potion.getAttributeModifierMap();

                    if (attributeModifierMap != null && attributeModifierMap.size() > 0)
                    {
                        for (Entry<IAttribute, AttributeModifier> entry : attributeModifierMap.entrySet())
                        {
                            AttributeModifier value = entry.getValue();
                            AttributeModifier attributeModifier = new AttributeModifier(
                                value.getName(),
                                potion.getAttributeModifierAmount(potionEffect.getAmplifier(), value),
                                value.getOperation()
                            );
                            multimap.put(entry.getKey().getAttributeUnlocalizedName(), attributeModifier);
                        }
                    }

                    if (potionEffect.getAmplifier() > 0)
                    {
                        string = string + " " + StatCollector.translateToLocal("potion.potency." + potionEffect.getAmplifier()).trim();
                    }

                    if (potionEffect.getDuration() > 20)
                    {
                        string = string + " (" + Potion.getDurationString(potionEffect) + ")";
                    }

                    if (potion.isBadEffect())
                    {
                        tooltip.add(EnumChatFormatting.RED + string);
                    }
                    else
                    {
                        tooltip.add(EnumChatFormatting.GRAY + string);
                    }
                }
            }
            else
            {
                String emptyText = StatCollector.translateToLocal("potion.empty").trim();
                tooltip.add(EnumChatFormatting.GRAY + emptyText);
            }

            if (!multimap.isEmpty())
            {
                tooltip.add("");
                tooltip.add(EnumChatFormatting.DARK_PURPLE + StatCollector.translateToLocal("potion.effects.whenDrank"));

                for (Entry<String, AttributeModifier> modifierEntry : multimap.entries())
                {
                    AttributeModifier modifier = modifierEntry.getValue();
                    double amount = modifier.getAmount();
                    double displayAmount;

                    if (modifier.getOperation() != 1 && modifier.getOperation() != 2)
                    {
                        displayAmount = modifier.getAmount();
                    }
                    else
                    {
                        displayAmount = modifier.getAmount() * 100.0;
                    }

                    if (amount > 0.0)
                    {
                        tooltip.add(
                            EnumChatFormatting.BLUE
                            + StatCollector.translateToLocalFormatted(
                                "attribute.modifier.plus." + modifier.getOperation(),
                                ItemStack.DECIMALFORMAT.format(displayAmount),
                                StatCollector.translateToLocal("attribute.name." + modifierEntry.getKey())
                            )
                        );
                    }
                    else if (amount < 0.0)
                    {
                        displayAmount *= -1.0;
                        tooltip.add(
                            EnumChatFormatting.RED
                            + StatCollector.translateToLocalFormatted(
                                "attribute.modifier.take." + modifier.getOperation(),
                                ItemStack.DECIMALFORMAT.format(displayAmount),
                                StatCollector.translateToLocal("attribute.name." + modifierEntry.getKey())
                            )
                        );
                    }
                }
            }
        }
    }

    @Override
    public boolean hasEffect(ItemStack stack)
    {
        List<PotionEffect> effects = this.getEffects(stack);
        return effects != null && !effects.isEmpty();
    }

    @Override
    public void getSubItems(Item itemIn, CreativeTabs tab, List<ItemStack> subItems)
    {
        super.getSubItems(itemIn, tab, subItems);

        if (SUB_ITEMS_CACHE.isEmpty())
        {
            for (int index = 0; index <= 15; index++)
            {
                for (int bottleType = 0; bottleType <= 1; bottleType++)
                {
                    int baseMeta = index;

                    if (bottleType == 0)
                    {
                        baseMeta |= 8192;
                    }
                    else
                    {
                        baseMeta |= 16384;
                    }

                    for (int upgradeType = 0; upgradeType <= 2; upgradeType++)
                    {
                        int potionMeta = baseMeta;

                        if (upgradeType != 0)
                        {
                            if (upgradeType == 1)
                            {
                                potionMeta |= 32;
                            }
                            else if (upgradeType == 2)
                            {
                                potionMeta |= 64;
                            }
                        }

                        List<PotionEffect> potionEffects = PotionHelper.getPotionEffects(potionMeta, false);

                        if (potionEffects != null && !potionEffects.isEmpty())
                        {
                            SUB_ITEMS_CACHE.put(potionEffects, potionMeta);
                        }
                    }
                }
            }
        }

        for (int meta : SUB_ITEMS_CACHE.values())
        {
            subItems.add(new ItemStack(itemIn, 1, meta));
        }
    }
}
