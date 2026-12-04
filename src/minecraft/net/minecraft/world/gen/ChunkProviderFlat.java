package net.minecraft.world.gen;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenDungeons;
import net.minecraft.world.gen.feature.WorldGenLakes;
import net.minecraft.world.gen.structure.MapGenMineshaft;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import net.minecraft.world.gen.structure.MapGenStronghold;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureOceanMonument;

public class ChunkProviderFlat implements IChunkProvider
{
    private World worldObj;
    private Random random;
    private final IBlockState[] cachedBlockIDs = new IBlockState[256];
    private final FlatGeneratorInfo flatWorldGenInfo;
    private final List<MapGenStructure> structureGenerators = Lists.newArrayList();
    private final boolean hasDecoration;
    private final boolean hasDungeons;
    private WorldGenLakes waterLakeGenerator;
    private WorldGenLakes lavaLakeGenerator;

    public ChunkProviderFlat(World worldIn, long seed, boolean generateStructures, String flatGeneratorSettings)
    {
        this.worldObj = worldIn;
        this.random = new Random(seed);
        this.flatWorldGenInfo = FlatGeneratorInfo.createFlatGeneratorFromString(flatGeneratorSettings);

        if (generateStructures)
        {
            Map<String, Map<String, String>> worldFeatures = this.flatWorldGenInfo.getWorldFeatures();

            if (worldFeatures.containsKey("village"))
            {
                Map<String, String> villageOptions = worldFeatures.get("village");

                if (!villageOptions.containsKey("size"))
                {
                    villageOptions.put("size", "1");
                }

                this.structureGenerators.add(new MapGenVillage(villageOptions));
            }

            if (worldFeatures.containsKey("biome_1"))
            {
                this.structureGenerators.add(new MapGenScatteredFeature(worldFeatures.get("biome_1")));
            }

            if (worldFeatures.containsKey("mineshaft"))
            {
                this.structureGenerators.add(new MapGenMineshaft(worldFeatures.get("mineshaft")));
            }

            if (worldFeatures.containsKey("stronghold"))
            {
                this.structureGenerators.add(new MapGenStronghold(worldFeatures.get("stronghold")));
            }

            if (worldFeatures.containsKey("oceanmonument"))
            {
                this.structureGenerators.add(new StructureOceanMonument(worldFeatures.get("oceanmonument")));
            }
        }

        if (this.flatWorldGenInfo.getWorldFeatures().containsKey("lake"))
        {
            this.waterLakeGenerator = new WorldGenLakes(Blocks.water);
        }

        if (this.flatWorldGenInfo.getWorldFeatures().containsKey("lava_lake"))
        {
            this.lavaLakeGenerator = new WorldGenLakes(Blocks.lava);
        }

        this.hasDungeons = this.flatWorldGenInfo.getWorldFeatures().containsKey("dungeon");
        int seaLevelIn = 0;
        int pendingAirLayers = 0;
        boolean allLayersAir = true;

        for (FlatLayerInfo flatLayerInfo : this.flatWorldGenInfo.getFlatLayers())
        {
            for (int index = flatLayerInfo.getMinY(); index < flatLayerInfo.getMinY() + flatLayerInfo.getLayerCount(); index++)
            {
                IBlockState layerMaterial = flatLayerInfo.getLayerMaterial();

                if (layerMaterial.getBlock() != Blocks.air)
                {
                    allLayersAir = false;
                    this.cachedBlockIDs[index] = layerMaterial;
                }
            }

            if (flatLayerInfo.getLayerMaterial().getBlock() == Blocks.air)
            {
                pendingAirLayers += flatLayerInfo.getLayerCount();
            }
            else
            {
                seaLevelIn += flatLayerInfo.getLayerCount() + pendingAirLayers;
                pendingAirLayers = 0;
            }
        }

        worldIn.setSeaLevel(seaLevelIn);
        this.hasDecoration = allLayersAir ? false : this.flatWorldGenInfo.getWorldFeatures().containsKey("decoration");
    }

    @Override
    public Chunk provideChunk(int x, int z)
    {
        ChunkPrimer chunkPrimer = new ChunkPrimer();

        for (int index = 0; index < this.cachedBlockIDs.length; index++)
        {
            IBlockState blockState = this.cachedBlockIDs[index];

            if (blockState != null)
            {
                for (int localX = 0; localX < 16; localX++)
                {
                    for (int localZ = 0; localZ < 16; localZ++)
                    {
                        chunkPrimer.setBlockState(localX, index, localZ, blockState);
                    }
                }
            }
        }

        for (MapGenBase mapGenBase : this.structureGenerators)
        {
            mapGenBase.generate(this, this.worldObj, x, z, chunkPrimer);
        }

        Chunk chunk = new Chunk(this.worldObj, chunkPrimer, x, z);
        BiomeGenBase[] biomeGenBases = this.worldObj.getWorldChunkManager().loadBlockGeneratorData(null, x * 16, z * 16, 16, 16);
        byte[] biomeArray = chunk.getBiomeArray();

        for (int biomeIndex = 0; biomeIndex < biomeArray.length; biomeIndex++)
        {
            biomeArray[biomeIndex] = (byte)biomeGenBases[biomeIndex].biomeID;
        }

        chunk.generateSkylightMap();
        return chunk;
    }

    @Override
    public boolean chunkExists(int x, int z)
    {
        return true;
    }

    @Override
    public void populate(IChunkProvider chunkProvider, int x, int z)
    {
        int blockX = x * 16;
        int blockZ = z * 16;
        BlockPos blockPos = new BlockPos(blockX, 0, blockZ);
        BiomeGenBase biomeGen = this.worldObj.getBiomeGenForCoords(new BlockPos(blockX + 16, 0, blockZ + 16));
        boolean generatedVillage = false;
        this.random.setSeed(this.worldObj.getSeed());
        long seedMultiplierX = this.random.nextLong() / 2L * 2L + 1L;
        long seedMultiplierZ = this.random.nextLong() / 2L * 2L + 1L;
        this.random.setSeed(x * seedMultiplierX + z * seedMultiplierZ ^ this.worldObj.getSeed());
        ChunkCoordIntPair chunkCoordIntPair = new ChunkCoordIntPair(x, z);

        for (MapGenStructure mapGenStructure : this.structureGenerators)
        {
            boolean generatedStructure = mapGenStructure.generateStructure(this.worldObj, this.random, chunkCoordIntPair);

            if (mapGenStructure instanceof MapGenVillage)
            {
                generatedVillage |= generatedStructure;
            }
        }

        if (this.waterLakeGenerator != null && !generatedVillage && this.random.nextInt(4) == 0)
        {
            this.waterLakeGenerator
            .generate(
                this.worldObj,
                this.random,
                blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(256), this.random.nextInt(16) + 8)
            );
        }

        if (this.lavaLakeGenerator != null && !generatedVillage && this.random.nextInt(8) == 0)
        {
            BlockPos lavaLakePos = blockPos.add(
                                     this.random.nextInt(16) + 8, this.random.nextInt(this.random.nextInt(248) + 8), this.random.nextInt(16) + 8
                                 );

            if (lavaLakePos.getY() < this.worldObj.getSeaLevel() || this.random.nextInt(10) == 0)
            {
                this.lavaLakeGenerator.generate(this.worldObj, this.random, lavaLakePos);
            }
        }

        if (this.hasDungeons)
        {
            for (int index = 0; index < 8; index++)
            {
                new WorldGenDungeons()
                .generate(
                    this.worldObj,
                    this.random,
                    blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(256), this.random.nextInt(16) + 8)
                );
            }
        }

        if (this.hasDecoration)
        {
            biomeGen.decorate(this.worldObj, this.random, blockPos);
        }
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
        return "FlatLevelSource";
    }

    @Override
    public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos)
    {
        BiomeGenBase biomeGen = this.worldObj.getBiomeGenForCoords(pos);
        return biomeGen.getSpawnableList(creatureType);
    }

    @Override
    public BlockPos getStrongholdGen(World worldIn, String structureName, BlockPos position)
    {
        if ("Stronghold".equals(structureName))
        {
            for (MapGenStructure mapGenStructure : this.structureGenerators)
            {
                if (mapGenStructure instanceof MapGenStronghold)
                {
                    return mapGenStructure.getClosestStrongholdPos(worldIn, position);
                }
            }
        }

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
        for (MapGenStructure mapGenStructure : this.structureGenerators)
        {
            mapGenStructure.generate(this, this.worldObj, x, z, null);
        }
    }

    @Override
    public Chunk provideChunk(BlockPos blockPosIn)
    {
        return this.provideChunk(blockPosIn.getX() >> 4, blockPosIn.getZ() >> 4);
    }
}
