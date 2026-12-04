package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;

public class GenLayerBiomeEdge extends GenLayer
{
    public GenLayerBiomeEdge(long layerSeed, GenLayer genLayer)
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
                int centerBiome = ints[localX + 1 + (index + 1) * (areaWidth + 2)];

                if (!this.replaceBiomeEdgeIfNecessary(ints, intCache, localX, index, areaWidth, centerBiome, BiomeGenBase.extremeHills.biomeID, BiomeGenBase.extremeHillsEdge.biomeID)
                        && !this.replaceBiomeEdge(ints, intCache, localX, index, areaWidth, centerBiome, BiomeGenBase.mesaPlateau_F.biomeID, BiomeGenBase.mesa.biomeID)
                        && !this.replaceBiomeEdge(ints, intCache, localX, index, areaWidth, centerBiome, BiomeGenBase.mesaPlateau.biomeID, BiomeGenBase.mesa.biomeID)
                        && !this.replaceBiomeEdge(ints, intCache, localX, index, areaWidth, centerBiome, BiomeGenBase.megaTaiga.biomeID, BiomeGenBase.taiga.biomeID))
                {
                    if (centerBiome == BiomeGenBase.desert.biomeID)
                    {
                        int northOfDesert = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                        int eastOfDesert = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                        int westOfDesert = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                        int southOfDesert = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];

                        if (northOfDesert != BiomeGenBase.icePlains.biomeID
                                && eastOfDesert != BiomeGenBase.icePlains.biomeID
                                && westOfDesert != BiomeGenBase.icePlains.biomeID
                                && southOfDesert != BiomeGenBase.icePlains.biomeID)
                        {
                            intCache[localX + index * areaWidth] = centerBiome;
                        }
                        else
                        {
                            intCache[localX + index * areaWidth] = BiomeGenBase.extremeHillsPlus.biomeID;
                        }
                    }
                    else if (centerBiome == BiomeGenBase.swampland.biomeID)
                    {
                        int northOfSwamp = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                        int eastOfSwamp = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                        int westOfSwamp = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                        int southOfSwamp = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];

                        if (northOfSwamp == BiomeGenBase.desert.biomeID
                                || eastOfSwamp == BiomeGenBase.desert.biomeID
                                || westOfSwamp == BiomeGenBase.desert.biomeID
                                || southOfSwamp == BiomeGenBase.desert.biomeID
                                || northOfSwamp == BiomeGenBase.coldTaiga.biomeID
                                || eastOfSwamp == BiomeGenBase.coldTaiga.biomeID
                                || westOfSwamp == BiomeGenBase.coldTaiga.biomeID
                                || southOfSwamp == BiomeGenBase.coldTaiga.biomeID
                                || northOfSwamp == BiomeGenBase.icePlains.biomeID
                                || eastOfSwamp == BiomeGenBase.icePlains.biomeID
                                || westOfSwamp == BiomeGenBase.icePlains.biomeID
                                || southOfSwamp == BiomeGenBase.icePlains.biomeID)
                        {
                            intCache[localX + index * areaWidth] = BiomeGenBase.plains.biomeID;
                        }
                        else if (northOfSwamp != BiomeGenBase.jungle.biomeID
                                 && southOfSwamp != BiomeGenBase.jungle.biomeID
                                 && eastOfSwamp != BiomeGenBase.jungle.biomeID
                                 && westOfSwamp != BiomeGenBase.jungle.biomeID)
                        {
                            intCache[localX + index * areaWidth] = centerBiome;
                        }
                        else
                        {
                            intCache[localX + index * areaWidth] = BiomeGenBase.jungleEdge.biomeID;
                        }
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = centerBiome;
                    }
                }
            }
        }

        return intCache;
    }

    private boolean replaceBiomeEdgeIfNecessary(
        int[] ints, int[] outputInts, int localX, int localZ, int areaWidth, int biomeIDA, int biomeIDB, int edgeBiomeID
    )
    {
        if (!biomesEqualOrMesaPlateau(biomeIDA, biomeIDB))
        {
            return false;
        }

        int northBiome = ints[localX + 1 + (localZ + 1 - 1) * (areaWidth + 2)];
        int eastBiome = ints[localX + 1 + 1 + (localZ + 1) * (areaWidth + 2)];
        int westBiome = ints[localX + 1 - 1 + (localZ + 1) * (areaWidth + 2)];
        int southBiome = ints[localX + 1 + (localZ + 1 + 1) * (areaWidth + 2)];

        if (this.canBiomesBeNeighbors(northBiome, biomeIDB) && this.canBiomesBeNeighbors(eastBiome, biomeIDB) && this.canBiomesBeNeighbors(westBiome, biomeIDB) && this.canBiomesBeNeighbors(southBiome, biomeIDB))
        {
            outputInts[localX + localZ * areaWidth] = biomeIDA;
        }
        else
        {
            outputInts[localX + localZ * areaWidth] = edgeBiomeID;
        }

        return true;
    }

    private boolean replaceBiomeEdge(
        int[] ints, int[] outputInts, int localX, int localZ, int areaWidth, int centerBiomeID, int biomeIDB, int edgeBiomeID
    )
    {
        if (centerBiomeID != biomeIDB)
        {
            return false;
        }

        int biomeIDA = ints[localX + 1 + (localZ + 1 - 1) * (areaWidth + 2)];
        int eastBiome = ints[localX + 1 + 1 + (localZ + 1) * (areaWidth + 2)];
        int westBiome = ints[localX + 1 - 1 + (localZ + 1) * (areaWidth + 2)];
        int southBiome = ints[localX + 1 + (localZ + 1 + 1) * (areaWidth + 2)];

        if (biomesEqualOrMesaPlateau(biomeIDA, biomeIDB) && biomesEqualOrMesaPlateau(eastBiome, biomeIDB) && biomesEqualOrMesaPlateau(westBiome, biomeIDB) && biomesEqualOrMesaPlateau(southBiome, biomeIDB))
        {
            outputInts[localX + localZ * areaWidth] = centerBiomeID;
        }
        else
        {
            outputInts[localX + localZ * areaWidth] = edgeBiomeID;
        }

        return true;
    }

    private boolean canBiomesBeNeighbors(int biomeIDA, int biomeIDB)
    {
        if (biomesEqualOrMesaPlateau(biomeIDA, biomeIDB))
        {
            return true;
        }
        else
        {
            BiomeGenBase biome = BiomeGenBase.getBiome(biomeIDA);
            BiomeGenBase otherBiome = BiomeGenBase.getBiome(biomeIDB);

            if (biome != null && otherBiome != null)
            {
                BiomeGenBase.TempCategory biomegenbase$tempcategory = biome.getTempCategory();
                BiomeGenBase.TempCategory biomegenbase$tempcategory1 = otherBiome.getTempCategory();
                return biomegenbase$tempcategory == biomegenbase$tempcategory1
                       || biomegenbase$tempcategory == BiomeGenBase.TempCategory.MEDIUM
                       || biomegenbase$tempcategory1 == BiomeGenBase.TempCategory.MEDIUM;
            }
            else
            {
                return false;
            }
        }
    }
}
