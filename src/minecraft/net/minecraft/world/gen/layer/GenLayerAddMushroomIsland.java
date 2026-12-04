package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;

public class GenLayerAddMushroomIsland extends GenLayer
{
    public GenLayerAddMushroomIsland(long layerSeed, GenLayer genLayer)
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
                int northWestValue = ints[localX + 0 + (index + 0) * parentAreaWidth];
                int northEastValue = ints[localX + 2 + (index + 0) * parentAreaWidth];
                int southWestValue = ints[localX + 0 + (index + 2) * parentAreaWidth];
                int southEastValue = ints[localX + 2 + (index + 2) * parentAreaWidth];
                int centerValue = ints[localX + 1 + (index + 1) * parentAreaWidth];
                this.initChunkSeed(localX + areaX, index + areaY);

                if (centerValue == 0 && northWestValue == 0 && northEastValue == 0 && southWestValue == 0 && southEastValue == 0 && this.nextInt(100) == 0)
                {
                    intCache[localX + index * areaWidth] = BiomeGenBase.mushroomIsland.biomeID;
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
