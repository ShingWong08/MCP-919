package net.minecraft.world.chunk.storage;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.BlockPos;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.NibbleArray;

public class ChunkLoader
{
    public static ChunkLoader.AnvilConverterData load(NBTTagCompound nbt)
    {
        int integer = nbt.getInteger("xPos");
        int chunkZ = nbt.getInteger("zPos");
        ChunkLoader.AnvilConverterData chunkloader$anvilconverterdata = new ChunkLoader.AnvilConverterData(integer, chunkZ);
        chunkloader$anvilconverterdata.blocks = nbt.getByteArray("Blocks");
        chunkloader$anvilconverterdata.data = new NibbleArrayReader(nbt.getByteArray("Data"), 7);
        chunkloader$anvilconverterdata.skyLight = new NibbleArrayReader(nbt.getByteArray("SkyLight"), 7);
        chunkloader$anvilconverterdata.blockLight = new NibbleArrayReader(nbt.getByteArray("BlockLight"), 7);
        chunkloader$anvilconverterdata.heightmap = nbt.getByteArray("HeightMap");
        chunkloader$anvilconverterdata.terrainPopulated = nbt.getBoolean("TerrainPopulated");
        chunkloader$anvilconverterdata.entities = nbt.getTagList("Entities", 10);
        chunkloader$anvilconverterdata.tileEntities = nbt.getTagList("TileEntities", 10);
        chunkloader$anvilconverterdata.tileTicks = nbt.getTagList("TileTicks", 10);

        try
        {
            chunkloader$anvilconverterdata.lastUpdated = nbt.getLong("LastUpdate");
        }
        catch (ClassCastException classCastException)
        {
            chunkloader$anvilconverterdata.lastUpdated = nbt.getInteger("LastUpdate");
        }

        return chunkloader$anvilconverterdata;
    }

    public static void convertToAnvilFormat(ChunkLoader.AnvilConverterData converterData, NBTTagCompound compound, WorldChunkManager provider)
    {
        compound.setInteger("xPos", converterData.x);
        compound.setInteger("zPos", converterData.z);
        compound.setLong("LastUpdate", converterData.lastUpdated);
        int[] ints = new int[converterData.heightmap.length];

        for (int index = 0; index < converterData.heightmap.length; index++)
        {
            ints[index] = converterData.heightmap[index];
        }

        compound.setIntArray("HeightMap", ints);
        compound.setBoolean("TerrainPopulated", converterData.terrainPopulated);
        NBTTagList nbtTagList = new NBTTagList();

        for (int sectionY = 0; sectionY < 8; sectionY++)
        {
            boolean isSectionEmpty = true;

            for (int scanX = 0; scanX < 16 && isSectionEmpty; scanX++)
            {
                for (int scanY = 0; scanY < 16 && isSectionEmpty; scanY++)
                {
                    for (int scanZ = 0; scanZ < 16; scanZ++)
                    {
                        int scanIndex = scanX << 11 | scanZ << 7 | scanY + (sectionY << 4);
                        int scanBlockId = converterData.blocks[scanIndex];

                        if (scanBlockId != 0)
                        {
                            isSectionEmpty = false;
                            break;
                        }
                    }
                }
            }

            if (!isSectionEmpty)
            {
                byte[] bytes = new byte[4096];
                NibbleArray nibbleArray = new NibbleArray();
                NibbleArray skyLightArray = new NibbleArray();
                NibbleArray blockLightArray = new NibbleArray();

                for (int localX = 0; localX < 16; localX++)
                {
                    for (int localY = 0; localY < 16; localY++)
                    {
                        for (int localZ = 0; localZ < 16; localZ++)
                        {
                            int oldIndex = localX << 11 | localZ << 7 | localY + (sectionY << 4);
                            int blockId = converterData.blocks[oldIndex];
                            bytes[localY << 8 | localZ << 4 | localX] = (byte)(blockId & 0xFF);
                            nibbleArray.set(localX, localY, localZ, converterData.data.get(localX, localY + (sectionY << 4), localZ));
                            skyLightArray.set(localX, localY, localZ, converterData.skyLight.get(localX, localY + (sectionY << 4), localZ));
                            blockLightArray.set(localX, localY, localZ, converterData.blockLight.get(localX, localY + (sectionY << 4), localZ));
                        }
                    }
                }

                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setByte("Y", (byte)(sectionY & 0xFF));
                nbtTagCompound.setByteArray("Blocks", bytes);
                nbtTagCompound.setByteArray("Data", nibbleArray.getData());
                nbtTagCompound.setByteArray("SkyLight", skyLightArray.getData());
                nbtTagCompound.setByteArray("BlockLight", blockLightArray.getData());
                nbtTagList.appendTag(nbtTagCompound);
            }
        }

        compound.setTag("Sections", nbtTagList);
        byte[] biomeIds = new byte[256];
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int biomeX = 0; biomeX < 16; biomeX++)
        {
            for (int biomeZ = 0; biomeZ < 16; biomeZ++)
            {
                blockpos$mutableblockpos.set(converterData.x << 4 | biomeX, 0, converterData.z << 4 | biomeZ);
                biomeIds[biomeZ << 4 | biomeX] = (byte)(provider.getBiomeGenerator(blockpos$mutableblockpos, BiomeGenBase.DEFAULT).biomeID & 0xFF);
            }
        }

        compound.setByteArray("Biomes", biomeIds);
        compound.setTag("Entities", converterData.entities);
        compound.setTag("TileEntities", converterData.tileEntities);

        if (converterData.tileTicks != null)
        {
            compound.setTag("TileTicks", converterData.tileTicks);
        }
    }

    public static class AnvilConverterData
    {
        public long lastUpdated;
        public boolean terrainPopulated;
        public byte[] heightmap;
        public NibbleArrayReader blockLight;
        public NibbleArrayReader skyLight;
        public NibbleArrayReader data;
        public byte[] blocks;
        public NBTTagList entities;
        public NBTTagList tileEntities;
        public NBTTagList tileTicks;
        public final int x;
        public final int z;

        public AnvilConverterData(int xIn, int zIn)
        {
            this.x = xIn;
            this.z = zIn;
        }
    }
}
