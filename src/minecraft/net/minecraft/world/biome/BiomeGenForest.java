package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFlower;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenBigMushroom;
import net.minecraft.world.gen.feature.WorldGenCanopyTree;
import net.minecraft.world.gen.feature.WorldGenForest;

public class BiomeGenForest extends BiomeGenBase
{
    private int type;
    protected static final WorldGenForest SUPER_BIRCH_TREE = new WorldGenForest(false, true);
    protected static final WorldGenForest BIRCH_TREE = new WorldGenForest(false, false);
    protected static final WorldGenCanopyTree ROOF_TREE = new WorldGenCanopyTree(false);

    public BiomeGenForest(int id, int type)
    {
        super(id);
        this.type = type;
        this.theBiomeDecorator.treesPerChunk = 10;
        this.theBiomeDecorator.grassPerChunk = 2;

        if (this.type == 1)
        {
            this.theBiomeDecorator.treesPerChunk = 6;
            this.theBiomeDecorator.flowersPerChunk = 100;
            this.theBiomeDecorator.grassPerChunk = 1;
        }

        this.setFillerBlockMetadata(5159473);
        this.setTemperatureRainfall(0.7F, 0.8F);

        if (this.type == 2)
        {
            this.secondaryColor = 353825;
            this.color = 3175492;
            this.setTemperatureRainfall(0.6F, 0.6F);
        }

        if (this.type == 0)
        {
            this.spawnableCreatureList.add(new BiomeGenBase.SpawnListEntry(EntityWolf.class, 5, 4, 4));
        }

        if (this.type == 3)
        {
            this.theBiomeDecorator.treesPerChunk = -999;
        }
    }

    @Override

    /**
     * Sets the biome color and its secondary color, darkening the secondary color to half brightness when the flag is
     * set, and returns this biome.
     */
    protected BiomeGenBase setColorWithSecondary(int colorIn, boolean darkenSecondary)
    {
        if (this.type == 2)
        {
            this.secondaryColor = 353825;
            this.color = colorIn;

            if (darkenSecondary)
            {
                this.secondaryColor = (this.secondaryColor & 16711422) >> 1;
            }

            return this;
        }
        else
        {
            return super.setColorWithSecondary(colorIn, darkenSecondary);
        }
    }

    @Override
    public WorldGenAbstractTree genBigTreeChance(Random rand)
    {
        if (this.type == 3 && rand.nextInt(3) > 0)
        {
            return ROOF_TREE;
        }
        else
        {
            return this.type != 2 && rand.nextInt(5) != 0 ? this.worldGeneratorTrees : BIRCH_TREE;
        }
    }

    @Override
    public BlockFlower.EnumFlowerType pickRandomFlower(Random rand, BlockPos pos)
    {
        if (this.type == 1)
        {
            double flowerNoise = MathHelper.clamp_double(
                            (1.0 + GRASS_COLOR_NOISE.getValue(pos.getX() / 48.0, pos.getZ() / 48.0)) / 2.0, 0.0, 0.9999
                        );
            BlockFlower.EnumFlowerType blockflower$enumflowertype = BlockFlower.EnumFlowerType.values()[(int)(flowerNoise * BlockFlower.EnumFlowerType.values().length)];
            return blockflower$enumflowertype == BlockFlower.EnumFlowerType.BLUE_ORCHID ? BlockFlower.EnumFlowerType.POPPY : blockflower$enumflowertype;
        }
        else
        {
            return super.pickRandomFlower(rand, pos);
        }
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos)
    {
        if (this.type == 3)
        {
            for (int index = 0; index < 4; index++)
            {
                for (int gridZ = 0; gridZ < 4; gridZ++)
                {
                    int x = index * 4 + 1 + 8 + rand.nextInt(3);
                    int z = gridZ * 4 + 1 + 8 + rand.nextInt(3);
                    BlockPos height = worldIn.getHeight(pos.add(x, 0, z));

                    if (rand.nextInt(20) == 0)
                    {
                        WorldGenBigMushroom worldGenBigMushroom = new WorldGenBigMushroom();
                        worldGenBigMushroom.generate(worldIn, rand, height);
                    }
                    else
                    {
                        WorldGenAbstractTree worldGenAbstractTree = this.genBigTreeChance(rand);
                        worldGenAbstractTree.setDecorationDefaults();

                        if (worldGenAbstractTree.generate(worldIn, rand, height))
                        {
                            worldGenAbstractTree.generateSaplings(worldIn, rand, height);
                        }
                    }
                }
            }
        }

        int doublePlantCount = rand.nextInt(5) - 3;

        if (this.type == 1)
        {
            doublePlantCount += 2;
        }

        for (int doublePlantIndex = 0; doublePlantIndex < doublePlantCount; doublePlantIndex++)
        {
            int plantTypeRoll = rand.nextInt(3);

            if (plantTypeRoll == 0)
            {
                DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.SYRINGA);
            }
            else if (plantTypeRoll == 1)
            {
                DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.ROSE);
            }
            else if (plantTypeRoll == 2)
            {
                DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.PAEONIA);
            }

            for (int placementAttempt = 0; placementAttempt < 5; placementAttempt++)
            {
                int plantX = rand.nextInt(16) + 8;
                int plantZ = rand.nextInt(16) + 8;
                int y = rand.nextInt(worldIn.getHeight(pos.add(plantX, 0, plantZ)).getY() + 32);

                if (DOUBLE_PLANT_GENERATOR.generate(worldIn, rand, new BlockPos(pos.getX() + plantX, y, pos.getZ() + plantZ)))
                {
                    break;
                }
            }
        }

        super.decorate(worldIn, rand, pos);
    }

    @Override
    public int getGrassColorAtPos(BlockPos pos)
    {
        int grassColorAtPos = super.getGrassColorAtPos(pos);
        return this.type == 3 ? (grassColorAtPos & 16711422) + 2634762 >> 1 : grassColorAtPos;
    }

    @Override
    protected BiomeGenBase createMutatedBiome(int mutatedBiomeId)
    {
        if (this.biomeID == BiomeGenBase.forest.biomeID)
        {
            BiomeGenForest biomeGenForest = new BiomeGenForest(mutatedBiomeId, 1);
            biomeGenForest.setHeight(new BiomeGenBase.Height(this.minHeight, this.maxHeight + 0.2F));
            biomeGenForest.setBiomeName("Flower Forest");
            biomeGenForest.setColorWithSecondary(6976549, true);
            biomeGenForest.setFillerBlockMetadata(8233509);
            return biomeGenForest;
        }
        else
        {
            return this.biomeID != BiomeGenBase.birchForest.biomeID && this.biomeID != BiomeGenBase.birchForestHills.biomeID
                   ? new BiomeGenMutated(mutatedBiomeId, this)
            {
                @Override
                public void decorate(World worldIn, Random rand, BlockPos pos)
                {
                    this.baseBiome.decorate(worldIn, rand, pos);
                }
            }
            : new BiomeGenMutated(mutatedBiomeId, this)
            {
                @Override
                public WorldGenAbstractTree genBigTreeChance(Random rand)
                {
                    return rand.nextBoolean() ? BiomeGenForest.SUPER_BIRCH_TREE : BiomeGenForest.BIRCH_TREE;
                }
            };
        }
    }
}
