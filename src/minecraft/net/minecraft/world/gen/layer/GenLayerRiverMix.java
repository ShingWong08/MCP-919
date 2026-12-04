package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;

public class GenLayerRiverMix extends GenLayer
{
    private GenLayer biomePatternGeneratorChain;
    private GenLayer riverPatternGeneratorChain;

    public GenLayerRiverMix(long layerSeed, GenLayer genLayer, GenLayer riverLayer)
    {
        super(layerSeed);
        this.biomePatternGeneratorChain = genLayer;
        this.riverPatternGeneratorChain = riverLayer;
    }

    @Override
    public void initWorldGenSeed(long seed)
    {
        this.biomePatternGeneratorChain.initWorldGenSeed(seed);
        this.riverPatternGeneratorChain.initWorldGenSeed(seed);
        super.initWorldGenSeed(seed);
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int[] ints = this.biomePatternGeneratorChain.getInts(areaX, areaY, areaWidth, areaHeight);
        int[] riverInts = this.riverPatternGeneratorChain.getInts(areaX, areaY, areaWidth, areaHeight);
        int[] intCache = IntCache.getIntCache(areaWidth * areaHeight);

        for (int index = 0; index < areaWidth * areaHeight; index++)
        {
            if (ints[index] == BiomeGenBase.ocean.biomeID || ints[index] == BiomeGenBase.deepOcean.biomeID)
            {
                intCache[index] = ints[index];
            }
            else if (riverInts[index] == BiomeGenBase.river.biomeID)
            {
                if (ints[index] == BiomeGenBase.icePlains.biomeID)
                {
                    intCache[index] = BiomeGenBase.frozenRiver.biomeID;
                }
                else if (ints[index] != BiomeGenBase.mushroomIsland.biomeID && ints[index] != BiomeGenBase.mushroomIslandShore.biomeID)
                {
                    intCache[index] = riverInts[index] & 0xFF;
                }
                else
                {
                    intCache[index] = BiomeGenBase.mushroomIslandShore.biomeID;
                }
            }
            else
            {
                intCache[index] = ints[index];
            }
        }

        return intCache;
    }
}
