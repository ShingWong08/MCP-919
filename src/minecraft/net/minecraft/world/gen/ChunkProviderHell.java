package net.minecraft.world.gen;

import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockHelper;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenFire;
import net.minecraft.world.gen.feature.WorldGenGlowStone1;
import net.minecraft.world.gen.feature.WorldGenGlowStone2;
import net.minecraft.world.gen.feature.WorldGenHellLava;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraft.world.gen.feature.WorldGenerator;
import net.minecraft.world.gen.structure.MapGenNetherBridge;

public class ChunkProviderHell implements IChunkProvider
{
    private final World worldObj;

    /** Whether nether fortresses are generated in new chunks. */
    private final boolean generateStructures;
    private final Random hellRNG;
    private double[] slowsandNoise = new double[256];
    private double[] gravelNoise = new double[256];
    private double[] netherrackExclusivityNoise = new double[256];
    private double[] noiseField;
    private final NoiseGeneratorOctaves netherNoiseGen1;
    private final NoiseGeneratorOctaves netherNoiseGen2;
    private final NoiseGeneratorOctaves netherNoiseGen3;
    private final NoiseGeneratorOctaves slowsandGravelNoiseGen;
    private final NoiseGeneratorOctaves netherrackExculsivityNoiseGen;
    public final NoiseGeneratorOctaves netherNoiseGen6;
    public final NoiseGeneratorOctaves netherNoiseGen7;
    private final WorldGenFire fireFeature = new WorldGenFire();
    private final WorldGenGlowStone1 lightGemGen = new WorldGenGlowStone1();
    private final WorldGenGlowStone2 hellPortalGen = new WorldGenGlowStone2();
    private final WorldGenerator quartzGen = new WorldGenMinable(
        Blocks.quartz_ore.getDefaultState(), 14, BlockHelper.forBlock(Blocks.netherrack)
    );
    private final WorldGenHellLava lavaTrapGen = new WorldGenHellLava(Blocks.flowing_lava, true);
    private final WorldGenHellLava hellSpringGen = new WorldGenHellLava(Blocks.flowing_lava, false);
    private final GeneratorBushFeature brownMushroomFeature = new GeneratorBushFeature(Blocks.brown_mushroom);
    private final GeneratorBushFeature redMushroomFeature = new GeneratorBushFeature(Blocks.red_mushroom);
    private final MapGenNetherBridge genNetherBridge = new MapGenNetherBridge();
    private final MapGenBase netherCaveGenerator = new MapGenCavesHell();
    double[] noiseData1;
    double[] noiseData2;
    double[] noiseData3;
    double[] noiseData4;
    double[] noiseData5;

    public ChunkProviderHell(World worldIn, boolean generateStructures, long seed)
    {
        this.worldObj = worldIn;
        this.generateStructures = generateStructures;
        this.hellRNG = new Random(seed);
        this.netherNoiseGen1 = new NoiseGeneratorOctaves(this.hellRNG, 16);
        this.netherNoiseGen2 = new NoiseGeneratorOctaves(this.hellRNG, 16);
        this.netherNoiseGen3 = new NoiseGeneratorOctaves(this.hellRNG, 8);
        this.slowsandGravelNoiseGen = new NoiseGeneratorOctaves(this.hellRNG, 4);
        this.netherrackExculsivityNoiseGen = new NoiseGeneratorOctaves(this.hellRNG, 4);
        this.netherNoiseGen6 = new NoiseGeneratorOctaves(this.hellRNG, 10);
        this.netherNoiseGen7 = new NoiseGeneratorOctaves(this.hellRNG, 16);
        worldIn.setSeaLevel(63);
    }

    /**
     * Fills the chunk primer with netherrack where the interpolated density is positive and with lava below the lava
     * level.
     */
    public void setBlocksInChunk(int chunkX, int chunkZ, ChunkPrimer chunkPrimer)
    {
        int horizontalCells = 4;
        int lavaLevel = this.worldObj.getSeaLevel() / 2 + 1;
        int noiseSizeX = horizontalCells + 1;
        int noiseSizeY = 17;
        int noiseSizeZ = horizontalCells + 1;
        this.noiseField = this.initializeNoiseField(this.noiseField, chunkX * horizontalCells, 0, chunkZ * horizontalCells, noiseSizeX, noiseSizeY, noiseSizeZ);

        for (int index = 0; index < horizontalCells; index++)
        {
            for (int cellZ = 0; cellZ < horizontalCells; cellZ++)
            {
                for (int cellY = 0; cellY < 16; cellY++)
                {
                    double yStepFraction = 0.125;
                    double densityNorthWest = this.noiseField[((index + 0) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 0];
                    double densitySouthWest = this.noiseField[((index + 0) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 0];
                    double densityNorthEast = this.noiseField[((index + 1) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 0];
                    double densitySouthEast = this.noiseField[((index + 1) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 0];
                    double stepNorthWest = (this.noiseField[((index + 0) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 1] - densityNorthWest) * yStepFraction;
                    double stepSouthWest = (this.noiseField[((index + 0) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 1] - densitySouthWest) * yStepFraction;
                    double stepNorthEast = (this.noiseField[((index + 1) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 1] - densityNorthEast) * yStepFraction;
                    double stepSouthEast = (this.noiseField[((index + 1) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 1] - densitySouthEast) * yStepFraction;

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

                            for (int subZ = 0; subZ < 4; subZ++)
                            {
                                IBlockState blockState = null;

                                if (cellY * 8 + subY < lavaLevel)
                                {
                                    blockState = Blocks.lava.getDefaultState();
                                }

                                if (density > 0.0)
                                {
                                    blockState = Blocks.netherrack.getDefaultState();
                                }

                                int x = subX + index * 4;
                                int y = subY + cellY * 8;
                                int z = subZ + cellZ * 4;
                                chunkPrimer.setBlockState(x, y, z, blockState);
                                density += densityStepZ;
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

    /**
     * Places bedrock, soul sand, gravel and lava surface layers over the nether terrain in the chunk primer.
     */
    public void buildSurfaces(int chunkX, int chunkZ, ChunkPrimer chunkPrimer)
    {
        int surfaceLevel = this.worldObj.getSeaLevel() + 1;
        double xScale = 0.03125;
        this.slowsandNoise = this.slowsandGravelNoiseGen.generateNoiseOctaves(this.slowsandNoise, chunkX * 16, chunkZ * 16, 0, 16, 16, 1, xScale, xScale, 1.0);
        this.gravelNoise = this.slowsandGravelNoiseGen.generateNoiseOctaves(this.gravelNoise, chunkX * 16, 109, chunkZ * 16, 16, 1, 16, xScale, 1.0, xScale);
        this.netherrackExclusivityNoise = this.netherrackExculsivityNoiseGen.generateNoiseOctaves(this.netherrackExclusivityNoise, chunkX * 16, chunkZ * 16, 0, 16, 16, 1, xScale * 2.0, xScale * 2.0, xScale * 2.0);

        for (int index = 0; index < 16; index++)
        {
            for (int localX = 0; localX < 16; localX++)
            {
                boolean hasSoulSand = this.slowsandNoise[index + localX * 16] + this.hellRNG.nextDouble() * 0.2 > 0.0;
                boolean hasGravel = this.gravelNoise[index + localX * 16] + this.hellRNG.nextDouble() * 0.2 > 0.0;
                int surfaceDepth = (int)(this.netherrackExclusivityNoise[index + localX * 16] / 3.0 + 3.0 + this.hellRNG.nextDouble() * 0.25);
                int remainingDepth = -1;
                IBlockState defaultState = Blocks.netherrack.getDefaultState();
                IBlockState fillerState = Blocks.netherrack.getDefaultState();

                for (int blockY = 127; blockY >= 0; blockY--)
                {
                    if (blockY < 127 - this.hellRNG.nextInt(5) && blockY > this.hellRNG.nextInt(5))
                    {
                        IBlockState blockState = chunkPrimer.getBlockState(localX, blockY, index);

                        if (blockState.getBlock() == null || blockState.getBlock().getMaterial() == Material.air)
                        {
                            remainingDepth = -1;
                        }
                        else if (blockState.getBlock() == Blocks.netherrack)
                        {
                            if (remainingDepth == -1)
                            {
                                if (surfaceDepth <= 0)
                                {
                                    defaultState = null;
                                    fillerState = Blocks.netherrack.getDefaultState();
                                }
                                else if (blockY >= surfaceLevel - 4 && blockY <= surfaceLevel + 1)
                                {
                                    defaultState = Blocks.netherrack.getDefaultState();
                                    fillerState = Blocks.netherrack.getDefaultState();

                                    if (hasGravel)
                                    {
                                        defaultState = Blocks.gravel.getDefaultState();
                                        fillerState = Blocks.netherrack.getDefaultState();
                                    }

                                    if (hasSoulSand)
                                    {
                                        defaultState = Blocks.soul_sand.getDefaultState();
                                        fillerState = Blocks.soul_sand.getDefaultState();
                                    }
                                }

                                if (blockY < surfaceLevel && (defaultState == null || defaultState.getBlock().getMaterial() == Material.air))
                                {
                                    defaultState = Blocks.lava.getDefaultState();
                                }

                                remainingDepth = surfaceDepth;

                                if (blockY >= surfaceLevel - 1)
                                {
                                    chunkPrimer.setBlockState(localX, blockY, index, defaultState);
                                }
                                else
                                {
                                    chunkPrimer.setBlockState(localX, blockY, index, fillerState);
                                }
                            }
                            else if (remainingDepth > 0)
                            {
                                remainingDepth--;
                                chunkPrimer.setBlockState(localX, blockY, index, fillerState);
                            }
                        }
                    }
                    else
                    {
                        chunkPrimer.setBlockState(localX, blockY, index, Blocks.bedrock.getDefaultState());
                    }
                }
            }
        }
    }

    @Override
    public Chunk provideChunk(int x, int z)
    {
        this.hellRNG.setSeed(x * 341873128712L + z * 132897987541L);
        ChunkPrimer chunkPrimer = new ChunkPrimer();
        this.setBlocksInChunk(x, z, chunkPrimer);
        this.buildSurfaces(x, z, chunkPrimer);
        this.netherCaveGenerator.generate(this, this.worldObj, x, z, chunkPrimer);

        if (this.generateStructures)
        {
            this.genNetherBridge.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        Chunk chunk = new Chunk(this.worldObj, chunkPrimer, x, z);
        BiomeGenBase[] biomeGenBases = this.worldObj.getWorldChunkManager().loadBlockGeneratorData(null, x * 16, z * 16, 16, 16);
        byte[] biomeArray = chunk.getBiomeArray();

        for (int index = 0; index < biomeArray.length; index++)
        {
            biomeArray[index] = (byte)biomeGenBases[index].biomeID;
        }

        chunk.resetRelightChecks();
        return chunk;
    }

    private double[] initializeNoiseField(double[] doubles, int xOffset, int yOffset, int zOffset, int xSize, int ySize, int zSize)
    {
        if (doubles == null)
        {
            doubles = new double[xSize * ySize * zSize];
        }

        double xScale = 684.412;
        double yScale = 2053.236;
        this.noiseData4 = this.netherNoiseGen6.generateNoiseOctaves(this.noiseData4, xOffset, yOffset, zOffset, xSize, 1, zSize, 1.0, 0.0, 1.0);
        this.noiseData5 = this.netherNoiseGen7
                             .generateNoiseOctaves(this.noiseData5, xOffset, yOffset, zOffset, xSize, 1, zSize, 100.0, 0.0, 100.0);
        this.noiseData1 = this.netherNoiseGen3
                             .generateNoiseOctaves(this.noiseData1, xOffset, yOffset, zOffset, xSize, ySize, zSize, xScale / 80.0, yScale / 60.0, xScale / 80.0);
        this.noiseData2 = this.netherNoiseGen1
                             .generateNoiseOctaves(this.noiseData2, xOffset, yOffset, zOffset, xSize, ySize, zSize, xScale, yScale, xScale);
        this.noiseData3 = this.netherNoiseGen2
                             .generateNoiseOctaves(this.noiseData3, xOffset, yOffset, zOffset, xSize, ySize, zSize, xScale, yScale, xScale);
        int noiseIndex = 0;
        double[] heightOffsets = new double[ySize];

        for (int index = 0; index < ySize; index++)
        {
            heightOffsets[index] = Math.cos(index * Math.PI * 6.0 / ySize) * 2.0;
            double edgeDistance = index;

            if (index > ySize / 2)
            {
                edgeDistance = ySize - 1 - index;
            }

            if (edgeDistance < 4.0)
            {
                edgeDistance = 4.0 - edgeDistance;
                heightOffsets[index] -= edgeDistance * edgeDistance * edgeDistance * 10.0;
            }
        }

        for (int noiseX = 0; noiseX < xSize; noiseX++)
        {
            for (int noiseZ = 0; noiseZ < zSize; noiseZ++)
            {
                double bottomSlideLimit = 0.0;

                for (int noiseY = 0; noiseY < ySize; noiseY++)
                {
                    double density = 0.0;
                    double heightOffset = heightOffsets[noiseY];
                    double lowerLimit = this.noiseData2[noiseIndex] / 512.0;
                    double upperLimit = this.noiseData3[noiseIndex] / 512.0;
                    double mainBlend = (this.noiseData1[noiseIndex] / 10.0 + 1.0) / 2.0;

                    if (mainBlend < 0.0)
                    {
                        density = lowerLimit;
                    }
                    else if (mainBlend > 1.0)
                    {
                        density = upperLimit;
                    }
                    else
                    {
                        density = lowerLimit + (upperLimit - lowerLimit) * mainBlend;
                    }

                    density -= heightOffset;

                    if (noiseY > ySize - 4)
                    {
                        double topSlide = (noiseY - (ySize - 4)) / 3.0F;
                        density = density * (1.0 - topSlide) + -10.0 * topSlide;
                    }

                    if (noiseY < bottomSlideLimit)
                    {
                        double bottomSlide = (bottomSlideLimit - noiseY) / 4.0;
                        bottomSlide = MathHelper.clamp_double(bottomSlide, 0.0, 1.0);
                        density = density * (1.0 - bottomSlide) + -10.0 * bottomSlide;
                    }

                    doubles[noiseIndex] = density;
                    noiseIndex++;
                }
            }
        }

        return doubles;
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
        BlockPos blockPos = new BlockPos(x * 16, 0, z * 16);
        ChunkCoordIntPair chunkCoordIntPair = new ChunkCoordIntPair(x, z);
        this.genNetherBridge.generateStructure(this.worldObj, this.hellRNG, chunkCoordIntPair);

        for (int index = 0; index < 8; index++)
        {
            this.hellSpringGen
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16) + 8, this.hellRNG.nextInt(120) + 4, this.hellRNG.nextInt(16) + 8)
            );
        }

        for (int fireAttempt = 0; fireAttempt < this.hellRNG.nextInt(this.hellRNG.nextInt(10) + 1) + 1; fireAttempt++)
        {
            this.fireFeature
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16) + 8, this.hellRNG.nextInt(120) + 4, this.hellRNG.nextInt(16) + 8)
            );
        }

        for (int lightGemAttempt = 0; lightGemAttempt < this.hellRNG.nextInt(this.hellRNG.nextInt(10) + 1); lightGemAttempt++)
        {
            this.lightGemGen
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16) + 8, this.hellRNG.nextInt(120) + 4, this.hellRNG.nextInt(16) + 8)
            );
        }

        for (int glowstoneAttempt = 0; glowstoneAttempt < 10; glowstoneAttempt++)
        {
            this.hellPortalGen
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16) + 8, this.hellRNG.nextInt(128), this.hellRNG.nextInt(16) + 8)
            );
        }

        if (this.hellRNG.nextBoolean())
        {
            this.brownMushroomFeature
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16) + 8, this.hellRNG.nextInt(128), this.hellRNG.nextInt(16) + 8)
            );
        }

        if (this.hellRNG.nextBoolean())
        {
            this.redMushroomFeature
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16) + 8, this.hellRNG.nextInt(128), this.hellRNG.nextInt(16) + 8)
            );
        }

        for (int quartzAttempt = 0; quartzAttempt < 16; quartzAttempt++)
        {
            this.quartzGen
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16), this.hellRNG.nextInt(108) + 10, this.hellRNG.nextInt(16))
            );
        }

        for (int lavaTrapAttempt = 0; lavaTrapAttempt < 16; lavaTrapAttempt++)
        {
            this.lavaTrapGen
            .generate(
                this.worldObj,
                this.hellRNG,
                blockPos.add(this.hellRNG.nextInt(16), this.hellRNG.nextInt(108) + 10, this.hellRNG.nextInt(16))
            );
        }

        BlockFalling.fallInstantly = false;
    }

    @Override
    public boolean populateChunk(IChunkProvider chunkProvider, Chunk chunkIn, int x, int z)
    {
        return false;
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
        return "HellRandomLevelSource";
    }

    @Override
    public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos)
    {
        if (creatureType == EnumCreatureType.MONSTER)
        {
            if (this.genNetherBridge.isInsideStructure(pos))
            {
                return this.genNetherBridge.getSpawnList();
            }

            if (this.genNetherBridge.isPositionInStructure(this.worldObj, pos)
                    && this.worldObj.getBlockState(pos.down()).getBlock() == Blocks.nether_brick)
            {
                return this.genNetherBridge.getSpawnList();
            }
        }

        BiomeGenBase biomeGen = this.worldObj.getBiomeGenForCoords(pos);
        return biomeGen.getSpawnableList(creatureType);
    }

    @Override
    public BlockPos getStrongholdGen(World worldIn, String structureName, BlockPos position)
    {
        return null;
    }

    @Override
    public int getLoadedChunkCount()
    {
        return 0;
    }

    @Override
    public void recreateStructures(Chunk chunkIn, int x, int z)
    {
        this.genNetherBridge.generate(this, this.worldObj, x, z, null);
    }

    @Override
    public Chunk provideChunk(BlockPos blockPosIn)
    {
        return this.provideChunk(blockPosIn.getX() >> 4, blockPosIn.getZ() >> 4);
    }
}
