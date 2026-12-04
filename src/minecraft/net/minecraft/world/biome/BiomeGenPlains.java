package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFlower;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class BiomeGenPlains extends BiomeGenBase
{
    protected boolean sunflowers;

    protected BiomeGenPlains(int id)
    {
        super(id);
        this.setTemperatureRainfall(0.8F, 0.4F);
        this.setHeight(height_LowPlains);
        this.spawnableCreatureList.add(new BiomeGenBase.SpawnListEntry(EntityHorse.class, 5, 2, 6));
        this.theBiomeDecorator.treesPerChunk = -999;
        this.theBiomeDecorator.flowersPerChunk = 4;
        this.theBiomeDecorator.grassPerChunk = 10;
    }

    @Override
    public BlockFlower.EnumFlowerType pickRandomFlower(Random rand, BlockPos pos)
    {
        double value = GRASS_COLOR_NOISE.getValue(pos.getX() / 200.0, pos.getZ() / 200.0);

        if (value < -0.8)
        {
            int tulipChoice = rand.nextInt(4);

            switch (tulipChoice)
            {
                case 0:
                    return BlockFlower.EnumFlowerType.ORANGE_TULIP;

                case 1:
                    return BlockFlower.EnumFlowerType.RED_TULIP;

                case 2:
                    return BlockFlower.EnumFlowerType.PINK_TULIP;

                case 3:
                default:
                    return BlockFlower.EnumFlowerType.WHITE_TULIP;
            }
        }
        else if (rand.nextInt(3) > 0)
        {
            int flowerChoice = rand.nextInt(3);

            if (flowerChoice == 0)
            {
                return BlockFlower.EnumFlowerType.POPPY;
            }
            else
            {
                return flowerChoice == 1 ? BlockFlower.EnumFlowerType.HOUSTONIA : BlockFlower.EnumFlowerType.OXEYE_DAISY;
            }
        }
        else
        {
            return BlockFlower.EnumFlowerType.DANDELION;
        }
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos)
    {
        double value = GRASS_COLOR_NOISE.getValue((pos.getX() + 8) / 200.0, (pos.getZ() + 8) / 200.0);

        if (value < -0.8)
        {
            this.theBiomeDecorator.flowersPerChunk = 15;
            this.theBiomeDecorator.grassPerChunk = 5;
        }
        else
        {
            this.theBiomeDecorator.flowersPerChunk = 4;
            this.theBiomeDecorator.grassPerChunk = 10;
            DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.GRASS);

            for (int index = 0; index < 7; index++)
            {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                int y = rand.nextInt(worldIn.getHeight(pos.add(x, 0, z)).getY() + 32);
                DOUBLE_PLANT_GENERATOR.generate(worldIn, rand, pos.add(x, y, z));
            }
        }

        if (this.sunflowers)
        {
            DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.SUNFLOWER);

            for (int sunflowerAttempt = 0; sunflowerAttempt < 10; sunflowerAttempt++)
            {
                int sunflowerX = rand.nextInt(16) + 8;
                int sunflowerZ = rand.nextInt(16) + 8;
                int sunflowerY = rand.nextInt(worldIn.getHeight(pos.add(sunflowerX, 0, sunflowerZ)).getY() + 32);
                DOUBLE_PLANT_GENERATOR.generate(worldIn, rand, pos.add(sunflowerX, sunflowerY, sunflowerZ));
            }
        }

        super.decorate(worldIn, rand, pos);
    }

    @Override
    protected BiomeGenBase createMutatedBiome(int mutatedBiomeId)
    {
        BiomeGenPlains biomeGenPlains = new BiomeGenPlains(mutatedBiomeId);
        biomeGenPlains.setBiomeName("Sunflower Plains");
        biomeGenPlains.sunflowers = true;
        biomeGenPlains.setColor(9286496);
        biomeGenPlains.secondaryColor = 14273354;
        return biomeGenPlains;
    }
}
