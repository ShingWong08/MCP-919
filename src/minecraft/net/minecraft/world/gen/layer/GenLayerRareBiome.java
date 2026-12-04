package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;

public class GenLayerRareBiome extends GenLayer
{
    public GenLayerRareBiome(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed);
        this.parent = genLayer;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int[] ints = this.parent.getInts(areaX - 1, areaY - 1, areaWidth + 2, areaHeight + 2);
        int[] intCache = IntCache.getIntCache(areaWidth * areaHeight);

        for (int index = 0; index < areaHeight; index++)
        {
            for (int localX = 0; localX < areaWidth; localX++)
            {
                this.initChunkSeed(localX + areaX, index + areaY);
                int biomeID = ints[localX + 1 + (index + 1) * (areaWidth + 2)];

                if (this.nextInt(57) == 0)
                {
                    if (biomeID == BiomeGenBase.plains.biomeID)
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.plains.biomeID + 128;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = biomeID;
                    }
                }
                else
                {
                    intCache[localX + index * areaWidth] = biomeID;
                }
            }
        }

        return intCache;
    }
}
