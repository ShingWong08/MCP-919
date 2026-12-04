package net.minecraft.world.biome;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ReportedException;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.IntCache;

public class WorldChunkManager
{
    private GenLayer genBiomes;
    private GenLayer biomeIndexLayer;
    private BiomeCache biomeCache = new BiomeCache(this);
    private List<BiomeGenBase> biomesToSpawnIn;
    private String generatorOptions = "";

    protected WorldChunkManager()
    {
        this.biomesToSpawnIn = Lists.newArrayList();
        this.biomesToSpawnIn.add(BiomeGenBase.forest);
        this.biomesToSpawnIn.add(BiomeGenBase.plains);
        this.biomesToSpawnIn.add(BiomeGenBase.taiga);
        this.biomesToSpawnIn.add(BiomeGenBase.taigaHills);
        this.biomesToSpawnIn.add(BiomeGenBase.forestHills);
        this.biomesToSpawnIn.add(BiomeGenBase.jungle);
        this.biomesToSpawnIn.add(BiomeGenBase.jungleHills);
    }

    public WorldChunkManager(long seed, WorldType worldTypeIn, String options)
    {
        this();
        this.generatorOptions = options;
        GenLayer[] genLayers = GenLayer.initializeAllBiomeGenerators(seed, worldTypeIn, options);
        this.genBiomes = genLayers[0];
        this.biomeIndexLayer = genLayers[1];
    }

    public WorldChunkManager(World worldIn)
    {
        this(worldIn.getSeed(), worldIn.getWorldInfo().getTerrainType(), worldIn.getWorldInfo().getGeneratorOptions());
    }

    public List<BiomeGenBase> getBiomesToSpawnIn()
    {
        return this.biomesToSpawnIn;
    }

    public BiomeGenBase getBiomeGenerator(BlockPos pos)
    {
        return this.getBiomeGenerator(pos, null);
    }

    public BiomeGenBase getBiomeGenerator(BlockPos pos, BiomeGenBase biomeGenBaseIn)
    {
        return this.biomeCache.getBiome(pos.getX(), pos.getZ(), biomeGenBaseIn);
    }

    public float[] getRainfall(float[] listToReuse, int x, int z, int width, int length)
    {
        IntCache.resetIntCache();

        if (listToReuse == null || listToReuse.length < width * length)
        {
            listToReuse = new float[width * length];
        }

        int[] ints = this.biomeIndexLayer.getInts(x, z, width, length);

        for (int index = 0; index < width * length; index++)
        {
            try
            {
                float rainfall = BiomeGenBase.getBiomeFromBiomeList(ints[index], BiomeGenBase.DEFAULT).getIntRainfall() / 65536.0F;

                if (rainfall > 1.0F)
                {
                    rainfall = 1.0F;
                }

                listToReuse[index] = rainfall;
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Invalid Biome id");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("DownfallBlock");
                crashReportCategory.addCrashSection("biome id", index);
                crashReportCategory.addCrashSection("downfalls[] size", listToReuse.length);
                crashReportCategory.addCrashSection("x", x);
                crashReportCategory.addCrashSection("z", z);
                crashReportCategory.addCrashSection("w", width);
                crashReportCategory.addCrashSection("h", length);
                throw new ReportedException(crashReport);
            }
        }

        return listToReuse;
    }

    public float getTemperatureAtHeight(float temperature, int height)
    {
        return temperature;
    }

    public BiomeGenBase[] getBiomesForGeneration(BiomeGenBase[] biomes, int x, int z, int width, int height)
    {
        IntCache.resetIntCache();

        if (biomes == null || biomes.length < width * height)
        {
            biomes = new BiomeGenBase[width * height];
        }

        int[] ints = this.genBiomes.getInts(x, z, width, height);

        try
        {
            for (int index = 0; index < width * height; index++)
            {
                biomes[index] = BiomeGenBase.getBiomeFromBiomeList(ints[index], BiomeGenBase.DEFAULT);
            }

            return biomes;
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Invalid Biome id");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("RawBiomeBlock");
            crashReportCategory.addCrashSection("biomes[] size", biomes.length);
            crashReportCategory.addCrashSection("x", x);
            crashReportCategory.addCrashSection("z", z);
            crashReportCategory.addCrashSection("w", width);
            crashReportCategory.addCrashSection("h", height);
            throw new ReportedException(crashReport);
        }
    }

    public BiomeGenBase[] loadBlockGeneratorData(BiomeGenBase[] oldBiomeList, int x, int z, int width, int depth)
    {
        return this.getBiomeGenAt(oldBiomeList, x, z, width, depth, true);
    }

    public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] listToReuse, int x, int z, int width, int length, boolean cacheFlag)
    {
        IntCache.resetIntCache();

        if (listToReuse == null || listToReuse.length < width * length)
        {
            listToReuse = new BiomeGenBase[width * length];
        }

        if (cacheFlag && width == 16 && length == 16 && (x & 15) == 0 && (z & 15) == 0)
        {
            BiomeGenBase[] cachedBiomes = this.biomeCache.getCachedBiomes(x, z);
            System.arraycopy(cachedBiomes, 0, listToReuse, 0, width * length);
            return listToReuse;
        }

        int[] ints = this.biomeIndexLayer.getInts(x, z, width, length);

        for (int index = 0; index < width * length; index++)
        {
            listToReuse[index] = BiomeGenBase.getBiomeFromBiomeList(ints[index], BiomeGenBase.DEFAULT);
        }

        return listToReuse;
    }

    public boolean areBiomesViable(int x, int z, int radius, List<BiomeGenBase> allowed)
    {
        IntCache.resetIntCache();
        int areaX = x - radius >> 2;
        int areaY = z - radius >> 2;
        int maxAreaX = x + radius >> 2;
        int maxAreaZ = z + radius >> 2;
        int areaWidth = maxAreaX - areaX + 1;
        int areaHeight = maxAreaZ - areaY + 1;
        int[] ints = this.genBiomes.getInts(areaX, areaY, areaWidth, areaHeight);

        try
        {
            for (int index = 0; index < areaWidth * areaHeight; index++)
            {
                BiomeGenBase biome = BiomeGenBase.getBiome(ints[index]);

                if (!allowed.contains(biome))
                {
                    return false;
                }
            }

            return true;
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Invalid Biome id");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Layer");
            crashReportCategory.addCrashSection("Layer", this.genBiomes.toString());
            crashReportCategory.addCrashSection("x", x);
            crashReportCategory.addCrashSection("z", z);
            crashReportCategory.addCrashSection("radius", radius);
            crashReportCategory.addCrashSection("allowed", allowed);
            throw new ReportedException(crashReport);
        }
    }

    public BlockPos findBiomePosition(int x, int z, int range, List<BiomeGenBase> biomes, Random random)
    {
        IntCache.resetIntCache();
        int areaX = x - range >> 2;
        int areaY = z - range >> 2;
        int maxAreaX = x + range >> 2;
        int maxAreaZ = z + range >> 2;
        int areaWidth = maxAreaX - areaX + 1;
        int areaHeight = maxAreaZ - areaY + 1;
        int[] ints = this.genBiomes.getInts(areaX, areaY, areaWidth, areaHeight);
        BlockPos blockPos = null;
        int matchCount = 0;

        for (int index = 0; index < areaWidth * areaHeight; index++)
        {
            int blockX = areaX + index % areaWidth << 2;
            int blockZ = areaY + index / areaWidth << 2;
            BiomeGenBase biome = BiomeGenBase.getBiome(ints[index]);

            if (biomes.contains(biome) && (blockPos == null || random.nextInt(matchCount + 1) == 0))
            {
                blockPos = new BlockPos(blockX, 0, blockZ);
                matchCount++;
            }
        }

        return blockPos;
    }

    public void cleanupCache()
    {
        this.biomeCache.cleanupCache();
    }
}
