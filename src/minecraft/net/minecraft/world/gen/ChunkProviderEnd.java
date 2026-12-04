package net.minecraft.world.gen;

import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;

public class ChunkProviderEnd implements IChunkProvider
{
    private Random endRNG;
    private NoiseGeneratorOctaves noiseGen1;
    private NoiseGeneratorOctaves noiseGen2;
    private NoiseGeneratorOctaves noiseGen3;
    public NoiseGeneratorOctaves noiseGen4;
    public NoiseGeneratorOctaves noiseGen5;
    private World endWorld;
    private double[] densities;
    private BiomeGenBase[] biomesForGeneration;
    double[] noiseData1;
    double[] noiseData2;
    double[] noiseData3;
    double[] noiseData4;
    double[] noiseData5;

    public ChunkProviderEnd(World worldIn, long seed)
    {
        this.endWorld = worldIn;
        this.endRNG = new Random(seed);
        this.noiseGen1 = new NoiseGeneratorOctaves(this.endRNG, 16);
        this.noiseGen2 = new NoiseGeneratorOctaves(this.endRNG, 16);
        this.noiseGen3 = new NoiseGeneratorOctaves(this.endRNG, 8);
        this.noiseGen4 = new NoiseGeneratorOctaves(this.endRNG, 10);
        this.noiseGen5 = new NoiseGeneratorOctaves(this.endRNG, 16);
    }

    /**
     * Fills the chunk primer with end stone wherever the interpolated density noise is positive.
     */
    public void setBlocksInChunk(int chunkX, int chunkZ, ChunkPrimer chunkPrimer)
    {
        int horizontalCells = 2;
        int noiseSizeX = horizontalCells + 1;
        int noiseSizeY = 33;
        int noiseSizeZ = horizontalCells + 1;
        this.densities = this.initializeNoiseField(this.densities, chunkX * horizontalCells, 0, chunkZ * horizontalCells, noiseSizeX, noiseSizeY, noiseSizeZ);

        for (int index = 0; index < horizontalCells; index++)
        {
            for (int cellZ = 0; cellZ < horizontalCells; cellZ++)
            {
                for (int cellY = 0; cellY < 32; cellY++)
                {
                    double yStepFraction = 0.25;
                    double densityNorthWest = this.densities[((index + 0) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 0];
                    double densitySouthWest = this.densities[((index + 0) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 0];
                    double densityNorthEast = this.densities[((index + 1) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 0];
                    double densitySouthEast = this.densities[((index + 1) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 0];
                    double stepNorthWest = (this.densities[((index + 0) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 1] - densityNorthWest) * yStepFraction;
                    double stepSouthWest = (this.densities[((index + 0) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 1] - densitySouthWest) * yStepFraction;
                    double stepNorthEast = (this.densities[((index + 1) * noiseSizeZ + cellZ + 0) * noiseSizeY + cellY + 1] - densityNorthEast) * yStepFraction;
                    double stepSouthEast = (this.densities[((index + 1) * noiseSizeZ + cellZ + 1) * noiseSizeY + cellY + 1] - densitySouthEast) * yStepFraction;

                    for (int subY = 0; subY < 4; subY++)
                    {
                        double xStepFraction = 0.125;
                        double densityNorth = densityNorthWest;
                        double densitySouth = densitySouthWest;
                        double northStepX = (densityNorthEast - densityNorthWest) * xStepFraction;
                        double southStepX = (densitySouthEast - densitySouthWest) * xStepFraction;

                        for (int subX = 0; subX < 8; subX++)
                        {
                            double zStepFraction = 0.125;
                            double density = densityNorth;
                            double densityStepZ = (densitySouth - densityNorth) * zStepFraction;

                            for (int subZ = 0; subZ < 8; subZ++)
                            {
                                IBlockState blockState = null;

                                if (density > 0.0)
                                {
                                    blockState = Blocks.end_stone.getDefaultState();
                                }

                                int x = subX + index * 8;
                                int y = subY + cellY * 4;
                                int z = subZ + cellZ * 8;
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
     * Replaces exposed stone in the chunk primer with end stone surface and filler layers.
     */
    public void buildSurfaces(ChunkPrimer chunkPrimer)
    {
        for (int index = 0; index < 16; index++)
        {
            for (int localZ = 0; localZ < 16; localZ++)
            {
                int surfaceDepth = 1;
                int remainingDepth = -1;
                IBlockState defaultState = Blocks.end_stone.getDefaultState();
                IBlockState fillerState = Blocks.end_stone.getDefaultState();

                for (int blockY = 127; blockY >= 0; blockY--)
                {
                    IBlockState blockState = chunkPrimer.getBlockState(index, blockY, localZ);

                    if (blockState.getBlock().getMaterial() == Material.air)
                    {
                        remainingDepth = -1;
                    }
                    else if (blockState.getBlock() == Blocks.stone)
                    {
                        if (remainingDepth == -1)
                        {
                            if (surfaceDepth <= 0)
                            {
                                defaultState = Blocks.air.getDefaultState();
                                fillerState = Blocks.end_stone.getDefaultState();
                            }

                            remainingDepth = surfaceDepth;

                            if (blockY >= 0)
                            {
                                chunkPrimer.setBlockState(index, blockY, localZ, defaultState);
                            }
                            else
                            {
                                chunkPrimer.setBlockState(index, blockY, localZ, fillerState);
                            }
                        }
                        else if (remainingDepth > 0)
                        {
                            remainingDepth--;
                            chunkPrimer.setBlockState(index, blockY, localZ, fillerState);
                        }
                    }
                }
            }
        }
    }

    @Override
    public Chunk provideChunk(int x, int z)
    {
        this.endRNG.setSeed(x * 341873128712L + z * 132897987541L);
        ChunkPrimer chunkPrimer = new ChunkPrimer();
        this.biomesForGeneration = this.endWorld.getWorldChunkManager().loadBlockGeneratorData(this.biomesForGeneration, x * 16, z * 16, 16, 16);
        this.setBlocksInChunk(x, z, chunkPrimer);
        this.buildSurfaces(chunkPrimer);
        Chunk chunk = new Chunk(this.endWorld, chunkPrimer, x, z);
        byte[] biomeArray = chunk.getBiomeArray();

        for (int index = 0; index < biomeArray.length; index++)
        {
            biomeArray[index] = (byte)this.biomesForGeneration[index].biomeID;
        }

        chunk.generateSkylightMap();
        return chunk;
    }

    private double[] initializeNoiseField(double[] doubles, int xOffset, int yOffset, int zOffset, int xSize, int ySize, int zSize)
    {
        if (doubles == null)
        {
            doubles = new double[xSize * ySize * zSize];
        }

        double xScale = 684.412;
        double yScale = 684.412;
        this.noiseData4 = this.noiseGen4.generateNoiseOctaves(this.noiseData4, xOffset, zOffset, xSize, zSize, 1.121, 1.121, 0.5);
        this.noiseData5 = this.noiseGen5.generateNoiseOctaves(this.noiseData5, xOffset, zOffset, xSize, zSize, 200.0, 200.0, 0.5);
        xScale *= 2.0;
        this.noiseData1 = this.noiseGen3
                             .generateNoiseOctaves(this.noiseData1, xOffset, yOffset, zOffset, xSize, ySize, zSize, xScale / 80.0, yScale / 160.0, xScale / 80.0);
        this.noiseData2 = this.noiseGen1
                             .generateNoiseOctaves(this.noiseData2, xOffset, yOffset, zOffset, xSize, ySize, zSize, xScale, yScale, xScale);
        this.noiseData3 = this.noiseGen2
                             .generateNoiseOctaves(this.noiseData3, xOffset, yOffset, zOffset, xSize, ySize, zSize, xScale, yScale, xScale);
        int noiseIndex = 0;

        for (int index = 0; index < xSize; index++)
        {
            for (int noiseZ = 0; noiseZ < zSize; noiseZ++)
            {
                float distanceX = (index + xOffset) / 1.0F;
                float distanceZ = (noiseZ + zOffset) / 1.0F;
                float islandFalloff = 100.0F - MathHelper.sqrt_float(distanceX * distanceX + distanceZ * distanceZ) * 8.0F;

                if (islandFalloff > 80.0F)
                {
                    islandFalloff = 80.0F;
                }

                if (islandFalloff < -100.0F)
                {
                    islandFalloff = -100.0F;
                }

                for (int noiseY = 0; noiseY < ySize; noiseY++)
                {
                    double density = 0.0;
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

                    density -= 8.0;
                    density += islandFalloff;
                    int topSlideOffset = 2;

                    if (noiseY > ySize / 2 - topSlideOffset)
                    {
                        double topSlide = (noiseY - (ySize / 2 - topSlideOffset)) / 64.0F;
                        topSlide = MathHelper.clamp_double(topSlide, 0.0, 1.0);
                        density = density * (1.0 - topSlide) + -3000.0 * topSlide;
                    }

                    int bottomSlideHeight = 8;

                    if (noiseY < bottomSlideHeight)
                    {
                        double bottomSlide = (bottomSlideHeight - noiseY) / (bottomSlideHeight - 1.0F);
                        density = density * (1.0 - bottomSlide) + -30.0 * bottomSlide;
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
        this.endWorld.getBiomeGenForCoords(blockPos.add(16, 0, 16)).decorate(this.endWorld, this.endWorld.rand, blockPos);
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
        return "RandomLevelSource";
    }

    @Override
    public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos)
    {
        return this.endWorld.getBiomeGenForCoords(pos).getSpawnableList(creatureType);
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
    }

    @Override
    public Chunk provideChunk(BlockPos blockPosIn)
    {
        return this.provideChunk(blockPosIn.getX() >> 4, blockPosIn.getZ() >> 4);
    }
}
