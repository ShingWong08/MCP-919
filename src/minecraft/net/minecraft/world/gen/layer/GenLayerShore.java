package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenJungle;
import net.minecraft.world.biome.BiomeGenMesa;

public class GenLayerShore extends GenLayer
{
    public GenLayerShore(long layerSeed, GenLayer genLayer)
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
                int id = ints[localX + 1 + (index + 1) * (areaWidth + 2)];
                BiomeGenBase biome = BiomeGenBase.getBiome(id);

                if (id == BiomeGenBase.mushroomIsland.biomeID)
                {
                    int northOfMushroom = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                    int eastOfMushroom = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                    int westOfMushroom = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                    int southOfMushroom = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];

                    if (northOfMushroom != BiomeGenBase.ocean.biomeID
                            && eastOfMushroom != BiomeGenBase.ocean.biomeID
                            && westOfMushroom != BiomeGenBase.ocean.biomeID
                            && southOfMushroom != BiomeGenBase.ocean.biomeID)
                    {
                        intCache[localX + index * areaWidth] = id;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.mushroomIslandShore.biomeID;
                    }
                }
                else if (biome != null && biome.getBiomeClass() == BiomeGenJungle.class)
                {
                    int northOfJungle = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                    int eastOfJungle = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                    int westOfJungle = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                    int southOfJungle = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];

                    if (!this.isJungleCompatible(northOfJungle) || !this.isJungleCompatible(eastOfJungle) || !this.isJungleCompatible(westOfJungle) || !this.isJungleCompatible(southOfJungle))
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.jungleEdge.biomeID;
                    }
                    else if (!isBiomeOceanic(northOfJungle) && !isBiomeOceanic(eastOfJungle) && !isBiomeOceanic(westOfJungle) && !isBiomeOceanic(southOfJungle))
                    {
                        intCache[localX + index * areaWidth] = id;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.beach.biomeID;
                    }
                }
                else if (id == BiomeGenBase.extremeHills.biomeID
                         || id == BiomeGenBase.extremeHillsPlus.biomeID
                         || id == BiomeGenBase.extremeHillsEdge.biomeID)
                {
                    this.replaceIfNeighborOcean(ints, intCache, localX, index, areaWidth, id, BiomeGenBase.stoneBeach.biomeID);
                }
                else if (biome != null && biome.isSnowyBiome())
                {
                    this.replaceIfNeighborOcean(ints, intCache, localX, index, areaWidth, id, BiomeGenBase.coldBeach.biomeID);
                }
                else if (id == BiomeGenBase.mesa.biomeID || id == BiomeGenBase.mesaPlateau_F.biomeID)
                {
                    int northOfMesa = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                    int eastOfMesa = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                    int westOfMesa = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                    int southOfMesa = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];

                    if (isBiomeOceanic(northOfMesa) || isBiomeOceanic(eastOfMesa) || isBiomeOceanic(westOfMesa) || isBiomeOceanic(southOfMesa))
                    {
                        intCache[localX + index * areaWidth] = id;
                    }
                    else if (this.isMesa(northOfMesa) && this.isMesa(eastOfMesa) && this.isMesa(westOfMesa) && this.isMesa(southOfMesa))
                    {
                        intCache[localX + index * areaWidth] = id;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.desert.biomeID;
                    }
                }
                else if (id != BiomeGenBase.ocean.biomeID
                         && id != BiomeGenBase.deepOcean.biomeID
                         && id != BiomeGenBase.river.biomeID
                         && id != BiomeGenBase.swampland.biomeID)
                {
                    int northOfLand = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                    int eastOfLand = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                    int westOfLand = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                    int southOfLand = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];

                    if (!isBiomeOceanic(northOfLand) && !isBiomeOceanic(eastOfLand) && !isBiomeOceanic(westOfLand) && !isBiomeOceanic(southOfLand))
                    {
                        intCache[localX + index * areaWidth] = id;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.beach.biomeID;
                    }
                }
                else
                {
                    intCache[localX + index * areaWidth] = id;
                }
            }
        }

        return intCache;
    }

    private void replaceIfNeighborOcean(int[] ints, int[] outputInts, int localX, int localZ, int areaWidth, int biomeID, int shoreBiomeID)
    {
        if (isBiomeOceanic(biomeID))
        {
            outputInts[localX + localZ * areaWidth] = biomeID;
        }
        else
        {
            int northBiome = ints[localX + 1 + (localZ + 1 - 1) * (areaWidth + 2)];
            int eastBiome = ints[localX + 1 + 1 + (localZ + 1) * (areaWidth + 2)];
            int westBiome = ints[localX + 1 - 1 + (localZ + 1) * (areaWidth + 2)];
            int southBiome = ints[localX + 1 + (localZ + 1 + 1) * (areaWidth + 2)];

            if (!isBiomeOceanic(northBiome) && !isBiomeOceanic(eastBiome) && !isBiomeOceanic(westBiome) && !isBiomeOceanic(southBiome))
            {
                outputInts[localX + localZ * areaWidth] = biomeID;
            }
            else
            {
                outputInts[localX + localZ * areaWidth] = shoreBiomeID;
            }
        }
    }

    private boolean isJungleCompatible(int id)
    {
        return BiomeGenBase.getBiome(id) != null && BiomeGenBase.getBiome(id).getBiomeClass() == BiomeGenJungle.class
               ? true
               : id == BiomeGenBase.jungleEdge.biomeID
               || id == BiomeGenBase.jungle.biomeID
               || id == BiomeGenBase.jungleHills.biomeID
               || id == BiomeGenBase.forest.biomeID
               || id == BiomeGenBase.taiga.biomeID
               || isBiomeOceanic(id);
    }

    private boolean isMesa(int id)
    {
        return BiomeGenBase.getBiome(id) instanceof BiomeGenMesa;
    }
}
