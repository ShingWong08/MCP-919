package net.minecraft.world.gen;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenDungeons;
import net.minecraft.world.gen.feature.WorldGenLakes;
import net.minecraft.world.gen.structure.MapGenMineshaft;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import net.minecraft.world.gen.structure.MapGenStronghold;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureOceanMonument;

public class ChunkProviderGenerate implements IChunkProvider
{
    private Random rand;

    /**
     * Octave noise generator for the lower limit density noise of the terrain.
     */
    private NoiseGeneratorOctaves lowerLimitNoiseGen;

    /**
     * Octave noise generator for the upper limit density noise of the terrain.
     */
    private NoiseGeneratorOctaves upperLimitNoiseGen;

    /**
     * Octave noise generator for the main noise that blends between the lower and upper limit noise.
     */
    private NoiseGeneratorOctaves mainNoiseGen;

    /**
     * Perlin noise generator that produces the per-column surface depth noise passed to the biomes.
     */
    private NoiseGeneratorPerlin surfaceNoiseGen;
    public NoiseGeneratorOctaves noiseGen5;
    public NoiseGeneratorOctaves noiseGen6;
    public NoiseGeneratorOctaves mobSpawnerNoise;
    private World worldObj;
    private final boolean mapFeaturesEnabled;

    /**
     * The world type of the world being generated, used to stretch heights in AMPLIFIED worlds.
     */
    private WorldType terrainType;

    /**
     * The 5x33x5 terrain density grid that setBlocksInChunk interpolates into stone and water.
     */
    private final double[] densityField;
    private final float[] parabolicField;
    private ChunkProviderSettings settings;
    private Block oceanBlockTmpl = Blocks.water;
    private double[] stoneNoise = new double[256];
    private MapGenBase caveGenerator = new MapGenCaves();
    private MapGenStronghold strongholdGenerator = new MapGenStronghold();
    private MapGenVillage villageGenerator = new MapGenVillage();
    private MapGenMineshaft mineshaftGenerator = new MapGenMineshaft();
    private MapGenScatteredFeature scatteredFeatureGenerator = new MapGenScatteredFeature();
    private MapGenBase ravineGenerator = new MapGenRavine();
    private StructureOceanMonument oceanMonumentGenerator = new StructureOceanMonument();
    private BiomeGenBase[] biomesForGeneration;
    double[] mainNoiseArray;
    double[] lowerLimitNoiseArray;
    double[] upperLimitNoiseArray;
    double[] depthNoiseArray;

    public ChunkProviderGenerate(World worldIn, long seed, boolean generateStructures, String structuresJson)
    {
        this.worldObj = worldIn;
        this.mapFeaturesEnabled = generateStructures;
        this.terrainType = worldIn.getWorldInfo().getTerrainType();
        this.rand = new Random(seed);
        this.lowerLimitNoiseGen = new NoiseGeneratorOctaves(this.rand, 16);
        this.upperLimitNoiseGen = new NoiseGeneratorOctaves(this.rand, 16);
        this.mainNoiseGen = new NoiseGeneratorOctaves(this.rand, 8);
        this.surfaceNoiseGen = new NoiseGeneratorPerlin(this.rand, 4);
        this.noiseGen5 = new NoiseGeneratorOctaves(this.rand, 10);
        this.noiseGen6 = new NoiseGeneratorOctaves(this.rand, 16);
        this.mobSpawnerNoise = new NoiseGeneratorOctaves(this.rand, 8);
        this.densityField = new double[825];
        this.parabolicField = new float[25];

        for (int index = -2; index <= 2; index++)
        {
            for (int offsetZ = -2; offsetZ <= 2; offsetZ++)
            {
                float parabolicWeight = 10.0F / MathHelper.sqrt_float(index * index + offsetZ * offsetZ + 0.2F);
                this.parabolicField[index + 2 + (offsetZ + 2) * 5] = parabolicWeight;
            }
        }

        if (structuresJson != null)
        {
            this.settings = ChunkProviderSettings.Factory.jsonToFactory(structuresJson).build();
            this.oceanBlockTmpl = this.settings.useLavaOceans ? Blocks.lava : Blocks.water;
            worldIn.setSeaLevel(this.settings.seaLevel);
        }
    }

    public void setBlocksInChunk(int x, int z, ChunkPrimer primer)
    {
        this.biomesForGeneration = this.worldObj.getWorldChunkManager().getBiomesForGeneration(this.biomesForGeneration, x * 4 - 2, z * 4 - 2, 10, 10);
        this.generateDensityField(x * 4, 0, z * 4);

        for (int index = 0; index < 4; index++)
        {
            int westRowOffset = index * 5;
            int eastRowOffset = (index + 1) * 5;

            for (int cellZ = 0; cellZ < 4; cellZ++)
            {
                int northWestIndex = (westRowOffset + cellZ) * 33;
                int southWestIndex = (westRowOffset + cellZ + 1) * 33;
                int northEastIndex = (eastRowOffset + cellZ) * 33;
                int southEastIndex = (eastRowOffset + cellZ + 1) * 33;

                for (int cellY = 0; cellY < 32; cellY++)
                {
                    double yStepFraction = 0.125;
                    double densityNorthWest = this.densityField[northWestIndex + cellY];
                    double densitySouthWest = this.densityField[southWestIndex + cellY];
                    double densityNorthEast = this.densityField[northEastIndex + cellY];
                    double densitySouthEast = this.densityField[southEastIndex + cellY];
                    double stepNorthWest = (this.densityField[northWestIndex + cellY + 1] - densityNorthWest) * yStepFraction;
                    double stepSouthWest = (this.densityField[southWestIndex + cellY + 1] - densitySouthWest) * yStepFraction;
                    double stepNorthEast = (this.densityField[northEastIndex + cellY + 1] - densityNorthEast) * yStepFraction;
                    double stepSouthEast = (this.densityField[southEastIndex + cellY + 1] - densitySouthEast) * yStepFraction;

                    for (int subY = 0; subY < 8; subY++)
                    {
                        double xStepFraction = 0.25;
                        double densityNorth = densityNorthWest;
                        double densitySouth = densitySouthWest;
                        double northStepX = (densityNorthEast - densityNorthWest) * xStepFraction;
                        double southStepX = (densitySouthEast - densitySouthWest) * xStepFraction;

                        for (int subX = 0; subX < 4; subX++)
                        {
                            double zStepFraction = 0.25;
                            double density = densityNorth;
                            double densityStepZ = (densitySouth - densityNorth) * zStepFraction;
                            density -= densityStepZ;

                            for (int subZ = 0; subZ < 4; subZ++)
                            {
                                if ((density += densityStepZ) > 0.0)
                                {
                                    primer.setBlockState(index * 4 + subX, cellY * 8 + subY, cellZ * 4 + subZ, Blocks.stone.getDefaultState());
                                }
                                else if (cellY * 8 + subY < this.settings.seaLevel)
                                {
                                    primer.setBlockState(index * 4 + subX, cellY * 8 + subY, cellZ * 4 + subZ, this.oceanBlockTmpl.getDefaultState());
                                }
                            }

                            densityNorth += northStepX;
                            densitySouth += southStepX;
                        }

                        densityNorthWest += stepNorthWest;
                        densitySouthWest += stepSouthWest;
                        densityNorthEast += stepNorthEast;
                        densitySouthEast += stepSouthEast;
                    }
                }
            }
        }
    }

    public void replaceBlocksForBiome(int x, int z, ChunkPrimer primer, BiomeGenBase[] biomeGens)
    {
        double noiseScale = 0.03125;
        this.stoneNoise = this.surfaceNoiseGen.getRegion(this.stoneNoise, x * 16, z * 16, 16, 16, noiseScale * 2.0, noiseScale * 2.0, 1.0);

        for (int index = 0; index < 16; index++)
        {
            for (int localZ = 0; localZ < 16; localZ++)
            {
                BiomeGenBase biomeGenBase = biomeGens[localZ + index * 16];
                biomeGenBase.genTerrainBlocks(
                    this.worldObj, this.rand, primer, x * 16 + index, z * 16 + localZ, this.stoneNoise[localZ + index * 16]
                );
            }
        }
    }

    @Override
    public Chunk provideChunk(int x, int z)
    {
        this.rand.setSeed(x * 341873128712L + z * 132897987541L);
        ChunkPrimer chunkPrimer = new ChunkPrimer();
        this.setBlocksInChunk(x, z, chunkPrimer);
        this.biomesForGeneration = this.worldObj.getWorldChunkManager().loadBlockGeneratorData(this.biomesForGeneration, x * 16, z * 16, 16, 16);
        this.replaceBlocksForBiome(x, z, chunkPrimer, this.biomesForGeneration);

        if (this.settings.useCaves)
        {
            this.caveGenerator.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        if (this.settings.useRavines)
        {
            this.ravineGenerator.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        if (this.settings.useMineShafts && this.mapFeaturesEnabled)
        {
            this.mineshaftGenerator.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        if (this.settings.useVillages && this.mapFeaturesEnabled)
        {
            this.villageGenerator.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        if (this.settings.useStrongholds && this.mapFeaturesEnabled)
        {
            this.strongholdGenerator.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        if (this.settings.useTemples && this.mapFeaturesEnabled)
        {
            this.scatteredFeatureGenerator.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        if (this.settings.useMonuments && this.mapFeaturesEnabled)
        {
            this.oceanMonumentGenerator.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        Chunk chunk = new Chunk(this.worldObj, chunkPrimer, x, z);
        byte[] biomeArray = chunk.getBiomeArray();

        for (int index = 0; index < biomeArray.length; index++)
        {
            biomeArray[index] = (byte)this.biomesForGeneration[index].biomeID;
        }

        chunk.generateSkylightMap();
        return chunk;
    }

    /**
     * Fills the density grid from depth, main and limit noise weighted by the heights of the surrounding biomes.
     */
    private void generateDensityField(int x, int y, int z)
    {
        this.depthNoiseArray = this.noiseGen6
                              .generateNoiseOctaves(
                                  this.depthNoiseArray,
                                  x,
                                  z,
                                  5,
                                  5,
                                  this.settings.depthNoiseScaleX,
                                  this.settings.depthNoiseScaleZ,
                                  this.settings.depthNoiseScaleExponent
                              );
        float coordinateScale = this.settings.coordinateScale;
        float heightScale = this.settings.heightScale;
        this.mainNoiseArray = this.mainNoiseGen
                              .generateNoiseOctaves(
                                  this.mainNoiseArray,
                                  x,
                                  y,
                                  z,
                                  5,
                                  33,
                                  5,
                                  coordinateScale / this.settings.mainNoiseScaleX,
                                  heightScale / this.settings.mainNoiseScaleY,
                                  coordinateScale / this.settings.mainNoiseScaleZ
                              );
        this.lowerLimitNoiseArray = this.lowerLimitNoiseGen.generateNoiseOctaves(this.lowerLimitNoiseArray, x, y, z, 5, 33, 5, coordinateScale, heightScale, coordinateScale);
        this.upperLimitNoiseArray = this.upperLimitNoiseGen.generateNoiseOctaves(this.upperLimitNoiseArray, x, y, z, 5, 33, 5, coordinateScale, heightScale, coordinateScale);
        int unusedCounter = 0;
        int unusedValue = 0;
        int densityIndex = 0;
        int depthIndex = 0;

        for (int index = 0; index < 5; index++)
        {
            for (int noiseZ = 0; noiseZ < 5; noiseZ++)
            {
                float weightedScale = 0.0F;
                float weightedDepth = 0.0F;
                float totalWeight = 0.0F;
                int biomeRadius = 2;
                BiomeGenBase biomeGenBase = this.biomesForGeneration[index + 2 + (noiseZ + 2) * 10];

                for (int biomeOffsetX = -biomeRadius; biomeOffsetX <= biomeRadius; biomeOffsetX++)
                {
                    for (int biomeOffsetZ = -biomeRadius; biomeOffsetZ <= biomeRadius; biomeOffsetZ++)
                    {
                        BiomeGenBase neighborBiome = this.biomesForGeneration[index + biomeOffsetX + 2 + (noiseZ + biomeOffsetZ + 2) * 10];
                        float biomeDepth = this.settings.biomeDepthOffSet + neighborBiome.minHeight * this.settings.biomeDepthWeight;
                        float biomeScale = this.settings.biomeScaleOffset + neighborBiome.maxHeight * this.settings.biomeScaleWeight;

                        if (this.terrainType == WorldType.AMPLIFIED && biomeDepth > 0.0F)
                        {
                            biomeDepth = 1.0F + biomeDepth * 2.0F;
                            biomeScale = 1.0F + biomeScale * 4.0F;
                        }

                        float weight = this.parabolicField[biomeOffsetX + 2 + (biomeOffsetZ + 2) * 5] / (biomeDepth + 2.0F);

                        if (neighborBiome.minHeight > biomeGenBase.minHeight)
                        {
                            weight /= 2.0F;
                        }

                        weightedScale += biomeScale * weight;
                        weightedDepth += biomeDepth * weight;
                        totalWeight += weight;
                    }
                }

                weightedScale /= totalWeight;
                weightedDepth /= totalWeight;
                weightedScale = weightedScale * 0.9F + 0.1F;
                weightedDepth = (weightedDepth * 4.0F - 1.0F) / 8.0F;
                double depthNoise = this.depthNoiseArray[depthIndex] / 8000.0;

                if (depthNoise < 0.0)
                {
                    depthNoise = -depthNoise * 0.3;
                }

                depthNoise = depthNoise * 3.0 - 2.0;

                if (depthNoise < 0.0)
                {
                    depthNoise /= 2.0;

                    if (depthNoise < -1.0)
                    {
                        depthNoise = -1.0;
                    }

                    depthNoise /= 1.4;
                    depthNoise /= 2.0;
                }
                else
                {
                    if (depthNoise > 1.0)
                    {
                        depthNoise = 1.0;
                    }

                    depthNoise /= 8.0;
                }

                depthIndex++;
                double depth = weightedDepth;
                double scale = weightedScale;
                depth += depthNoise * 0.2;
                depth = depth * this.settings.baseSize / 8.0;
                double terrainCenter = this.settings.baseSize + depth * 4.0;

                for (int noiseY = 0; noiseY < 33; noiseY++)
                {
                    double heightFalloff = (noiseY - terrainCenter) * this.settings.stretchY * 128.0 / 256.0 / scale;

                    if (heightFalloff < 0.0)
                    {
                        heightFalloff *= 4.0;
                    }

                    double lowerLimit = this.lowerLimitNoiseArray[densityIndex] / this.settings.lowerLimitScale;
                    double upperLimit = this.upperLimitNoiseArray[densityIndex] / this.settings.upperLimitScale;
                    double mainBlend = (this.mainNoiseArray[densityIndex] / 10.0 + 1.0) / 2.0;
                    double density = MathHelper.denormalizeClamp(lowerLimit, upperLimit, mainBlend) - heightFalloff;

                    if (noiseY > 29)
                    {
                        double topSlide = (noiseY - 29) / 3.0F;
                        density = density * (1.0 - topSlide) + -10.0 * topSlide;
                    }

                    this.densityField[densityIndex] = density;
                    densityIndex++;
                }
            }
        }
    }

    @Override
    public boolean chunkExists(int x, int z)
    {
        return true;
    }

    @Override
    public void populate(IChunkProvider chunkProvider, int x, int z)
    {
        BlockFalling.fallInstantly = true;
        int blockX = x * 16;
        int blockZ = z * 16;
        BlockPos blockPos = new BlockPos(blockX, 0, blockZ);
        BiomeGenBase biomeGen = this.worldObj.getBiomeGenForCoords(blockPos.add(16, 0, 16));
        this.rand.setSeed(this.worldObj.getSeed());
        long seedMultiplierX = this.rand.nextLong() / 2L * 2L + 1L;
        long seedMultiplierZ = this.rand.nextLong() / 2L * 2L + 1L;
        this.rand.setSeed(x * seedMultiplierX + z * seedMultiplierZ ^ this.worldObj.getSeed());
        boolean generatedVillage = false;
        ChunkCoordIntPair chunkCoordIntPair = new ChunkCoordIntPair(x, z);

        if (this.settings.useMineShafts && this.mapFeaturesEnabled)
        {
            this.mineshaftGenerator.generateStructure(this.worldObj, this.rand, chunkCoordIntPair);
        }

        if (this.settings.useVillages && this.mapFeaturesEnabled)
        {
            generatedVillage = this.villageGenerator.generateStructure(this.worldObj, this.rand, chunkCoordIntPair);
        }

        if (this.settings.useStrongholds && this.mapFeaturesEnabled)
        {
            this.strongholdGenerator.generateStructure(this.worldObj, this.rand, chunkCoordIntPair);
        }

        if (this.settings.useTemples && this.mapFeaturesEnabled)
        {
            this.scatteredFeatureGenerator.generateStructure(this.worldObj, this.rand, chunkCoordIntPair);
        }

        if (this.settings.useMonuments && this.mapFeaturesEnabled)
        {
            this.oceanMonumentGenerator.generateStructure(this.worldObj, this.rand, chunkCoordIntPair);
        }

        if (biomeGen != BiomeGenBase.desert
                && biomeGen != BiomeGenBase.desertHills
                && this.settings.useWaterLakes
                && !generatedVillage
                && this.rand.nextInt(this.settings.waterLakeChance) == 0)
        {
            int waterLakeX = this.rand.nextInt(16) + 8;
            int y = this.rand.nextInt(256);
            int waterLakeZ = this.rand.nextInt(16) + 8;
            new WorldGenLakes(Blocks.water).generate(this.worldObj, this.rand, blockPos.add(waterLakeX, y, waterLakeZ));
        }

        if (!generatedVillage && this.rand.nextInt(this.settings.lavaLakeChance / 10) == 0 && this.settings.useLavaLakes)
        {
            int lavaLakeX = this.rand.nextInt(16) + 8;
            int lavaLakeY = this.rand.nextInt(this.rand.nextInt(248) + 8);
            int lavaLakeZ = this.rand.nextInt(16) + 8;

            if (lavaLakeY < this.worldObj.getSeaLevel() || this.rand.nextInt(this.settings.lavaLakeChance / 8) == 0)
            {
                new WorldGenLakes(Blocks.lava).generate(this.worldObj, this.rand, blockPos.add(lavaLakeX, lavaLakeY, lavaLakeZ));
            }
        }

        if (this.settings.useDungeons)
        {
            for (int index = 0; index < this.settings.dungeonChance; index++)
            {
                int dungeonX = this.rand.nextInt(16) + 8;
                int dungeonY = this.rand.nextInt(256);
                int dungeonZ = this.rand.nextInt(16) + 8;
                new WorldGenDungeons().generate(this.worldObj, this.rand, blockPos.add(dungeonX, dungeonY, dungeonZ));
            }
        }

        biomeGen.decorate(this.worldObj, this.rand, new BlockPos(blockX, 0, blockZ));
        SpawnerAnimals.performWorldGenSpawning(this.worldObj, biomeGen, blockX + 8, blockZ + 8, 16, 16, this.rand);
        blockPos = blockPos.add(8, 0, 8);

        for (int offsetX = 0; offsetX < 16; offsetX++)
        {
            for (int offsetZ = 0; offsetZ < 16; offsetZ++)
            {
                BlockPos precipitationHeight = this.worldObj.getPrecipitationHeight(blockPos.add(offsetX, 0, offsetZ));
                BlockPos groundPos = precipitationHeight.down();

                if (this.worldObj.canBlockFreezeWater(groundPos))
                {
                    this.worldObj.setBlockState(groundPos, Blocks.ice.getDefaultState(), 2);
                }

                if (this.worldObj.canSnowAt(precipitationHeight, true))
                {
                    this.worldObj.setBlockState(precipitationHeight, Blocks.snow_layer.getDefaultState(), 2);
                }
            }
        }

        BlockFalling.fallInstantly = false;
    }

    @Override
    public boolean populateChunk(IChunkProvider chunkProvider, Chunk chunkIn, int x, int z)
    {
        boolean generatedMonument = false;

        if (this.settings.useMonuments && this.mapFeaturesEnabled && chunkIn.getInhabitedTime() < 3600L)
        {
            generatedMonument |= this.oceanMonumentGenerator.generateStructure(this.worldObj, this.rand, new ChunkCoordIntPair(x, z));
        }

        return generatedMonument;
    }

    @Override
    public boolean saveChunks(boolean saveAllChunks, IProgressUpdate progressCallback)
    {
        return true;
    }

    @Override
    public void saveExtraData()
    {
    }

    @Override
    public boolean unloadQueuedChunks()
    {
        return false;
    }

    @Override
    public boolean canSave()
    {
        return true;
    }

    @Override
    public String makeString()
    {
        return "RandomLevelSource";
    }

    @Override
    public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos)
    {
        BiomeGenBase biomeGen = this.worldObj.getBiomeGenForCoords(pos);

        if (this.mapFeaturesEnabled)
        {
            if (creatureType == EnumCreatureType.MONSTER && this.scatteredFeatureGenerator.isSwampHut(pos))
            {
                return this.scatteredFeatureGenerator.getScatteredFeatureSpawnList();
            }

            if (creatureType == EnumCreatureType.MONSTER
                    && this.settings.useMonuments
                    && this.oceanMonumentGenerator.isPositionInStructure(this.worldObj, pos))
            {
                return this.oceanMonumentGenerator.getScatteredFeatureSpawnList();
            }
        }

        return biomeGen.getSpawnableList(creatureType);
    }

    @Override
    public BlockPos getStrongholdGen(World worldIn, String structureName, BlockPos position)
    {
        return "Stronghold".equals(structureName) && this.strongholdGenerator != null ? this.strongholdGenerator.getClosestStrongholdPos(worldIn, position) : null;
    }

    @Override
    public int getLoadedChunkCount()
    {
        return 0;
    }

    @Override
    public void recreateStructures(Chunk chunkIn, int x, int z)
    {
        if (this.settings.useMineShafts && this.mapFeaturesEnabled)
        {
            this.mineshaftGenerator.generate(this, this.worldObj, x, z, null);
        }

        if (this.settings.useVillages && this.mapFeaturesEnabled)
        {
            this.villageGenerator.generate(this, this.worldObj, x, z, null);
        }

        if (this.settings.useStrongholds && this.mapFeaturesEnabled)
        {
            this.strongholdGenerator.generate(this, this.worldObj, x, z, null);
        }

        if (this.settings.useTemples && this.mapFeaturesEnabled)
        {
            this.scatteredFeatureGenerator.generate(this, this.worldObj, x, z, null);
        }

        if (this.settings.useMonuments && this.mapFeaturesEnabled)
        {
            this.oceanMonumentGenerator.generate(this, this.worldObj, x, z, null);
        }
    }

    @Override
    public Chunk provideChunk(BlockPos blockPosIn)
    {
        return this.provideChunk(blockPosIn.getX() >> 4, blockPosIn.getZ() >> 4);
    }
}
