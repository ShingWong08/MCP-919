package net.minecraft.potion;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.util.IntegerCache;

public class PotionHelper
{
    public static final String unusedString = null;
    public static final String sugarEffect = "-0+1-2-3&4-4+13";
    public static final String ghastTearEffect = "+0-1-2-3&4-4+13";
    public static final String spiderEyeEffect = "-0-1+2-3&4-4+13";
    public static final String fermentedSpiderEyeEffect = "-0+3-4+13";
    public static final String speckledMelonEffect = "+0-1+2-3&4-4+13";
    public static final String blazePowderEffect = "+0-1-2+3&4-4+13";
    public static final String magmaCreamEffect = "+0+1-2-3&4-4+13";
    public static final String redstoneEffect = "-5+6-7";
    public static final String glowstoneEffect = "+5-6-7";
    public static final String gunpowderEffect = "+14&13-13";
    public static final String goldenCarrotEffect = "-0+1+2-3+13&4-4";
    public static final String pufferfishEffect = "+0-1+2+3+13&4-4";
    public static final String rabbitFootEffect = "+0+1-2+3&4-4+13";
    private static final Map<Integer, String> potionRequirements = Maps.newHashMap();
    private static final Map<Integer, String> potionAmplifiers = Maps.newHashMap();
    private static final Map<Integer, Integer> DATAVALUE_COLORS = Maps.newHashMap();
    private static final String[] potionPrefixes = new String[]
    {
        "potion.prefix.mundane",
        "potion.prefix.uninteresting",
        "potion.prefix.bland",
        "potion.prefix.clear",
        "potion.prefix.milky",
        "potion.prefix.diffuse",
        "potion.prefix.artless",
        "potion.prefix.thin",
        "potion.prefix.awkward",
        "potion.prefix.flat",
        "potion.prefix.bulky",
        "potion.prefix.bungling",
        "potion.prefix.buttered",
        "potion.prefix.smooth",
        "potion.prefix.suave",
        "potion.prefix.debonair",
        "potion.prefix.thick",
        "potion.prefix.elegant",
        "potion.prefix.fancy",
        "potion.prefix.charming",
        "potion.prefix.dashing",
        "potion.prefix.refined",
        "potion.prefix.cordial",
        "potion.prefix.sparkling",
        "potion.prefix.potent",
        "potion.prefix.foul",
        "potion.prefix.odorless",
        "potion.prefix.rank",
        "potion.prefix.harsh",
        "potion.prefix.acrid",
        "potion.prefix.gross",
        "potion.prefix.stinky"
    };

    public static boolean checkFlag(int dataValue, int bitIndex)
    {
        return (dataValue & 1 << bitIndex) != 0;
    }

    private static int isFlagSet(int dataValue, int bitIndex)
    {
        return checkFlag(dataValue, bitIndex) ? 1 : 0;
    }

    private static int isFlagUnset(int dataValue, int bitIndex)
    {
        return checkFlag(dataValue, bitIndex) ? 0 : 1;
    }

    public static int getPotionPrefixIndex(int dataValue)
    {
        return getPotionPrefixIndexFlags(dataValue, 5, 4, 3, 2, 1);
    }

    public static int calcPotionLiquidColor(Collection<PotionEffect> collection)
    {
        int defaultColor = 3694022;

        if (collection != null && !collection.isEmpty())
        {
            float red = 0.0F;
            float green = 0.0F;
            float blue = 0.0F;
            float sampleCount = 0.0F;

            for (PotionEffect potionEffect : collection)
            {
                if (potionEffect.getIsShowParticles())
                {
                    int liquidColor = Potion.potionTypes[potionEffect.getPotionID()].getLiquidColor();

                    for (int index = 0; index <= potionEffect.getAmplifier(); index++)
                    {
                        red += (liquidColor >> 16 & 0xFF) / 255.0F;
                        green += (liquidColor >> 8 & 0xFF) / 255.0F;
                        blue += (liquidColor >> 0 & 0xFF) / 255.0F;
                        sampleCount++;
                    }
                }
            }

            if (sampleCount == 0.0F)
            {
                return 0;
            }

            red = red / sampleCount * 255.0F;
            green = green / sampleCount * 255.0F;
            blue = blue / sampleCount * 255.0F;
            return (int)red << 16 | (int)green << 8 | (int)blue;
        }
        else
        {
            return defaultColor;
        }
    }

    public static boolean getAreAmbient(Collection<PotionEffect> potionEffects)
    {
        for (PotionEffect potionEffect : potionEffects)
        {
            if (!potionEffect.getIsAmbient())
            {
                return false;
            }
        }

        return true;
    }

    public static int getLiquidColor(int dataValue, boolean bypassCache)
    {
        Integer integer = IntegerCache.getInteger(dataValue);

        if (!bypassCache)
        {
            if (DATAVALUE_COLORS.containsKey(integer))
            {
                return DATAVALUE_COLORS.get(integer);
            }

            int color = calcPotionLiquidColor(getPotionEffects(integer, false));
            DATAVALUE_COLORS.put(integer, color);
            return color;
        }
        else
        {
            return calcPotionLiquidColor(getPotionEffects(integer, true));
        }
    }

    public static String getPotionPrefix(int dataValue)
    {
        int potionPrefixIndex = getPotionPrefixIndex(dataValue);
        return potionPrefixes[potionPrefixIndex];
    }

    private static int getPotionEffect(boolean isInverted, boolean hasMultiplier, boolean isNegative, int comparisonType, int operand, int multiplier, int dataValue)
    {
        int effectValue = 0;

        if (isInverted)
        {
            effectValue = isFlagUnset(dataValue, operand);
        }
        else if (comparisonType != -1)
        {
            if (comparisonType == 0 && countSetFlags(dataValue) == operand)
            {
                effectValue = 1;
            }
            else if (comparisonType == 1 && countSetFlags(dataValue) > operand)
            {
                effectValue = 1;
            }
            else if (comparisonType == 2 && countSetFlags(dataValue) < operand)
            {
                effectValue = 1;
            }
        }
        else
        {
            effectValue = isFlagSet(dataValue, operand);
        }

        if (hasMultiplier)
        {
            effectValue *= multiplier;
        }

        if (isNegative)
        {
            effectValue *= -1;
        }

        return effectValue;
    }

    private static int countSetFlags(int flags)
    {
        int setBitCount;

        for (setBitCount = 0; flags > 0; setBitCount++)
        {
            flags &= flags - 1;
        }

        return setBitCount;
    }

    private static int parsePotionEffects(String string, int start, int end, int dataValue)
    {
        if (start < string.length() && end >= 0 && start < end)
        {
            int orIndex = string.indexOf(124, start);

            if (orIndex >= 0 && orIndex < end)
            {
                int orLeftResult = parsePotionEffects(string, start, orIndex - 1, dataValue);

                if (orLeftResult > 0)
                {
                    return orLeftResult;
                }

                int orRightResult = parsePotionEffects(string, orIndex + 1, end, dataValue);
                return orRightResult > 0 ? orRightResult : 0;
            }
            else
            {
                int andIndex = string.indexOf(38, start);

                if (andIndex >= 0 && andIndex < end)
                {
                    int andLeftResult = parsePotionEffects(string, start, andIndex - 1, dataValue);

                    if (andLeftResult <= 0)
                    {
                        return 0;
                    }
                    else
                    {
                        int andRightResult = parsePotionEffects(string, andIndex + 1, end, dataValue);

                        if (andRightResult <= 0)
                        {
                            return 0;
                        }
                        else
                        {
                            return andLeftResult > andRightResult ? andLeftResult : andRightResult;
                        }
                    }
                }
                else
                {
                    boolean readingMultiplier = false;
                    boolean hasMultiplier = false;
                    boolean hasNumber = false;
                    boolean isInverted = false;
                    boolean isNegative = false;
                    int comparisonType = -1;
                    int operand = 0;
                    int multiplier = 0;
                    int total = 0;

                    for (int index = start; index < end; index++)
                    {
                        char character = string.charAt(index);

                        if (character >= '0' && character <= '9')
                        {
                            if (readingMultiplier)
                            {
                                multiplier = character - '0';
                                hasMultiplier = true;
                            }
                            else
                            {
                                operand *= 10;
                                operand += character - '0';
                                hasNumber = true;
                            }
                        }
                        else if (character == '*')
                        {
                            readingMultiplier = true;
                        }
                        else if (character == '!')
                        {
                            if (hasNumber)
                            {
                                total += getPotionEffect(isInverted, hasMultiplier, isNegative, comparisonType, operand, multiplier, dataValue);
                                isInverted = false;
                                isNegative = false;
                                readingMultiplier = false;
                                hasMultiplier = false;
                                hasNumber = false;
                                multiplier = 0;
                                operand = 0;
                                comparisonType = -1;
                            }

                            isInverted = true;
                        }
                        else if (character == '-')
                        {
                            if (hasNumber)
                            {
                                total += getPotionEffect(isInverted, hasMultiplier, isNegative, comparisonType, operand, multiplier, dataValue);
                                isInverted = false;
                                isNegative = false;
                                readingMultiplier = false;
                                hasMultiplier = false;
                                hasNumber = false;
                                multiplier = 0;
                                operand = 0;
                                comparisonType = -1;
                            }

                            isNegative = true;
                        }
                        else if (character != '=' && character != '<' && character != '>')
                        {
                            if (character == '+' && hasNumber)
                            {
                                total += getPotionEffect(isInverted, hasMultiplier, isNegative, comparisonType, operand, multiplier, dataValue);
                                isInverted = false;
                                isNegative = false;
                                readingMultiplier = false;
                                hasMultiplier = false;
                                hasNumber = false;
                                multiplier = 0;
                                operand = 0;
                                comparisonType = -1;
                            }
                        }
                        else
                        {
                            if (hasNumber)
                            {
                                total += getPotionEffect(isInverted, hasMultiplier, isNegative, comparisonType, operand, multiplier, dataValue);
                                isInverted = false;
                                isNegative = false;
                                readingMultiplier = false;
                                hasMultiplier = false;
                                hasNumber = false;
                                multiplier = 0;
                                operand = 0;
                                comparisonType = -1;
                            }

                            if (character == '=')
                            {
                                comparisonType = 0;
                            }
                            else if (character == '<')
                            {
                                comparisonType = 2;
                            }
                            else if (character == '>')
                            {
                                comparisonType = 1;
                            }
                        }
                    }

                    if (hasNumber)
                    {
                        total += getPotionEffect(isInverted, hasMultiplier, isNegative, comparisonType, operand, multiplier, dataValue);
                    }

                    return total;
                }
            }
        }
        else
        {
            return 0;
        }
    }

    public static List<PotionEffect> getPotionEffects(int dataValue, boolean includeUsable)
    {
        List<PotionEffect> list = null;

        for (Potion potion : Potion.potionTypes)
        {
            if (potion != null && (!potion.isUsable() || includeUsable))
            {
                String string = potionRequirements.get(potion.getId());

                if (string != null)
                {
                    int effectDuration = parsePotionEffects(string, 0, string.length(), dataValue);

                    if (effectDuration > 0)
                    {
                        int effectAmplifier = 0;
                        String amplifierRule = potionAmplifiers.get(potion.getId());

                        if (amplifierRule != null)
                        {
                            effectAmplifier = parsePotionEffects(amplifierRule, 0, amplifierRule.length(), dataValue);

                            if (effectAmplifier < 0)
                            {
                                effectAmplifier = 0;
                            }
                        }

                        if (potion.isInstant())
                        {
                            effectDuration = 1;
                        }
                        else
                        {
                            effectDuration = 1200 * (effectDuration * 3 + (effectDuration - 1) * 2);
                            effectDuration >>= effectAmplifier;
                            effectDuration = (int)Math.round(effectDuration * potion.getEffectiveness());

                            if ((dataValue & 16384) != 0)
                            {
                                effectDuration = (int)Math.round(effectDuration * 0.75 + 0.5);
                            }
                        }

                        if (list == null)
                        {
                            list = Lists.newArrayList();
                        }

                        PotionEffect potionEffect = new PotionEffect(potion.getId(), effectDuration, effectAmplifier);

                        if ((dataValue & 16384) != 0)
                        {
                            potionEffect.setSplashPotion(true);
                        }

                        list.add(potionEffect);
                    }
                }
            }
        }

        return list;
    }

    private static int brewBitOperations(int dataValue, int bitIndex, boolean shouldClear, boolean shouldToggle, boolean mustBeSet)
    {
        if (mustBeSet)
        {
            if (!checkFlag(dataValue, bitIndex))
            {
                return 0;
            }
        }
        else if (shouldClear)
        {
            dataValue &= ~(1 << bitIndex);
        }
        else if (shouldToggle)
        {
            if ((dataValue & 1 << bitIndex) == 0)
            {
                dataValue |= 1 << bitIndex;
            }
            else
            {
                dataValue &= ~(1 << bitIndex);
            }
        }
        else
        {
            dataValue |= 1 << bitIndex;
        }

        return dataValue;
    }

    public static int applyIngredient(int dataValue, String string)
    {
        int startIndex = 0;
        int length = string.length();
        boolean hasNumber = false;
        boolean shouldToggle = false;
        boolean shouldClear = false;
        boolean mustBeSet = false;
        int bitIndex = 0;

        for (int index = startIndex; index < length; index++)
        {
            char character = string.charAt(index);

            if (character >= '0' && character <= '9')
            {
                bitIndex *= 10;
                bitIndex += character - '0';
                hasNumber = true;
            }
            else if (character == '!')
            {
                if (hasNumber)
                {
                    dataValue = brewBitOperations(dataValue, bitIndex, shouldClear, shouldToggle, mustBeSet);
                    mustBeSet = false;
                    shouldToggle = false;
                    shouldClear = false;
                    hasNumber = false;
                    bitIndex = 0;
                }

                shouldToggle = true;
            }
            else if (character == '-')
            {
                if (hasNumber)
                {
                    dataValue = brewBitOperations(dataValue, bitIndex, shouldClear, shouldToggle, mustBeSet);
                    mustBeSet = false;
                    shouldToggle = false;
                    shouldClear = false;
                    hasNumber = false;
                    bitIndex = 0;
                }

                shouldClear = true;
            }
            else if (character == '+')
            {
                if (hasNumber)
                {
                    dataValue = brewBitOperations(dataValue, bitIndex, shouldClear, shouldToggle, mustBeSet);
                    mustBeSet = false;
                    shouldToggle = false;
                    shouldClear = false;
                    hasNumber = false;
                    bitIndex = 0;
                }
            }
            else if (character == '&')
            {
                if (hasNumber)
                {
                    dataValue = brewBitOperations(dataValue, bitIndex, shouldClear, shouldToggle, mustBeSet);
                    mustBeSet = false;
                    shouldToggle = false;
                    shouldClear = false;
                    hasNumber = false;
                    bitIndex = 0;
                }

                mustBeSet = true;
            }
        }

        if (hasNumber)
        {
            dataValue = brewBitOperations(dataValue, bitIndex, shouldClear, shouldToggle, mustBeSet);
        }

        return dataValue & 32767;
    }

    public static int getPotionPrefixIndexFlags(int dataValue, int firstBit, int secondBit, int thirdBit, int fourthBit, int fifthBit)
    {
        return (checkFlag(dataValue, firstBit) ? 16 : 0)
               | (checkFlag(dataValue, secondBit) ? 8 : 0)
               | (checkFlag(dataValue, thirdBit) ? 4 : 0)
               | (checkFlag(dataValue, fourthBit) ? 2 : 0)
               | (checkFlag(dataValue, fifthBit) ? 1 : 0);
    }

    static
    {
        potionRequirements.put(Potion.regeneration.getId(), "0 & !1 & !2 & !3 & 0+6");
        potionRequirements.put(Potion.moveSpeed.getId(), "!0 & 1 & !2 & !3 & 1+6");
        potionRequirements.put(Potion.fireResistance.getId(), "0 & 1 & !2 & !3 & 0+6");
        potionRequirements.put(Potion.heal.getId(), "0 & !1 & 2 & !3");
        potionRequirements.put(Potion.poison.getId(), "!0 & !1 & 2 & !3 & 2+6");
        potionRequirements.put(Potion.weakness.getId(), "!0 & !1 & !2 & 3 & 3+6");
        potionRequirements.put(Potion.harm.getId(), "!0 & !1 & 2 & 3");
        potionRequirements.put(Potion.moveSlowdown.getId(), "!0 & 1 & !2 & 3 & 3+6");
        potionRequirements.put(Potion.damageBoost.getId(), "0 & !1 & !2 & 3 & 3+6");
        potionRequirements.put(Potion.nightVision.getId(), "!0 & 1 & 2 & !3 & 2+6");
        potionRequirements.put(Potion.invisibility.getId(), "!0 & 1 & 2 & 3 & 2+6");
        potionRequirements.put(Potion.waterBreathing.getId(), "0 & !1 & 2 & 3 & 2+6");
        potionRequirements.put(Potion.jump.getId(), "0 & 1 & !2 & 3 & 3+6");
        potionAmplifiers.put(Potion.moveSpeed.getId(), "5");
        potionAmplifiers.put(Potion.digSpeed.getId(), "5");
        potionAmplifiers.put(Potion.damageBoost.getId(), "5");
        potionAmplifiers.put(Potion.regeneration.getId(), "5");
        potionAmplifiers.put(Potion.harm.getId(), "5");
        potionAmplifiers.put(Potion.heal.getId(), "5");
        potionAmplifiers.put(Potion.resistance.getId(), "5");
        potionAmplifiers.put(Potion.poison.getId(), "5");
        potionAmplifiers.put(Potion.jump.getId(), "5");
    }
}
