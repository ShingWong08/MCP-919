package net.minecraft.world.gen.layer;

import com.google.common.collect.Lists;
import java.util.List;

public class IntCache
{
    private static int intCacheSize = 256;
    private static List<int[]> freeSmallArrays = Lists.newArrayList();
    private static List<int[]> inUseSmallArrays = Lists.newArrayList();
    private static List<int[]> freeLargeArrays = Lists.newArrayList();
    private static List<int[]> inUseLargeArrays = Lists.newArrayList();

    public static synchronized int[] getIntCache(int size)
    {
        if (size <= 256)
        {
            if (freeSmallArrays.isEmpty())
            {
                int[] ints = new int[256];
                inUseSmallArrays.add(ints);
                return ints;
            }
            else
            {
                int[] reusedSmallArray = freeSmallArrays.remove(freeSmallArrays.size() - 1);
                inUseSmallArrays.add(reusedSmallArray);
                return reusedSmallArray;
            }
        }
        else if (size > intCacheSize)
        {
            intCacheSize = size;
            freeLargeArrays.clear();
            inUseLargeArrays.clear();
            int[] resizedLargeArray = new int[intCacheSize];
            inUseLargeArrays.add(resizedLargeArray);
            return resizedLargeArray;
        }
        else if (freeLargeArrays.isEmpty())
        {
            int[] newLargeArray = new int[intCacheSize];
            inUseLargeArrays.add(newLargeArray);
            return newLargeArray;
        }
        else
        {
            int[] reusedLargeArray = freeLargeArrays.remove(freeLargeArrays.size() - 1);
            inUseLargeArrays.add(reusedLargeArray);
            return reusedLargeArray;
        }
    }

    public static synchronized void resetIntCache()
    {
        if (!freeLargeArrays.isEmpty())
        {
            freeLargeArrays.remove(freeLargeArrays.size() - 1);
        }

        if (!freeSmallArrays.isEmpty())
        {
            freeSmallArrays.remove(freeSmallArrays.size() - 1);
        }

        freeLargeArrays.addAll(inUseLargeArrays);
        freeSmallArrays.addAll(inUseSmallArrays);
        inUseLargeArrays.clear();
        inUseSmallArrays.clear();
    }

    public static synchronized String getCacheSizes()
    {
        return "cache: "
               + freeLargeArrays.size()
               + ", tcache: "
               + freeSmallArrays.size()
               + ", allocated: "
               + inUseLargeArrays.size()
               + ", tallocated: "
               + inUseSmallArrays.size();
    }
}
