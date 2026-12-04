package net.minecraft.item;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.util.StatCollector;

public class ItemFireworkCharge extends Item
{
    @Override
    public int getColorFromItemStack(ItemStack stack, int renderPass)
    {
        if (renderPass != 1)
        {
            return super.getColorFromItemStack(stack, renderPass);
        }

        NBTBase explosionTag = getExplosionTag(stack, "Colors");

        if (!(explosionTag instanceof NBTTagIntArray))
        {
            return 9079434;
        }

        NBTTagIntArray nbtTagIntArray = (NBTTagIntArray)explosionTag;
        int[] intArray = nbtTagIntArray.getIntArray();

        if (intArray.length == 1)
        {
            return intArray[0];
        }

        int red = 0;
        int green = 0;
        int blue = 0;

        for (int color : intArray)
        {
            red += (color & 0xFF0000) >> 16;
            green += (color & 0xFF00) >> 8;
            blue += (color & 0xFF) >> 0;
        }

        red /= intArray.length;
        green /= intArray.length;
        blue /= intArray.length;
        return red << 16 | green << 8 | blue;
    }

    public static NBTBase getExplosionTag(ItemStack stack, String key)
    {
        if (stack.hasTagCompound())
        {
            NBTTagCompound compoundTag = stack.getTagCompound().getCompoundTag("Explosion");

            if (compoundTag != null)
            {
                return compoundTag.getTag(key);
            }
        }

        return null;
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer playerIn, List<String> tooltip, boolean advanced)
    {
        if (stack.hasTagCompound())
        {
            NBTTagCompound compoundTag = stack.getTagCompound().getCompoundTag("Explosion");

            if (compoundTag != null)
            {
                addExplosionInfo(compoundTag, tooltip);
            }
        }
    }

    public static void addExplosionInfo(NBTTagCompound nbt, List<String> tooltip)
    {
        byte explosionType = nbt.getByte("Type");

        if (explosionType >= 0 && explosionType <= 4)
        {
            tooltip.add(StatCollector.translateToLocal("item.fireworksCharge.type." + explosionType).trim());
        }
        else
        {
            tooltip.add(StatCollector.translateToLocal("item.fireworksCharge.type").trim());
        }

        int[] intArray = nbt.getIntArray("Colors");

        if (intArray.length > 0)
        {
            boolean isFirstColor = true;
            String string = "";

            for (int colorValue : intArray)
            {
                if (!isFirstColor)
                {
                    string = string + ", ";
                }

                isFirstColor = false;
                boolean isDyeColor = false;

                for (int index = 0; index < ItemDye.dyeColors.length; index++)
                {
                    if (colorValue == ItemDye.dyeColors[index])
                    {
                        isDyeColor = true;
                        string = string + StatCollector.translateToLocal("item.fireworksCharge." + EnumDyeColor.byDyeDamage(index).getUnlocalizedName());
                        break;
                    }
                }

                if (!isDyeColor)
                {
                    string = string + StatCollector.translateToLocal("item.fireworksCharge.customColor");
                }
            }

            tooltip.add(string);
        }

        int[] fadeColors = nbt.getIntArray("FadeColors");

        if (fadeColors.length > 0)
        {
            boolean isFirstFadeColor = true;
            String fadeColorText = StatCollector.translateToLocal("item.fireworksCharge.fadeTo") + " ";

            for (int fadeColor : fadeColors)
            {
                if (!isFirstFadeColor)
                {
                    fadeColorText = fadeColorText + ", ";
                }

                isFirstFadeColor = false;
                boolean isFadeDyeColor = false;

                for (int fadeDyeIndex = 0; fadeDyeIndex < 16; fadeDyeIndex++)
                {
                    if (fadeColor == ItemDye.dyeColors[fadeDyeIndex])
                    {
                        isFadeDyeColor = true;
                        fadeColorText = fadeColorText + StatCollector.translateToLocal("item.fireworksCharge." + EnumDyeColor.byDyeDamage(fadeDyeIndex).getUnlocalizedName());
                        break;
                    }
                }

                if (!isFadeDyeColor)
                {
                    fadeColorText = fadeColorText + StatCollector.translateToLocal("item.fireworksCharge.customColor");
                }
            }

            tooltip.add(fadeColorText);
        }

        boolean hasTrail = nbt.getBoolean("Trail");

        if (hasTrail)
        {
            tooltip.add(StatCollector.translateToLocal("item.fireworksCharge.trail"));
        }

        boolean hasFlicker = nbt.getBoolean("Flicker");

        if (hasFlicker)
        {
            tooltip.add(StatCollector.translateToLocal("item.fireworksCharge.flicker"));
        }
    }
}
