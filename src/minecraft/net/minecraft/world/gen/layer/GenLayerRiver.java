package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;

public class GenLayerRiver extends GenLayer
{
    public GenLayerRiver(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed);
        super.parent = genLayer;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int parentAreaX = areaX - 1;
        int parentAreaY = areaY - 1;
        int parentAreaWidth = areaWidth + 2;
        int parentAreaHeight = areaHeight + 2;
        int[] ints = this.parent.getInts(parentAreaX, parentAreaY, parentAreaWidth, parentAreaHeight);
        int[] intCache = IntCache.getIntCache(areaWidth * areaHeight);

        for (int index = 0; index < areaHeight; index++)
        {
            for (int localX = 0; localX < areaWidth; localX++)
            {
                int westValue = this.riverFilter(ints[localX + 0 + (index + 1) * parentAreaWidth]);
                int eastValue = this.riverFilter(ints[localX + 2 + (index + 1) * parentAreaWidth]);
                int northValue = this.riverFilter(ints[localX + 1 + (index + 0) * parentAreaWidth]);
                int southValue = this.riverFilter(ints[localX + 1 + (index + 2) * parentAreaWidth]);
                int centerValue = this.riverFilter(ints[localX + 1 + (index + 1) * parentAreaWidth]);

                if (centerValue == westValue && centerValue == northValue && centerValue == eastValue && centerValue == southValue)
                {
                    intCache[localX + index * areaWidth] = -1;
                }
                else
                {
                    intCache[localX + index * areaWidth] = BiomeGenBase.river.biomeID;
                }
            }
        }

        return intCache;
    }

    private int riverFilter(int riverInitValue)
    {
        return riverInitValue >= 2 ? 2 + (riverInitValue & 1) : riverInitValue;
    }
}
