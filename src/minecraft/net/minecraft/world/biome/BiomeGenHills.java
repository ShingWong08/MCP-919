package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.block.BlockSilverfish;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraft.world.gen.feature.WorldGenTaiga2;
import net.minecraft.world.gen.feature.WorldGenerator;

public class BiomeGenHills extends BiomeGenBase
{
    private WorldGenerator theWorldGenerator = new WorldGenMinable(
        Blocks.monster_egg.getDefaultState().withProperty(BlockSilverfish.VARIANT, BlockSilverfish.EnumType.STONE), 9
    );
    private WorldGenTaiga2 spruceGenerator = new WorldGenTaiga2(false);

    /**
     * Type value for ordinary Extreme Hills, which switches to stone top blocks where the terrain noise is high.
     */
    private int normalType = 0;

    /**
     * Type value for the Extreme Hills+ variant, which has extra trees and keeps grass top blocks.
     */
    private int extraTreesType = 1;

    /**
     * Type value for the mutated Extreme Hills M variant, which uses gravel top blocks at extreme terrain noise values.
     */
    private int mutatedType = 2;
    private int type = this.normalType;

    protected BiomeGenHills(int id, boolean hasExtraTrees)
    {
        super(id);

        if (hasExtraTrees)
        {
            this.theBiomeDecorator.treesPerChunk = 3;
            this.type = this.extraTreesType;
        }
    }

    @Override
    public WorldGenAbstractTree genBigTreeChance(Random rand)
    {
        return rand.nextInt(3) > 0 ? this.spruceGenerator : super.genBigTreeChance(rand);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos)
    {
        super.decorate(worldIn, rand, pos);
        int emeraldOreCount = 3 + rand.nextInt(6);

        for (int index = 0; index < emeraldOreCount; index++)
        {
            int x = rand.nextInt(16);
            int y = rand.nextInt(28) + 4;
            int z = rand.nextInt(16);
            BlockPos blockPos = pos.add(x, y, z);

            if (worldIn.getBlockState(blockPos).getBlock() == Blocks.stone)
            {
                worldIn.setBlockState(blockPos, Blocks.emerald_ore.getDefaultState(), 2);
            }
        }

        for (int silverfishVeinIndex = 0; silverfishVeinIndex < 7; silverfishVeinIndex++)
        {
            int veinX = rand.nextInt(16);
            int veinY = rand.nextInt(64);
            int veinZ = rand.nextInt(16);
            this.theWorldGenerator.generate(worldIn, rand, pos.add(veinX, veinY, veinZ));
        }
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal)
    {
        this.topBlock = Blocks.grass.getDefaultState();
        this.fillerBlock = Blocks.dirt.getDefaultState();

        if ((noiseVal < -1.0 || noiseVal > 2.0) && this.type == this.mutatedType)
        {
            this.topBlock = Blocks.gravel.getDefaultState();
            this.fillerBlock = Blocks.gravel.getDefaultState();
        }
        else if (noiseVal > 1.0 && this.type != this.extraTreesType)
        {
            this.topBlock = Blocks.stone.getDefaultState();
            this.fillerBlock = Blocks.stone.getDefaultState();
        }

        this.generateBiomeTerrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal);
    }

    private BiomeGenHills mutateHills(BiomeGenBase biomeGenBase)
    {
        this.type = this.mutatedType;
        this.setColorWithSecondary(biomeGenBase.color, true);
        this.setBiomeName(biomeGenBase.biomeName + " M");
        this.setHeight(new BiomeGenBase.Height(biomeGenBase.minHeight, biomeGenBase.maxHeight));
        this.setTemperatureRainfall(biomeGenBase.temperature, biomeGenBase.rainfall);
        return this;
    }

    @Override
    protected BiomeGenBase createMutatedBiome(int mutatedBiomeId)
    {
        return new BiomeGenHills(mutatedBiomeId, false).mutateHills(this);
    }
}
