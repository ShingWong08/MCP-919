package net.minecraft.world.gen.layer;

import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.ChunkProviderSettings;

public class GenLayerBiome extends GenLayer
{
    private BiomeGenBase[] warmBiomes = new BiomeGenBase[]
    {
        BiomeGenBase.desert,
        BiomeGenBase.desert,
        BiomeGenBase.desert,
        BiomeGenBase.savanna,
        BiomeGenBase.savanna,
        BiomeGenBase.plains
    };
    private BiomeGenBase[] mediumBiomes = new BiomeGenBase[]
    {
        BiomeGenBase.forest,
        BiomeGenBase.roofedForest,
        BiomeGenBase.extremeHills,
        BiomeGenBase.plains,
        BiomeGenBase.birchForest,
        BiomeGenBase.swampland
    };
    private BiomeGenBase[] coldBiomes = new BiomeGenBase[]
    {
        BiomeGenBase.forest, BiomeGenBase.extremeHills, BiomeGenBase.taiga, BiomeGenBase.plains
    };
    private BiomeGenBase[] iceBiomes = new BiomeGenBase[]
    {
        BiomeGenBase.icePlains, BiomeGenBase.icePlains, BiomeGenBase.icePlains, BiomeGenBase.coldTaiga
    };
    private final ChunkProviderSettings settings;

    public GenLayerBiome(long layerSeed, GenLayer genLayer, WorldType worldType, String string)
    {
        super(layerSeed);
        this.parent = genLayer;

        if (worldType == WorldType.DEFAULT_1_1)
        {
            this.warmBiomes = new BiomeGenBase[]
            {
                BiomeGenBase.desert,
                BiomeGenBase.forest,
                BiomeGenBase.extremeHills,
                BiomeGenBase.swampland,
                BiomeGenBase.plains,
                BiomeGenBase.taiga
            };
            this.settings = null;
        }
        else if (worldType == WorldType.CUSTOMIZED)
        {
            this.settings = ChunkProviderSettings.Factory.jsonToFactory(string).build();
        }
        else
        {
            this.settings = null;
        }
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int[] ints = this.parent.getInts(areaX, areaY, areaWidth, areaHeight);
        int[] intCache = IntCache.getIntCache(areaWidth * areaHeight);

        for (int index = 0; index < areaHeight; index++)
        {
            for (int localX = 0; localX < areaWidth; localX++)
            {
                this.initChunkSeed(localX + areaX, index + areaY);
                int climate = ints[localX + index * areaWidth];
                int specialVariant = (climate & 3840) >> 8;
                climate &= -3841;

                if (this.settings != null && this.settings.fixedBiome >= 0)
                {
                    intCache[localX + index * areaWidth] = this.settings.fixedBiome;
                }
                else if (isBiomeOceanic(climate))
                {
                    intCache[localX + index * areaWidth] = climate;
                }
                else if (climate == BiomeGenBase.mushroomIsland.biomeID)
                {
                    intCache[localX + index * areaWidth] = climate;
                }
                else if (climate == 1)
                {
                    if (specialVariant > 0)
                    {
                        if (this.nextInt(3) == 0)
                        {
                            intCache[localX + index * areaWidth] = BiomeGenBase.mesaPlateau.biomeID;
                        }
                        else
                        {
                            intCache[localX + index * areaWidth] = BiomeGenBase.mesaPlateau_F.biomeID;
                        }
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = this.warmBiomes[this.nextInt(this.warmBiomes.length)].biomeID;
                    }
                }
                else if (climate == 2)
                {
                    if (specialVariant > 0)
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.jungle.biomeID;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = this.mediumBiomes[this.nextInt(this.mediumBiomes.length)].biomeID;
                    }
                }
                else if (climate == 3)
                {
                    if (specialVariant > 0)
                    {
                        intCache[localX + index * areaWidth] = BiomeGenBase.megaTaiga.biomeID;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = this.coldBiomes[this.nextInt(this.coldBiomes.length)].biomeID;
                    }
                }
                else if (climate == 4)
                {
                    intCache[localX + index * areaWidth] = this.iceBiomes[this.nextInt(this.iceBiomes.length)].biomeID;
                }
                else
                {
                    intCache[localX + index * areaWidth] = BiomeGenBase.mushroomIsland.biomeID;
                }
            }
        }

        return intCache;
    }
}
