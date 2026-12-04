package net.minecraft.util;

public class IntegerCache
{
    private static final Integer[] CACHE = new Integer[65535];

    public static Integer getInteger(int value)
    {
        return value > 0 && value < CACHE.length ? CACHE[value] : value;
    }

    static
    {
        int cacheIndex = 0;

        for (int index = CACHE.length; cacheIndex < index; cacheIndex++)
        {
            CACHE[cacheIndex] = cacheIndex;
        }
    }
}
