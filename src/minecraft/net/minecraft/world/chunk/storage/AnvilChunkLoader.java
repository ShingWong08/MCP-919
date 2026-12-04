package net.minecraft.world.chunk.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.MinecraftException;
import net.minecraft.world.NextTickListEntry;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.storage.IThreadedFileIO;
import net.minecraft.world.storage.ThreadedFileIOBase;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AnvilChunkLoader implements IChunkLoader, IThreadedFileIO
{
    private static final Logger logger = LogManager.getLogger();
    private Map<ChunkCoordIntPair, NBTTagCompound> chunksToRemove = new ConcurrentHashMap<>();
    private Set<ChunkCoordIntPair> pendingAnvilChunksCoordinates = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final File chunkSaveLocation;
    private boolean flushing = false;

    public AnvilChunkLoader(File chunkSaveLocationIn)
    {
        this.chunkSaveLocation = chunkSaveLocationIn;
    }

    @Override
    public Chunk loadChunk(World worldIn, int x, int z) throws IOException
    {
        ChunkCoordIntPair chunkCoordIntPair = new ChunkCoordIntPair(x, z);
        NBTTagCompound nbtTagCompound = this.chunksToRemove.get(chunkCoordIntPair);

        if (nbtTagCompound == null)
        {
            DataInputStream chunkInputStream = RegionFileCache.getChunkInputStream(this.chunkSaveLocation, x, z);

            if (chunkInputStream == null)
            {
                return null;
            }

            nbtTagCompound = CompressedStreamTools.read(chunkInputStream);
        }

        return this.checkedReadChunkFromNBT(worldIn, x, z, nbtTagCompound);
    }

    protected Chunk checkedReadChunkFromNBT(World worldIn, int x, int z, NBTTagCompound compound)
    {
        if (!compound.hasKey("Level", 10))
        {
            logger.error("Chunk file at " + x + "," + z + " is missing level data, skipping");
            return null;
        }

        NBTTagCompound compoundTag = compound.getCompoundTag("Level");

        if (!compoundTag.hasKey("Sections", 9))
        {
            logger.error("Chunk file at " + x + "," + z + " is missing block data, skipping");
            return null;
        }

        Chunk chunk = this.readChunkFromNBT(worldIn, compoundTag);

        if (!chunk.isAtLocation(x, z))
        {
            logger.error(
                "Chunk file at "
                + x
                + ","
                + z
                + " is in the wrong location; relocating. (Expected "
                + x
                + ", "
                + z
                + ", got "
                + chunk.xPosition
                + ", "
                + chunk.zPosition
                + ")"
            );
            compoundTag.setInteger("xPos", x);
            compoundTag.setInteger("zPos", z);
            chunk = this.readChunkFromNBT(worldIn, compoundTag);
        }

        return chunk;
    }

    @Override
    public void saveChunk(World worldIn, Chunk chunkIn) throws IOException, MinecraftException
    {
        worldIn.checkSessionLock();

        try
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            NBTTagCompound levelTag = new NBTTagCompound();
            nbtTagCompound.setTag("Level", levelTag);
            this.writeChunkToNBT(chunkIn, worldIn, levelTag);
            this.addChunkToPending(chunkIn.getChunkCoordIntPair(), nbtTagCompound);
        }
        catch (Exception exception)
        {
            logger.error("Failed to save chunk", exception);
        }
    }

    protected void addChunkToPending(ChunkCoordIntPair pos, NBTTagCompound compound)
    {
        if (!this.pendingAnvilChunksCoordinates.contains(pos))
        {
            this.chunksToRemove.put(pos, compound);
        }

        ThreadedFileIOBase.getThreadedIOInstance().queueIO(this);
    }

    @Override
    public boolean writeNextIO()
    {
        if (this.chunksToRemove.isEmpty())
        {
            if (this.flushing)
            {
                logger.info("ThreadedAnvilChunkStorage ({}): All chunks are saved", new Object[] {this.chunkSaveLocation.getName()});
            }

            return false;
        }
        else
        {
            ChunkCoordIntPair chunkCoordIntPair = this.chunksToRemove.keySet().iterator().next();

            try
            {
                this.pendingAnvilChunksCoordinates.add(chunkCoordIntPair);
                NBTTagCompound nbtTagCompound = this.chunksToRemove.remove(chunkCoordIntPair);

                if (nbtTagCompound != null)
                {
                    try
                    {
                        this.writeChunkData(chunkCoordIntPair, nbtTagCompound);
                    }
                    catch (Exception exception)
                    {
                        logger.error("Failed to save chunk", exception);
                    }
                }

                return true;
            }
            finally
            {
                this.pendingAnvilChunksCoordinates.remove(chunkCoordIntPair);
            }
        }
    }

    private void writeChunkData(ChunkCoordIntPair pos, NBTTagCompound compound) throws IOException
    {
        DataOutputStream chunkOutputStream = RegionFileCache.getChunkOutputStream(this.chunkSaveLocation, pos.chunkXPos, pos.chunkZPos);
        CompressedStreamTools.write(compound, chunkOutputStream);
        chunkOutputStream.close();
    }

    @Override
    public void saveExtraChunkData(World worldIn, Chunk chunkIn) throws IOException
    {
    }

    @Override
    public void chunkTick()
    {
    }

    @Override
    public void saveExtraData()
    {
        try
        {
            this.flushing = true;

            while (this.writeNextIO())
            {
            }
        }
        finally
        {
            this.flushing = false;
        }
    }

    private void writeChunkToNBT(Chunk chunkIn, World worldIn, NBTTagCompound compound)
    {
        compound.setByte("V", (byte)1);
        compound.setInteger("xPos", chunkIn.xPosition);
        compound.setInteger("zPos", chunkIn.zPosition);
        compound.setLong("LastUpdate", worldIn.getTotalWorldTime());
        compound.setIntArray("HeightMap", chunkIn.getHeightMap());
        compound.setBoolean("TerrainPopulated", chunkIn.isTerrainPopulated());
        compound.setBoolean("LightPopulated", chunkIn.isLightPopulated());
        compound.setLong("InhabitedTime", chunkIn.getInhabitedTime());
        ExtendedBlockStorage[] blockStorageArray = chunkIn.getBlockStorageArray();
        NBTTagList nbtTagList = new NBTTagList();
        boolean hasSkylight = !worldIn.provider.getHasNoSky();

        for (ExtendedBlockStorage extendedBlockStorage : blockStorageArray)
        {
            if (extendedBlockStorage != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setByte("Y", (byte)(extendedBlockStorage.getYLocation() >> 4 & 0xFF));
                byte[] bytes = new byte[extendedBlockStorage.getData().length];
                NibbleArray nibbleArray = new NibbleArray();
                NibbleArray addNibbles = null;

                for (int index = 0; index < extendedBlockStorage.getData().length; index++)
                {
                    char blockStateId = extendedBlockStorage.getData()[index];
                    int x = index & 15;
                    int y = index >> 8 & 15;
                    int z = index >> 4 & 15;

                    if (blockStateId >> '\f' != 0)
                    {
                        if (addNibbles == null)
                        {
                            addNibbles = new NibbleArray();
                        }

                        addNibbles.set(x, y, z, blockStateId >> '\f');
                    }

                    bytes[index] = (byte)(blockStateId >> 4 & 0xFF);
                    nibbleArray.set(x, y, z, blockStateId & 15);
                }

                nbtTagCompound.setByteArray("Blocks", bytes);
                nbtTagCompound.setByteArray("Data", nibbleArray.getData());

                if (addNibbles != null)
                {
                    nbtTagCompound.setByteArray("Add", addNibbles.getData());
                }

                nbtTagCompound.setByteArray("BlockLight", extendedBlockStorage.getBlocklightArray().getData());

                if (hasSkylight)
                {
                    nbtTagCompound.setByteArray("SkyLight", extendedBlockStorage.getSkylightArray().getData());
                }
                else
                {
                    nbtTagCompound.setByteArray("SkyLight", new byte[extendedBlockStorage.getBlocklightArray().getData().length]);
                }

                nbtTagList.appendTag(nbtTagCompound);
            }
        }

        compound.setTag("Sections", nbtTagList);
        compound.setByteArray("Biomes", chunkIn.getBiomeArray());
        chunkIn.setHasEntities(false);
        NBTTagList entityTags = new NBTTagList();

        for (int entityListIndex = 0; entityListIndex < chunkIn.getEntityLists().length; entityListIndex++)
        {
            for (Entity entity : chunkIn.getEntityLists()[entityListIndex])
            {
                NBTTagCompound entityTag = new NBTTagCompound();

                if (entity.writeToNBTOptional(entityTag))
                {
                    chunkIn.setHasEntities(true);
                    entityTags.appendTag(entityTag);
                }
            }
        }

        compound.setTag("Entities", entityTags);
        NBTTagList tileEntityTags = new NBTTagList();

        for (TileEntity tileEntity : chunkIn.getTileEntityMap().values())
        {
            NBTTagCompound tileEntityTag = new NBTTagCompound();
            tileEntity.writeToNBT(tileEntityTag);
            tileEntityTags.appendTag(tileEntityTag);
        }

        compound.setTag("TileEntities", tileEntityTags);
        List<NextTickListEntry> pendingBlockUpdates = worldIn.getPendingBlockUpdates(chunkIn, false);

        if (pendingBlockUpdates != null)
        {
            long totalWorldTime = worldIn.getTotalWorldTime();
            NBTTagList tileTickTags = new NBTTagList();

            for (NextTickListEntry nextTickListEntry : pendingBlockUpdates)
            {
                NBTTagCompound tileTickTag = new NBTTagCompound();
                ResourceLocation name = Block.blockRegistry.getNameForObject(nextTickListEntry.getBlock());
                tileTickTag.setString("i", name == null ? "" : name.toString());
                tileTickTag.setInteger("x", nextTickListEntry.position.getX());
                tileTickTag.setInteger("y", nextTickListEntry.position.getY());
                tileTickTag.setInteger("z", nextTickListEntry.position.getZ());
                tileTickTag.setInteger("t", (int)(nextTickListEntry.scheduledTime - totalWorldTime));
                tileTickTag.setInteger("p", nextTickListEntry.priority);
                tileTickTags.appendTag(tileTickTag);
            }

            compound.setTag("TileTicks", tileTickTags);
        }
    }

    private Chunk readChunkFromNBT(World worldIn, NBTTagCompound compound)
    {
        int integer = compound.getInteger("xPos");
        int chunkZ = compound.getInteger("zPos");
        Chunk chunk = new Chunk(worldIn, integer, chunkZ);
        chunk.setHeightMap(compound.getIntArray("HeightMap"));
        chunk.setTerrainPopulated(compound.getBoolean("TerrainPopulated"));
        chunk.setLightPopulated(compound.getBoolean("LightPopulated"));
        chunk.setInhabitedTime(compound.getLong("InhabitedTime"));
        NBTTagList tagList = compound.getTagList("Sections", 10);
        int sectionCount = 16;
        ExtendedBlockStorage[] extendedBlockStorages = new ExtendedBlockStorage[sectionCount];
        boolean storeSkylight = !worldIn.provider.getHasNoSky();

        for (int index = 0; index < tagList.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
            int sectionY = compoundTagAt.getByte("Y");
            ExtendedBlockStorage extendedBlockStorage = new ExtendedBlockStorage(sectionY << 4, storeSkylight);
            byte[] byteArray = compoundTagAt.getByteArray("Blocks");
            NibbleArray nibbleArray = new NibbleArray(compoundTagAt.getByteArray("Data"));
            NibbleArray addNibbles = compoundTagAt.hasKey("Add", 7) ? new NibbleArray(compoundTagAt.getByteArray("Add")) : null;
            char[] chars = new char[byteArray.length];

            for (int blockIndex = 0; blockIndex < chars.length; blockIndex++)
            {
                int x = blockIndex & 15;
                int y = blockIndex >> 8 & 15;
                int z = blockIndex >> 4 & 15;
                int blockIdHighBits = addNibbles != null ? addNibbles.get(x, y, z) : 0;
                chars[blockIndex] = (char)(blockIdHighBits << 12 | (byteArray[blockIndex] & 255) << 4 | nibbleArray.get(x, y, z));
            }

            extendedBlockStorage.setData(chars);
            extendedBlockStorage.setBlocklightArray(new NibbleArray(compoundTagAt.getByteArray("BlockLight")));

            if (storeSkylight)
            {
                extendedBlockStorage.setSkylightArray(new NibbleArray(compoundTagAt.getByteArray("SkyLight")));
            }

            extendedBlockStorage.removeInvalidBlocks();
            extendedBlockStorages[sectionY] = extendedBlockStorage;
        }

        chunk.setStorageArrays(extendedBlockStorages);

        if (compound.hasKey("Biomes", 7))
        {
            chunk.setBiomeArray(compound.getByteArray("Biomes"));
        }

        NBTTagList entityTags = compound.getTagList("Entities", 10);

        if (entityTags != null)
        {
            for (int entityIndex = 0; entityIndex < entityTags.tagCount(); entityIndex++)
            {
                NBTTagCompound entityTag = entityTags.getCompoundTagAt(entityIndex);
                Entity entity = EntityList.createEntityFromNBT(entityTag, worldIn);
                chunk.setHasEntities(true);

                if (entity != null)
                {
                    chunk.addEntity(entity);
                    Entity rider = entity;

                    for (NBTTagCompound nbtTagCompound = entityTag;
                            nbtTagCompound.hasKey("Riding", 10);
                            nbtTagCompound = nbtTagCompound.getCompoundTag("Riding")
                        )
                    {
                        Entity mount = EntityList.createEntityFromNBT(nbtTagCompound.getCompoundTag("Riding"), worldIn);

                        if (mount != null)
                        {
                            chunk.addEntity(mount);
                            rider.mountEntity(mount);
                        }

                        rider = mount;
                    }
                }
            }
        }

        NBTTagList tileEntityTags = compound.getTagList("TileEntities", 10);

        if (tileEntityTags != null)
        {
            for (int tileEntityIndex = 0; tileEntityIndex < tileEntityTags.tagCount(); tileEntityIndex++)
            {
                NBTTagCompound tileEntityTag = tileEntityTags.getCompoundTagAt(tileEntityIndex);
                TileEntity tileEntity = TileEntity.createAndLoadEntity(tileEntityTag);

                if (tileEntity != null)
                {
                    chunk.addTileEntity(tileEntity);
                }
            }
        }

        if (compound.hasKey("TileTicks", 9))
        {
            NBTTagList tileTickTags = compound.getTagList("TileTicks", 10);

            if (tileTickTags != null)
            {
                for (int tileTickIndex = 0; tileTickIndex < tileTickTags.tagCount(); tileTickIndex++)
                {
                    NBTTagCompound tileTickTag = tileTickTags.getCompoundTagAt(tileTickIndex);
                    Block block;

                    if (tileTickTag.hasKey("i", 8))
                    {
                        block = Block.getBlockFromName(tileTickTag.getString("i"));
                    }
                    else
                    {
                        block = Block.getBlockById(tileTickTag.getInteger("i"));
                    }

                    worldIn.scheduleBlockUpdate(
                        new BlockPos(tileTickTag.getInteger("x"), tileTickTag.getInteger("y"), tileTickTag.getInteger("z")),
                        block,
                        tileTickTag.getInteger("t"),
                        tileTickTag.getInteger("p")
                    );
                }
            }
        }

        return chunk;
    }
}
