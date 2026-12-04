package net.minecraft.world.biome;

import java.util.Arrays;
import java.util.Random;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockSand;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;

public class BiomeGenMesa extends BiomeGenBase
{
    private IBlockState[] clayBands;
    private long worldSeed;
    private NoiseGeneratorPerlin pillarNoise;
    private NoiseGeneratorPerlin pillarRoofNoise;
    private NoiseGeneratorPerlin clayBandsOffsetNoise;
    private boolean brycePillars;
    private boolean hasForest;

    public BiomeGenMesa(int id, boolean brycePillars, boolean hasForest)
    {
        super(id);
        this.brycePillars = brycePillars;
        this.hasForest = hasForest;
        this.setDisableRain();
        this.setTemperatureRainfall(2.0F, 0.0F);
        this.spawnableCreatureList.clear();
        this.topBlock = Blocks.sand.getDefaultState().withProperty(BlockSand.VARIANT, BlockSand.EnumType.RED_SAND);
        this.fillerBlock = Blocks.stained_hardened_clay.getDefaultState();
        this.theBiomeDecorator.treesPerChunk = -999;
        this.theBiomeDecorator.deadBushPerChunk = 20;
        this.theBiomeDecorator.reedsPerChunk = 3;
        this.theBiomeDecorator.cactiPerChunk = 5;
        this.theBiomeDecorator.flowersPerChunk = 0;
        this.spawnableCreatureList.clear();

        if (hasForest)
        {
            this.theBiomeDecorator.treesPerChunk = 5;
        }
    }

    @Override
    public WorldGenAbstractTree genBigTreeChance(Random rand)
    {
        return this.worldGeneratorTrees;
    }

    @Override
    public int getFoliageColorAtPos(BlockPos pos)
    {
        return 10387789;
    }

    @Override
    public int getGrassColorAtPos(BlockPos pos)
    {
        return 9470285;
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos)
    {
        super.decorate(worldIn, rand, pos);
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal)
    {
        if (this.clayBands == null || this.worldSeed != worldIn.getSeed())
        {
            this.generateBands(worldIn.getSeed());
        }

        if (this.pillarNoise == null || this.pillarRoofNoise == null || this.worldSeed != worldIn.getSeed())
        {
            Random random = new Random(this.worldSeed);
            this.pillarNoise = new NoiseGeneratorPerlin(random, 4);
            this.pillarRoofNoise = new NoiseGeneratorPerlin(random, 1);
        }

        this.worldSeed = worldIn.getSeed();
        double pillarHeight = 0.0;

        if (this.brycePillars)
        {
            int pillarNoiseX = (x & -16) + (z & 15);
            int pillarNoiseZ = (z & -16) + (x & 15);
            double pillarNoiseValue = Math.min(Math.abs(noiseVal), this.pillarNoise.getValue(pillarNoiseX * 0.25, pillarNoiseZ * 0.25));

            if (pillarNoiseValue > 0.0)
            {
                double roofNoiseScale = 0.001953125;
                double roofNoiseValue = Math.abs(this.pillarRoofNoise.getValue(pillarNoiseX * roofNoiseScale, pillarNoiseZ * roofNoiseScale));
                pillarHeight = pillarNoiseValue * pillarNoiseValue * 2.5;
                double maxPillarHeight = Math.ceil(roofNoiseValue * 50.0) + 14.0;

                if (pillarHeight > maxPillarHeight)
                {
                    pillarHeight = maxPillarHeight;
                }

                pillarHeight += 64.0;
            }
        }

        int localX = x & 15;
        int localZ = z & 15;
        int seaLevel = worldIn.getSeaLevel();
        IBlockState defaultState = Blocks.stained_hardened_clay.getDefaultState();
        IBlockState fillerBlock = this.fillerBlock;
        int surfaceDepth = (int)(noiseVal / 3.0 + 3.0 + rand.nextDouble() * 0.25);
        boolean isAlternatePatch = Math.cos(noiseVal / 3.0 * Math.PI) > 0.0;
        int remainingDepth = -1;
        boolean placedTopBlock = false;

        for (int index = 255; index >= 0; index--)
        {
            if (chunkPrimerIn.getBlockState(localZ, index, localX).getBlock().getMaterial() == Material.air && index < (int)pillarHeight)
            {
                chunkPrimerIn.setBlockState(localZ, index, localX, Blocks.stone.getDefaultState());
            }

            if (index <= rand.nextInt(5))
            {
                chunkPrimerIn.setBlockState(localZ, index, localX, Blocks.bedrock.getDefaultState());
            }
            else
            {
                IBlockState blockState = chunkPrimerIn.getBlockState(localZ, index, localX);

                if (blockState.getBlock().getMaterial() == Material.air)
                {
                    remainingDepth = -1;
                }
                else if (blockState.getBlock() == Blocks.stone)
                {
                    if (remainingDepth == -1)
                    {
                        placedTopBlock = false;

                        if (surfaceDepth <= 0)
                        {
                            defaultState = null;
                            fillerBlock = Blocks.stone.getDefaultState();
                        }
                        else if (index >= seaLevel - 4 && index <= seaLevel + 1)
                        {
                            defaultState = Blocks.stained_hardened_clay.getDefaultState();
                            fillerBlock = this.fillerBlock;
                        }

                        if (index < seaLevel && (defaultState == null || defaultState.getBlock().getMaterial() == Material.air))
                        {
                            defaultState = Blocks.water.getDefaultState();
                        }

                        remainingDepth = surfaceDepth + Math.max(0, index - seaLevel);

                        if (index >= seaLevel - 1)
                        {
                            if (!this.hasForest || index <= 86 + surfaceDepth * 2)
                            {
                                if (index > seaLevel + 3 + surfaceDepth)
                                {
                                    IBlockState clayState;

                                    if (index < 64 || index > 127)
                                    {
                                        clayState = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.ORANGE);
                                    }
                                    else if (isAlternatePatch)
                                    {
                                        clayState = Blocks.hardened_clay.getDefaultState();
                                    }
                                    else
                                    {
                                        clayState = this.getBand(x, index, z);
                                    }

                                    chunkPrimerIn.setBlockState(localZ, index, localX, clayState);
                                }
                                else
                                {
                                    chunkPrimerIn.setBlockState(localZ, index, localX, this.topBlock);
                                    placedTopBlock = true;
                                }
                            }
                            else if (isAlternatePatch)
                            {
                                chunkPrimerIn.setBlockState(
                                    localZ, index, localX, Blocks.dirt.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT)
                                );
                            }
                            else
                            {
                                chunkPrimerIn.setBlockState(localZ, index, localX, Blocks.grass.getDefaultState());
                            }
                        }
                        else
                        {
                            chunkPrimerIn.setBlockState(localZ, index, localX, fillerBlock);

                            if (fillerBlock.getBlock() == Blocks.stained_hardened_clay)
                            {
                                chunkPrimerIn.setBlockState(
                                    localZ, index, localX, fillerBlock.getBlock().getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.ORANGE)
                                );
                            }
                        }
                    }
                    else if (remainingDepth > 0)
                    {
                        remainingDepth--;

                        if (placedTopBlock)
                        {
                            chunkPrimerIn.setBlockState(
                                localZ, index, localX, Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.ORANGE)
                            );
                        }
                        else
                        {
                            IBlockState band = this.getBand(x, index, z);
                            chunkPrimerIn.setBlockState(localZ, index, localX, band);
                        }
                    }
                }
            }
        }
    }

    private void generateBands(long seed)
    {
        this.clayBands = new IBlockState[64];
        Arrays.fill(this.clayBands, Blocks.hardened_clay.getDefaultState());
        Random random = new Random(seed);
        this.clayBandsOffsetNoise = new NoiseGeneratorPerlin(random, 1);

        for (int index = 0; index < 64; index++)
        {
            index += random.nextInt(5) + 1;

            if (index < 64)
            {
                this.clayBands[index] = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.ORANGE);
            }
        }

        int yellowBandCount = random.nextInt(4) + 2;

        for (int yellowBand = 0; yellowBand < yellowBandCount; yellowBand++)
        {
            int yellowBandWidth = random.nextInt(3) + 1;
            int yellowBandStart = random.nextInt(64);

            for (int yellowOffset = 0; yellowBandStart + yellowOffset < 64 && yellowOffset < yellowBandWidth; yellowOffset++)
            {
                this.clayBands[yellowBandStart + yellowOffset] = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.YELLOW);
            }
        }

        int brownBandCount = random.nextInt(4) + 2;

        for (int brownBand = 0; brownBand < brownBandCount; brownBand++)
        {
            int brownBandWidth = random.nextInt(3) + 2;
            int brownBandStart = random.nextInt(64);

            for (int brownOffset = 0; brownBandStart + brownOffset < 64 && brownOffset < brownBandWidth; brownOffset++)
            {
                this.clayBands[brownBandStart + brownOffset] = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BROWN);
            }
        }

        int redBandCount = random.nextInt(4) + 2;

        for (int redBand = 0; redBand < redBandCount; redBand++)
        {
            int redBandWidth = random.nextInt(3) + 1;
            int redBandStart = random.nextInt(64);

            for (int redOffset = 0; redBandStart + redOffset < 64 && redOffset < redBandWidth; redOffset++)
            {
                this.clayBands[redBandStart + redOffset] = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.RED);
            }
        }

        int whiteBandCount = random.nextInt(3) + 3;
        int whiteBandPosition = 0;

        for (int whiteBand = 0; whiteBand < whiteBandCount; whiteBand++)
        {
            int whiteBandWidth = 1;
            whiteBandPosition += random.nextInt(16) + 4;

            for (int whiteOffset = 0; whiteBandPosition + whiteOffset < 64 && whiteOffset < whiteBandWidth; whiteOffset++)
            {
                this.clayBands[whiteBandPosition + whiteOffset] = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.WHITE);

                if (whiteBandPosition + whiteOffset > 1 && random.nextBoolean())
                {
                    this.clayBands[whiteBandPosition + whiteOffset - 1] = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.SILVER);
                }

                if (whiteBandPosition + whiteOffset < 63 && random.nextBoolean())
                {
                    this.clayBands[whiteBandPosition + whiteOffset + 1] = Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.SILVER);
                }
            }
        }
    }

    private IBlockState getBand(int blockX, int blockY, int blockZ)
    {
        int bandOffset = (int)Math.round(this.clayBandsOffsetNoise.getValue(blockX * 1.0 / 512.0, blockX * 1.0 / 512.0) * 2.0);
        return this.clayBands[(blockY + bandOffset + 64) % 64];
    }

    @Override
    protected BiomeGenBase createMutatedBiome(int mutatedBiomeId)
    {
        boolean isBryceVariant = this.biomeID == BiomeGenBase.mesa.biomeID;
        BiomeGenMesa biomeGenMesa = new BiomeGenMesa(mutatedBiomeId, isBryceVariant, this.hasForest);

        if (!isBryceVariant)
        {
            biomeGenMesa.setHeight(height_LowHills);
            biomeGenMesa.setBiomeName(this.biomeName + " M");
        }
        else
        {
            biomeGenMesa.setBiomeName(this.biomeName + " (Bryce)");
        }

        biomeGenMesa.setColorWithSecondary(this.color, true);
        return biomeGenMesa;
    }
}
