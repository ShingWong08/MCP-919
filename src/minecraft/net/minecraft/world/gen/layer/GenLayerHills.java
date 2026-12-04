package net.minecraft.world.gen.layer;

import net.minecraft.world.biome.BiomeGenBase;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GenLayerHills extends GenLayer
{
    private static final Logger logger = LogManager.getLogger();
    private GenLayer riverLayer;

    public GenLayerHills(long layerSeed, GenLayer genLayer, GenLayer riverLayerIn)
    {
        super(layerSeed);
        this.parent = genLayer;
        this.riverLayer = riverLayerIn;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int[] ints = this.parent.getInts(areaX - 1, areaY - 1, areaWidth + 2, areaHeight + 2);
        int[] riverInts = this.riverLayer.getInts(areaX - 1, areaY - 1, areaWidth + 2, areaHeight + 2);
        int[] intCache = IntCache.getIntCache(areaWidth * areaHeight);

        for (int index = 0; index < areaHeight; index++)
        {
            for (int localX = 0; localX < areaWidth; localX++)
            {
                this.initChunkSeed(localX + areaX, index + areaY);
                int biomeIDA = ints[localX + 1 + (index + 1) * (areaWidth + 2)];
                int riverNoise = riverInts[localX + 1 + (index + 1) * (areaWidth + 2)];
                boolean isMutatedHills = (riverNoise - 2) % 29 == 0;

                if (biomeIDA > 255)
                {
                    logger.debug("old! " + biomeIDA);
                }

                if (biomeIDA != 0 && riverNoise >= 2 && (riverNoise - 2) % 29 == 1 && biomeIDA < 128)
                {
                    if (BiomeGenBase.getBiome(biomeIDA + 128) != null)
                    {
                        intCache[localX + index * areaWidth] = biomeIDA + 128;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = biomeIDA;
                    }
                }
                else if (this.nextInt(3) != 0 && !isMutatedHills)
                {
                    intCache[localX + index * areaWidth] = biomeIDA;
                }
                else
                {
                    int hillsBiomeID = biomeIDA;

                    if (biomeIDA == BiomeGenBase.desert.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.desertHills.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.forest.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.forestHills.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.birchForest.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.birchForestHills.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.roofedForest.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.plains.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.taiga.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.taigaHills.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.megaTaiga.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.megaTaigaHills.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.coldTaiga.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.coldTaigaHills.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.plains.biomeID)
                    {
                        if (this.nextInt(3) == 0)
                        {
                            hillsBiomeID = BiomeGenBase.forestHills.biomeID;
                        }
                        else
                        {
                            hillsBiomeID = BiomeGenBase.forest.biomeID;
                        }
                    }
                    else if (biomeIDA == BiomeGenBase.icePlains.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.iceMountains.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.jungle.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.jungleHills.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.ocean.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.deepOcean.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.extremeHills.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.extremeHillsPlus.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.savanna.biomeID)
                    {
                        hillsBiomeID = BiomeGenBase.savannaPlateau.biomeID;
                    }
                    else if (biomesEqualOrMesaPlateau(biomeIDA, BiomeGenBase.mesaPlateau_F.biomeID))
                    {
                        hillsBiomeID = BiomeGenBase.mesa.biomeID;
                    }
                    else if (biomeIDA == BiomeGenBase.deepOcean.biomeID && this.nextInt(3) == 0)
                    {
                        int plainsOrForestRoll = this.nextInt(2);

                        if (plainsOrForestRoll == 0)
                        {
                            hillsBiomeID = BiomeGenBase.plains.biomeID;
                        }
                        else
                        {
                            hillsBiomeID = BiomeGenBase.forest.biomeID;
                        }
                    }

                    if (isMutatedHills && hillsBiomeID != biomeIDA)
                    {
                        if (BiomeGenBase.getBiome(hillsBiomeID + 128) != null)
                        {
                            hillsBiomeID += 128;
                        }
                        else
                        {
                            hillsBiomeID = biomeIDA;
                        }
                    }

                    if (hillsBiomeID == biomeIDA)
                    {
                        intCache[localX + index * areaWidth] = biomeIDA;
                    }
                    else
                    {
                        int northBiome = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                        int eastBiome = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                        int westBiome = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                        int southBiome = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];
                        int matchingNeighborCount = 0;

                        if (biomesEqualOrMesaPlateau(northBiome, biomeIDA))
                        {
                            matchingNeighborCount++;
                        }

                        if (biomesEqualOrMesaPlateau(eastBiome, biomeIDA))
                        {
                            matchingNeighborCount++;
                        }

                        if (biomesEqualOrMesaPlateau(westBiome, biomeIDA))
                        {
                            matchingNeighborCount++;
                        }

                        if (biomesEqualOrMesaPlateau(southBiome, biomeIDA))
                        {
                            matchingNeighborCount++;
                        }

                        if (matchingNeighborCount >= 3)
                        {
                            intCache[localX + index * areaWidth] = hillsBiomeID;
                        }
                        else
                        {
                            intCache[localX + index * areaWidth] = biomeIDA;
                        }
                    }
                }
            }
        }

        return intCache;
    }
}
