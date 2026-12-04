package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockStone;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.ChunkProviderSettings;
import net.minecraft.world.gen.GeneratorBushFeature;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenBigMushroom;
import net.minecraft.world.gen.feature.WorldGenCactus;
import net.minecraft.world.gen.feature.WorldGenClay;
import net.minecraft.world.gen.feature.WorldGenDeadBush;
import net.minecraft.world.gen.feature.WorldGenFlowers;
import net.minecraft.world.gen.feature.WorldGenLiquids;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraft.world.gen.feature.WorldGenPumpkin;
import net.minecraft.world.gen.feature.WorldGenReed;
import net.minecraft.world.gen.feature.WorldGenSand;
import net.minecraft.world.gen.feature.WorldGenWaterlily;
import net.minecraft.world.gen.feature.WorldGenerator;

public class BiomeDecorator
{
    protected World currentWorld;
    protected Random randomGenerator;
    protected BlockPos chunkPos;
    protected ChunkProviderSettings chunkProviderSettings;
    protected WorldGenerator clayGen = new WorldGenClay(4);
    protected WorldGenerator sandGen = new WorldGenSand(Blocks.sand, 7);
    protected WorldGenerator gravelAsSandGen = new WorldGenSand(Blocks.gravel, 6);
    protected WorldGenerator dirtGen;
    protected WorldGenerator gravelGen;
    protected WorldGenerator graniteGen;
    protected WorldGenerator dioriteGen;
    protected WorldGenerator andesiteGen;
    protected WorldGenerator coalGen;
    protected WorldGenerator ironGen;
    protected WorldGenerator goldGen;
    protected WorldGenerator redstoneGen;
    protected WorldGenerator diamondGen;
    protected WorldGenerator lapisGen;
    protected WorldGenFlowers yellowFlowerGen = new WorldGenFlowers(Blocks.yellow_flower, BlockFlower.EnumFlowerType.DANDELION);
    protected WorldGenerator mushroomBrownGen = new GeneratorBushFeature(Blocks.brown_mushroom);
    protected WorldGenerator mushroomRedGen = new GeneratorBushFeature(Blocks.red_mushroom);
    protected WorldGenerator bigMushroomGen = new WorldGenBigMushroom();
    protected WorldGenerator reedGen = new WorldGenReed();
    protected WorldGenerator cactusGen = new WorldGenCactus();
    protected WorldGenerator waterlilyGen = new WorldGenWaterlily();
    protected int waterlilyPerChunk;
    protected int treesPerChunk;
    protected int flowersPerChunk = 2;
    protected int grassPerChunk = 1;
    protected int deadBushPerChunk;
    protected int mushroomsPerChunk;
    protected int reedsPerChunk;
    protected int cactiPerChunk;
    protected int sandPerChunk = 1;
    protected int sandPerChunk2 = 3;
    protected int clayPerChunk = 1;
    protected int bigMushroomsPerChunk;
    public boolean generateLakes = true;

    public void decorate(World worldIn, Random random, BiomeGenBase biome, BlockPos pos)
    {
        if (this.currentWorld != null)
        {
            throw new RuntimeException("Already decorating");
        }

        this.currentWorld = worldIn;
        String generatorOptions = worldIn.getWorldInfo().getGeneratorOptions();

        if (generatorOptions != null)
        {
            this.chunkProviderSettings = ChunkProviderSettings.Factory.jsonToFactory(generatorOptions).build();
        }
        else
        {
            this.chunkProviderSettings = ChunkProviderSettings.Factory.jsonToFactory("").build();
        }

        this.randomGenerator = random;
        this.chunkPos = pos;
        this.dirtGen = new WorldGenMinable(Blocks.dirt.getDefaultState(), this.chunkProviderSettings.dirtSize);
        this.gravelGen = new WorldGenMinable(Blocks.gravel.getDefaultState(), this.chunkProviderSettings.gravelSize);
        this.graniteGen = new WorldGenMinable(
            Blocks.stone.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.GRANITE), this.chunkProviderSettings.graniteSize
        );
        this.dioriteGen = new WorldGenMinable(
            Blocks.stone.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.DIORITE), this.chunkProviderSettings.dioriteSize
        );
        this.andesiteGen = new WorldGenMinable(
            Blocks.stone.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE), this.chunkProviderSettings.andesiteSize
        );
        this.coalGen = new WorldGenMinable(Blocks.coal_ore.getDefaultState(), this.chunkProviderSettings.coalSize);
        this.ironGen = new WorldGenMinable(Blocks.iron_ore.getDefaultState(), this.chunkProviderSettings.ironSize);
        this.goldGen = new WorldGenMinable(Blocks.gold_ore.getDefaultState(), this.chunkProviderSettings.goldSize);
        this.redstoneGen = new WorldGenMinable(Blocks.redstone_ore.getDefaultState(), this.chunkProviderSettings.redstoneSize);
        this.diamondGen = new WorldGenMinable(Blocks.diamond_ore.getDefaultState(), this.chunkProviderSettings.diamondSize);
        this.lapisGen = new WorldGenMinable(Blocks.lapis_ore.getDefaultState(), this.chunkProviderSettings.lapisSize);
        this.genDecorations(biome);
        this.currentWorld = null;
        this.randomGenerator = null;
    }

    protected void genDecorations(BiomeGenBase biomeGenBaseIn)
    {
        this.generateOres();

        for (int index = 0; index < this.sandPerChunk2; index++)
        {
            int x = this.randomGenerator.nextInt(16) + 8;
            int z = this.randomGenerator.nextInt(16) + 8;
            this.sandGen.generate(this.currentWorld, this.randomGenerator, this.currentWorld.getTopSolidOrLiquidBlock(this.chunkPos.add(x, 0, z)));
        }

        for (int clayIndex = 0; clayIndex < this.clayPerChunk; clayIndex++)
        {
            int clayX = this.randomGenerator.nextInt(16) + 8;
            int clayZ = this.randomGenerator.nextInt(16) + 8;
            this.clayGen
            .generate(this.currentWorld, this.randomGenerator, this.currentWorld.getTopSolidOrLiquidBlock(this.chunkPos.add(clayX, 0, clayZ)));
        }

        for (int gravelIndex = 0; gravelIndex < this.sandPerChunk; gravelIndex++)
        {
            int gravelX = this.randomGenerator.nextInt(16) + 8;
            int gravelZ = this.randomGenerator.nextInt(16) + 8;
            this.gravelAsSandGen
            .generate(this.currentWorld, this.randomGenerator, this.currentWorld.getTopSolidOrLiquidBlock(this.chunkPos.add(gravelX, 0, gravelZ)));
        }

        int treesPerChunk = this.treesPerChunk;

        if (this.randomGenerator.nextInt(10) == 0)
        {
            treesPerChunk++;
        }

        for (int treeIndex = 0; treeIndex < treesPerChunk; treeIndex++)
        {
            int treeX = this.randomGenerator.nextInt(16) + 8;
            int treeZ = this.randomGenerator.nextInt(16) + 8;
            WorldGenAbstractTree worldGenAbstractTree = biomeGenBaseIn.genBigTreeChance(this.randomGenerator);
            worldGenAbstractTree.setDecorationDefaults();
            BlockPos height = this.currentWorld.getHeight(this.chunkPos.add(treeX, 0, treeZ));

            if (worldGenAbstractTree.generate(this.currentWorld, this.randomGenerator, height))
            {
                worldGenAbstractTree.generateSaplings(this.currentWorld, this.randomGenerator, height);
            }
        }

        for (int bigMushroomIndex = 0; bigMushroomIndex < this.bigMushroomsPerChunk; bigMushroomIndex++)
        {
            int bigMushroomX = this.randomGenerator.nextInt(16) + 8;
            int bigMushroomZ = this.randomGenerator.nextInt(16) + 8;
            this.bigMushroomGen
            .generate(this.currentWorld, this.randomGenerator, this.currentWorld.getHeight(this.chunkPos.add(bigMushroomX, 0, bigMushroomZ)));
        }

        for (int flowerIndex = 0; flowerIndex < this.flowersPerChunk; flowerIndex++)
        {
            int flowerX = this.randomGenerator.nextInt(16) + 8;
            int flowerZ = this.randomGenerator.nextInt(16) + 8;
            int flowerMaxY = this.currentWorld.getHeight(this.chunkPos.add(flowerX, 0, flowerZ)).getY() + 32;

            if (flowerMaxY > 0)
            {
                int y = this.randomGenerator.nextInt(flowerMaxY);
                BlockPos blockPos = this.chunkPos.add(flowerX, y, flowerZ);
                BlockFlower.EnumFlowerType blockflower$enumflowertype = biomeGenBaseIn.pickRandomFlower(this.randomGenerator, blockPos);
                BlockFlower block = blockflower$enumflowertype.getBlockType().getBlock();

                if (block.getMaterial() != Material.air)
                {
                    this.yellowFlowerGen.setGeneratedBlock(block, blockflower$enumflowertype);
                    this.yellowFlowerGen.generate(this.currentWorld, this.randomGenerator, blockPos);
                }
            }
        }

        for (int grassIndex = 0; grassIndex < this.grassPerChunk; grassIndex++)
        {
            int grassX = this.randomGenerator.nextInt(16) + 8;
            int grassZ = this.randomGenerator.nextInt(16) + 8;
            int grassMaxY = this.currentWorld.getHeight(this.chunkPos.add(grassX, 0, grassZ)).getY() * 2;

            if (grassMaxY > 0)
            {
                int grassY = this.randomGenerator.nextInt(grassMaxY);
                biomeGenBaseIn.getRandomWorldGenForGrass(this.randomGenerator).generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(grassX, grassY, grassZ));
            }
        }

        for (int deadBushIndex = 0; deadBushIndex < this.deadBushPerChunk; deadBushIndex++)
        {
            int deadBushX = this.randomGenerator.nextInt(16) + 8;
            int deadBushZ = this.randomGenerator.nextInt(16) + 8;
            int deadBushMaxY = this.currentWorld.getHeight(this.chunkPos.add(deadBushX, 0, deadBushZ)).getY() * 2;

            if (deadBushMaxY > 0)
            {
                int deadBushY = this.randomGenerator.nextInt(deadBushMaxY);
                new WorldGenDeadBush().generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(deadBushX, deadBushY, deadBushZ));
            }
        }

        for (int waterlilyIndex = 0; waterlilyIndex < this.waterlilyPerChunk; waterlilyIndex++)
        {
            int waterlilyX = this.randomGenerator.nextInt(16) + 8;
            int waterlilyZ = this.randomGenerator.nextInt(16) + 8;
            int waterlilyMaxY = this.currentWorld.getHeight(this.chunkPos.add(waterlilyX, 0, waterlilyZ)).getY() * 2;

            if (waterlilyMaxY > 0)
            {
                int waterlilyY = this.randomGenerator.nextInt(waterlilyMaxY);
                BlockPos waterlilyPos = this.chunkPos.add(waterlilyX, waterlilyY, waterlilyZ);

                while (waterlilyPos.getY() > 0)
                {
                    BlockPos belowWaterlilyPos = waterlilyPos.down();

                    if (!this.currentWorld.isAirBlock(belowWaterlilyPos))
                    {
                        break;
                    }

                    waterlilyPos = belowWaterlilyPos;
                }

                this.waterlilyGen.generate(this.currentWorld, this.randomGenerator, waterlilyPos);
            }
        }

        for (int mushroomIndex = 0; mushroomIndex < this.mushroomsPerChunk; mushroomIndex++)
        {
            if (this.randomGenerator.nextInt(4) == 0)
            {
                int brownMushroomX = this.randomGenerator.nextInt(16) + 8;
                int brownMushroomZ = this.randomGenerator.nextInt(16) + 8;
                BlockPos brownMushroomPos = this.currentWorld.getHeight(this.chunkPos.add(brownMushroomX, 0, brownMushroomZ));
                this.mushroomBrownGen.generate(this.currentWorld, this.randomGenerator, brownMushroomPos);
            }

            if (this.randomGenerator.nextInt(8) == 0)
            {
                int redMushroomX = this.randomGenerator.nextInt(16) + 8;
                int redMushroomZ = this.randomGenerator.nextInt(16) + 8;
                int redMushroomMaxY = this.currentWorld.getHeight(this.chunkPos.add(redMushroomX, 0, redMushroomZ)).getY() * 2;

                if (redMushroomMaxY > 0)
                {
                    int redMushroomY = this.randomGenerator.nextInt(redMushroomMaxY);
                    BlockPos redMushroomPos = this.chunkPos.add(redMushroomX, redMushroomY, redMushroomZ);
                    this.mushroomRedGen.generate(this.currentWorld, this.randomGenerator, redMushroomPos);
                }
            }
        }

        if (this.randomGenerator.nextInt(4) == 0)
        {
            int extraBrownMushroomX = this.randomGenerator.nextInt(16) + 8;
            int extraBrownMushroomZ = this.randomGenerator.nextInt(16) + 8;
            int extraBrownMushroomMaxY = this.currentWorld.getHeight(this.chunkPos.add(extraBrownMushroomX, 0, extraBrownMushroomZ)).getY() * 2;

            if (extraBrownMushroomMaxY > 0)
            {
                int extraBrownMushroomY = this.randomGenerator.nextInt(extraBrownMushroomMaxY);
                this.mushroomBrownGen.generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(extraBrownMushroomX, extraBrownMushroomY, extraBrownMushroomZ));
            }
        }

        if (this.randomGenerator.nextInt(8) == 0)
        {
            int extraRedMushroomX = this.randomGenerator.nextInt(16) + 8;
            int extraRedMushroomZ = this.randomGenerator.nextInt(16) + 8;
            int extraRedMushroomMaxY = this.currentWorld.getHeight(this.chunkPos.add(extraRedMushroomX, 0, extraRedMushroomZ)).getY() * 2;

            if (extraRedMushroomMaxY > 0)
            {
                int extraRedMushroomY = this.randomGenerator.nextInt(extraRedMushroomMaxY);
                this.mushroomRedGen.generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(extraRedMushroomX, extraRedMushroomY, extraRedMushroomZ));
            }
        }

        for (int reedIndex = 0; reedIndex < this.reedsPerChunk; reedIndex++)
        {
            int reedX = this.randomGenerator.nextInt(16) + 8;
            int reedZ = this.randomGenerator.nextInt(16) + 8;
            int reedMaxY = this.currentWorld.getHeight(this.chunkPos.add(reedX, 0, reedZ)).getY() * 2;

            if (reedMaxY > 0)
            {
                int reedY = this.randomGenerator.nextInt(reedMaxY);
                this.reedGen.generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(reedX, reedY, reedZ));
            }
        }

        for (int extraReedIndex = 0; extraReedIndex < 10; extraReedIndex++)
        {
            int extraReedX = this.randomGenerator.nextInt(16) + 8;
            int extraReedZ = this.randomGenerator.nextInt(16) + 8;
            int extraReedMaxY = this.currentWorld.getHeight(this.chunkPos.add(extraReedX, 0, extraReedZ)).getY() * 2;

            if (extraReedMaxY > 0)
            {
                int extraReedY = this.randomGenerator.nextInt(extraReedMaxY);
                this.reedGen.generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(extraReedX, extraReedY, extraReedZ));
            }
        }

        if (this.randomGenerator.nextInt(32) == 0)
        {
            int pumpkinX = this.randomGenerator.nextInt(16) + 8;
            int pumpkinZ = this.randomGenerator.nextInt(16) + 8;
            int pumpkinMaxY = this.currentWorld.getHeight(this.chunkPos.add(pumpkinX, 0, pumpkinZ)).getY() * 2;

            if (pumpkinMaxY > 0)
            {
                int pumpkinY = this.randomGenerator.nextInt(pumpkinMaxY);
                new WorldGenPumpkin().generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(pumpkinX, pumpkinY, pumpkinZ));
            }
        }

        for (int cactusIndex = 0; cactusIndex < this.cactiPerChunk; cactusIndex++)
        {
            int cactusX = this.randomGenerator.nextInt(16) + 8;
            int cactusZ = this.randomGenerator.nextInt(16) + 8;
            int cactusMaxY = this.currentWorld.getHeight(this.chunkPos.add(cactusX, 0, cactusZ)).getY() * 2;

            if (cactusMaxY > 0)
            {
                int cactusY = this.randomGenerator.nextInt(cactusMaxY);
                this.cactusGen.generate(this.currentWorld, this.randomGenerator, this.chunkPos.add(cactusX, cactusY, cactusZ));
            }
        }

        if (this.generateLakes)
        {
            for (int waterSpringIndex = 0; waterSpringIndex < 50; waterSpringIndex++)
            {
                int waterSpringX = this.randomGenerator.nextInt(16) + 8;
                int waterSpringZ = this.randomGenerator.nextInt(16) + 8;
                int waterSpringMaxY = this.randomGenerator.nextInt(248) + 8;

                if (waterSpringMaxY > 0)
                {
                    int waterSpringY = this.randomGenerator.nextInt(waterSpringMaxY);
                    BlockPos waterSpringPos = this.chunkPos.add(waterSpringX, waterSpringY, waterSpringZ);
                    new WorldGenLiquids(Blocks.flowing_water).generate(this.currentWorld, this.randomGenerator, waterSpringPos);
                }
            }

            for (int lavaSpringIndex = 0; lavaSpringIndex < 20; lavaSpringIndex++)
            {
                int lavaSpringX = this.randomGenerator.nextInt(16) + 8;
                int lavaSpringZ = this.randomGenerator.nextInt(16) + 8;
                int lavaSpringY = this.randomGenerator.nextInt(this.randomGenerator.nextInt(this.randomGenerator.nextInt(240) + 8) + 8);
                BlockPos lavaSpringPos = this.chunkPos.add(lavaSpringX, lavaSpringY, lavaSpringZ);
                new WorldGenLiquids(Blocks.flowing_lava).generate(this.currentWorld, this.randomGenerator, lavaSpringPos);
            }
        }
    }

    protected void genStandardOre1(int blockCount, WorldGenerator generator, int minHeight, int maxHeight)
    {
        if (maxHeight < minHeight)
        {
            int oldMinHeight = minHeight;
            minHeight = maxHeight;
            maxHeight = oldMinHeight;
        }
        else if (maxHeight == minHeight)
        {
            if (minHeight < 255)
            {
                maxHeight++;
            }
            else
            {
                minHeight--;
            }
        }

        for (int index = 0; index < blockCount; index++)
        {
            BlockPos blockPos = this.chunkPos
                                .add(this.randomGenerator.nextInt(16), this.randomGenerator.nextInt(maxHeight - minHeight) + minHeight, this.randomGenerator.nextInt(16));
            generator.generate(this.currentWorld, this.randomGenerator, blockPos);
        }
    }

    protected void genStandardOre2(int blockCount, WorldGenerator generator, int centerHeight, int spread)
    {
        for (int index = 0; index < blockCount; index++)
        {
            BlockPos blockPos = this.chunkPos
                                .add(
                                    this.randomGenerator.nextInt(16),
                                    this.randomGenerator.nextInt(spread) + this.randomGenerator.nextInt(spread) + centerHeight - spread,
                                    this.randomGenerator.nextInt(16)
                                );
            generator.generate(this.currentWorld, this.randomGenerator, blockPos);
        }
    }

    protected void generateOres()
    {
        this.genStandardOre1(this.chunkProviderSettings.dirtCount, this.dirtGen, this.chunkProviderSettings.dirtMinHeight, this.chunkProviderSettings.dirtMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.gravelCount, this.gravelGen, this.chunkProviderSettings.gravelMinHeight, this.chunkProviderSettings.gravelMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.dioriteCount, this.dioriteGen, this.chunkProviderSettings.dioriteMinHeight, this.chunkProviderSettings.dioriteMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.graniteCount, this.graniteGen, this.chunkProviderSettings.graniteMinHeight, this.chunkProviderSettings.graniteMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.andesiteCount, this.andesiteGen, this.chunkProviderSettings.andesiteMinHeight, this.chunkProviderSettings.andesiteMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.coalCount, this.coalGen, this.chunkProviderSettings.coalMinHeight, this.chunkProviderSettings.coalMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.ironCount, this.ironGen, this.chunkProviderSettings.ironMinHeight, this.chunkProviderSettings.ironMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.goldCount, this.goldGen, this.chunkProviderSettings.goldMinHeight, this.chunkProviderSettings.goldMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.redstoneCount, this.redstoneGen, this.chunkProviderSettings.redstoneMinHeight, this.chunkProviderSettings.redstoneMaxHeight);
        this.genStandardOre1(this.chunkProviderSettings.diamondCount, this.diamondGen, this.chunkProviderSettings.diamondMinHeight, this.chunkProviderSettings.diamondMaxHeight);
        this.genStandardOre2(this.chunkProviderSettings.lapisCount, this.lapisGen, this.chunkProviderSettings.lapisCenterHeight, this.chunkProviderSettings.lapisSpread);
    }
}
