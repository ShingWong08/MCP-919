package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;

public class GenLayerDeepOcean extends GenLayer
{
    public GenLayerDeepOcean(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed);
        this.parent = genLayer;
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
                int northValue = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                int eastValue = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                int westValue = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                int southValue = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];
                int centerValue = ints[localX + 1 + (index + 1) * parentAreaWidth];
                int oceanNeighborCount = 0;

                if (northValue == 0)
                {
                    oceanNeighborCount++;
                }

                if (eastValue == 0)
                {
                    oceanNeighborCount++;
                }

                if (westValue == 0)
                {
                    oceanNeighborCount++;
                }

                if (southValue == 0)
                {
                    oceanNeighborCount++;
                }

                if (centerValue == 0 && oceanNeighborCount > 3)
                {
                    intCache[localX + index * areaWidth] = BiomeGenBase.deepOcean.biomeID;
                }
                else
                {
                    intCache[localX + index * areaWidth] = centerValue;
                }
            }
        }

        return intCache;
    }
}
