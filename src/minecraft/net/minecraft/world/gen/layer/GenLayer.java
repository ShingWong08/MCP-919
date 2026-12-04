package net.minecraft.world.gen.layer;

import java.util.concurrent.Callable;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.util.ReportedException;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.ChunkProviderSettings;

public abstract class GenLayer
{
    private long worldGenSeed;
    protected GenLayer parent;
    private long chunkSeed;
    protected long baseSeed;

    public static GenLayer[] initializeAllBiomeGenerators(long seed, WorldType worldType, String string)
    {
        GenLayer genLayer = new GenLayerIsland(1L);
        genLayer = new GenLayerFuzzyZoom(2000L, genLayer);
        genLayer = new GenLayerAddIsland(1L, genLayer);
        genLayer = new GenLayerZoom(2001L, genLayer);
        genLayer = new GenLayerAddIsland(2L, genLayer);
        genLayer = new GenLayerAddIsland(50L, genLayer);
        genLayer = new GenLayerAddIsland(70L, genLayer);
        genLayer = new GenLayerRemoveTooMuchOcean(2L, genLayer);
        genLayer = new GenLayerAddSnow(2L, genLayer);
        genLayer = new GenLayerAddIsland(3L, genLayer);
        genLayer = new GenLayerEdge(2L, genLayer, GenLayerEdge.Mode.COOL_WARM);
        genLayer = new GenLayerEdge(2L, genLayer, GenLayerEdge.Mode.HEAT_ICE);
        genLayer = new GenLayerEdge(3L, genLayer, GenLayerEdge.Mode.SPECIAL);
        genLayer = new GenLayerZoom(2002L, genLayer);
        genLayer = new GenLayerZoom(2003L, genLayer);
        genLayer = new GenLayerAddIsland(4L, genLayer);
        genLayer = new GenLayerAddMushroomIsland(5L, genLayer);
        genLayer = new GenLayerDeepOcean(4L, genLayer);
        genLayer = GenLayerZoom.magnify(1000L, genLayer, 0);
        ChunkProviderSettings chunkProviderSettings = null;
        int biomeSize = 4;
        int riverSize = biomeSize;

        if (worldType == WorldType.CUSTOMIZED && string.length() > 0)
        {
            chunkProviderSettings = ChunkProviderSettings.Factory.jsonToFactory(string).build();
            biomeSize = chunkProviderSettings.biomeSize;
            riverSize = chunkProviderSettings.riverSize;
        }

        if (worldType == WorldType.LARGE_BIOMES)
        {
            biomeSize = 6;
        }

        GenLayer riverLayer = genLayer;
        riverLayer = GenLayerZoom.magnify(1000L, riverLayer, 0);
        riverLayer = new GenLayerRiverInit(100L, riverLayer);
        GenLayer biomeLayer = genLayer;
        biomeLayer = new GenLayerBiome(200L, biomeLayer, worldType, string);
        biomeLayer = GenLayerZoom.magnify(1000L, biomeLayer, 2);
        biomeLayer = new GenLayerBiomeEdge(1000L, biomeLayer);
        GenLayer zoomedRiverInitLayer = riverLayer;
        zoomedRiverInitLayer = GenLayerZoom.magnify(1000L, zoomedRiverInitLayer, 2);
        biomeLayer = new GenLayerHills(1000L, biomeLayer, zoomedRiverInitLayer);
        riverLayer = GenLayerZoom.magnify(1000L, riverLayer, 2);
        riverLayer = GenLayerZoom.magnify(1000L, riverLayer, riverSize);
        riverLayer = new GenLayerRiver(1L, riverLayer);
        riverLayer = new GenLayerSmooth(1000L, riverLayer);
        biomeLayer = new GenLayerRareBiome(1001L, biomeLayer);

        for (int index = 0; index < biomeSize; index++)
        {
            biomeLayer = new GenLayerZoom(1000 + index, biomeLayer);

            if (index == 0)
            {
                biomeLayer = new GenLayerAddIsland(3L, biomeLayer);
            }

            if (index == 1 || biomeSize == 1)
            {
                biomeLayer = new GenLayerShore(1000L, biomeLayer);
            }
        }

        biomeLayer = new GenLayerSmooth(1000L, biomeLayer);
        biomeLayer = new GenLayerRiverMix(100L, biomeLayer, riverLayer);
        GenLayer riverMixLayer = biomeLayer;
        GenLayer voronoiLayer = new GenLayerVoronoiZoom(10L, biomeLayer);
        biomeLayer.initWorldGenSeed(seed);
        voronoiLayer.initWorldGenSeed(seed);
        return new GenLayer[] {biomeLayer, voronoiLayer, riverMixLayer};
    }

    public GenLayer(long baseSeed)
    {
        this.baseSeed = baseSeed;
        this.baseSeed = this.baseSeed * (this.baseSeed * 6364136223846793005L + 1442695040888963407L);
        this.baseSeed += baseSeed;
        this.baseSeed = this.baseSeed * (this.baseSeed * 6364136223846793005L + 1442695040888963407L);
        this.baseSeed += baseSeed;
        this.baseSeed = this.baseSeed * (this.baseSeed * 6364136223846793005L + 1442695040888963407L);
        this.baseSeed += baseSeed;
    }

    public void initWorldGenSeed(long seed)
    {
        this.worldGenSeed = seed;

        if (this.parent != null)
        {
            this.parent.initWorldGenSeed(seed);
        }

        this.worldGenSeed = this.worldGenSeed * (this.worldGenSeed * 6364136223846793005L + 1442695040888963407L);
        this.worldGenSeed = this.worldGenSeed + this.baseSeed;
        this.worldGenSeed = this.worldGenSeed * (this.worldGenSeed * 6364136223846793005L + 1442695040888963407L);
        this.worldGenSeed = this.worldGenSeed + this.baseSeed;
        this.worldGenSeed = this.worldGenSeed * (this.worldGenSeed * 6364136223846793005L + 1442695040888963407L);
        this.worldGenSeed = this.worldGenSeed + this.baseSeed;
    }

    public void initChunkSeed(long cellX, long cellZ)
    {
        this.chunkSeed = this.worldGenSeed;
        this.chunkSeed = this.chunkSeed * (this.chunkSeed * 6364136223846793005L + 1442695040888963407L);
        this.chunkSeed += cellX;
        this.chunkSeed = this.chunkSeed * (this.chunkSeed * 6364136223846793005L + 1442695040888963407L);
        this.chunkSeed += cellZ;
        this.chunkSeed = this.chunkSeed * (this.chunkSeed * 6364136223846793005L + 1442695040888963407L);
        this.chunkSeed += cellX;
        this.chunkSeed = this.chunkSeed * (this.chunkSeed * 6364136223846793005L + 1442695040888963407L);
        this.chunkSeed += cellZ;
    }

    protected int nextInt(int bound)
    {
        int randomValue = (int)((this.chunkSeed >> 24) % bound);

        if (randomValue < 0)
        {
            randomValue += bound;
        }

        this.chunkSeed = this.chunkSeed * (this.chunkSeed * 6364136223846793005L + 1442695040888963407L);
        this.chunkSeed = this.chunkSeed + this.worldGenSeed;
        return randomValue;
    }

    public abstract int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight);

    protected static boolean biomesEqualOrMesaPlateau(int biomeIDA, int biomeIDB)
    {
        if (biomeIDA == biomeIDB)
        {
            return true;
        }

        if (biomeIDA != BiomeGenBase.mesaPlateau_F.biomeID && biomeIDA != BiomeGenBase.mesaPlateau.biomeID)
        {
            final BiomeGenBase biome = BiomeGenBase.getBiome(biomeIDA);
            final BiomeGenBase otherBiome = BiomeGenBase.getBiome(biomeIDB);

            try
            {
                return biome != null && otherBiome != null ? biome.isEqualTo(otherBiome) : false;
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Comparing biomes");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Biomes being compared");
                crashReportCategory.addCrashSection("Biome A ID", biomeIDA);
                crashReportCategory.addCrashSection("Biome B ID", biomeIDB);
                crashReportCategory.addCrashSectionCallable("Biome A", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return String.valueOf(biome);
                    }
                });
                crashReportCategory.addCrashSectionCallable("Biome B", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return String.valueOf(otherBiome);
                    }
                });
                throw new ReportedException(crashReport);
            }
        }
        else
        {
            return biomeIDB == BiomeGenBase.mesaPlateau_F.biomeID || biomeIDB == BiomeGenBase.mesaPlateau.biomeID;
        }
    }

    protected static boolean isBiomeOceanic(int biomeID)
    {
        return biomeID == BiomeGenBase.ocean.biomeID
               || biomeID == BiomeGenBase.deepOcean.biomeID
               || biomeID == BiomeGenBase.frozenOcean.biomeID;
    }

    protected int selectRandom(int... ints)
    {
        return ints[this.nextInt(ints.length)];
    }

    protected int selectModeOrRandom(int topLeft, int topRight, int bottomLeft, int bottomRight)
    {
        if (topRight == bottomLeft && bottomLeft == bottomRight)
        {
            return topRight;
        }
        else if (topLeft == topRight && topLeft == bottomLeft)
        {
            return topLeft;
        }
        else if (topLeft == topRight && topLeft == bottomRight)
        {
            return topLeft;
        }
        else if (topLeft == bottomLeft && topLeft == bottomRight)
        {
            return topLeft;
        }
        else if (topLeft == topRight && bottomLeft != bottomRight)
        {
            return topLeft;
        }
        else if (topLeft == bottomLeft && topRight != bottomRight)
        {
            return topLeft;
        }
        else if (topLeft == bottomRight && topRight != bottomLeft)
        {
            return topLeft;
        }
        else if (topRight == bottomLeft && topLeft != bottomRight)
        {
            return topRight;
        }
        else if (topRight == bottomRight && topLeft != bottomLeft)
        {
            return topRight;
        }
        else
        {
            return bottomLeft == bottomRight && topLeft != topRight ? bottomLeft : this.selectRandom(topLeft, topRight, bottomLeft, bottomRight);
        }
    }
}
