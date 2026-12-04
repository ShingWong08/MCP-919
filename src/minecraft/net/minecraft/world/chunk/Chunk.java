package net.minecraft.world.chunk;

import com.google.common.base.Predicate;
import com.google.common.collect.Maps;
import com.google.common.collect.Queues;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ReportedException;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.ChunkProviderDebug;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Chunk
{
    private static final Logger logger = LogManager.getLogger();
    private final ExtendedBlockStorage[] storageArrays = new ExtendedBlockStorage[16];
    private final byte[] blockBiomeArray = new byte[256];
    private final int[] precipitationHeightMap = new int[256];
    private final boolean[] updateSkylightColumns = new boolean[256];
    private boolean isChunkLoaded;
    private final World worldObj;
    private final int[] heightMap;
    public final int xPosition;
    public final int zPosition;
    private boolean isGapLightingUpdated;
    private final Map<BlockPos, TileEntity> chunkTileEntityMap = Maps.newHashMap();
    private final ClassInheritanceMultiMap<Entity>[] entityLists;
    private boolean isTerrainPopulated;
    private boolean isLightPopulated;
    private boolean ticked;
    private boolean isModified;
    private boolean hasEntities;
    private long lastSaveTime;
    private int heightMapMinimum;
    private long inhabitedTime;
    private int queuedLightChecks = 4096;
    private ConcurrentLinkedQueue<BlockPos> tileEntityPosQueue = Queues.newConcurrentLinkedQueue();

    public Chunk(World worldIn, int x, int z)
    {
        this.entityLists = new ClassInheritanceMultiMap[16];
        this.worldObj = worldIn;
        this.xPosition = x;
        this.zPosition = z;
        this.heightMap = new int[256];

        for (int index = 0; index < this.entityLists.length; index++)
        {
            this.entityLists[index] = new ClassInheritanceMultiMap<>(Entity.class);
        }

        Arrays.fill(this.precipitationHeightMap, -999);
        Arrays.fill(this.blockBiomeArray, (byte) -1);
    }

    public Chunk(World worldIn, ChunkPrimer primer, int x, int z)
    {
        this(worldIn, x, z);
        int worldHeight = 256;
        boolean storeSkylight = !worldIn.provider.getHasNoSky();

        for (int index = 0; index < 16; index++)
        {
            for (int localZ = 0; localZ < 16; localZ++)
            {
                for (int blockY = 0; blockY < worldHeight; blockY++)
                {
                    int primerIndex = index * worldHeight * 16 | localZ * worldHeight | blockY;
                    IBlockState blockState = primer.getBlockState(primerIndex);

                    if (blockState.getBlock().getMaterial() != Material.air)
                    {
                        int sectionIndex = blockY >> 4;

                        if (this.storageArrays[sectionIndex] == null)
                        {
                            this.storageArrays[sectionIndex] = new ExtendedBlockStorage(sectionIndex << 4, storeSkylight);
                        }

                        this.storageArrays[sectionIndex].set(index, blockY & 15, localZ, blockState);
                    }
                }
            }
        }
    }

    public boolean isAtLocation(int x, int z)
    {
        return x == this.xPosition && z == this.zPosition;
    }

    public int getHeight(BlockPos pos)
    {
        return this.getHeightValue(pos.getX() & 15, pos.getZ() & 15);
    }

    public int getHeightValue(int x, int z)
    {
        return this.heightMap[z << 4 | x];
    }

    public int getTopFilledSegment()
    {
        for (int index = this.storageArrays.length - 1; index >= 0; index--)
        {
            if (this.storageArrays[index] != null)
            {
                return this.storageArrays[index].getYLocation();
            }
        }

        return 0;
    }

    public ExtendedBlockStorage[] getBlockStorageArray()
    {
        return this.storageArrays;
    }

    protected void generateHeightMap()
    {
        int topFilledSegment = this.getTopFilledSegment();
        this.heightMapMinimum = Integer.MAX_VALUE;

        for (int index = 0; index < 16; index++)
        {
            for (int localZ = 0; localZ < 16; localZ++)
            {
                this.precipitationHeightMap[index + (localZ << 4)] = -999;

                for (int height = topFilledSegment + 16; height > 0; height--)
                {
                    Block block = this.getBlock0(index, height - 1, localZ);

                    if (block.getLightOpacity() != 0)
                    {
                        this.heightMap[localZ << 4 | index] = height;

                        if (height < this.heightMapMinimum)
                        {
                            this.heightMapMinimum = height;
                        }

                        break;
                    }
                }
            }
        }

        this.isModified = true;
    }

    public void generateSkylightMap()
    {
        int topFilledSegment = this.getTopFilledSegment();
        this.heightMapMinimum = Integer.MAX_VALUE;

        for (int index = 0; index < 16; index++)
        {
            for (int localZ = 0; localZ < 16; localZ++)
            {
                this.precipitationHeightMap[index + (localZ << 4)] = -999;

                for (int height = topFilledSegment + 16; height > 0; height--)
                {
                    if (this.getBlockLightOpacity(index, height - 1, localZ) != 0)
                    {
                        this.heightMap[localZ << 4 | index] = height;

                        if (height < this.heightMapMinimum)
                        {
                            this.heightMapMinimum = height;
                        }

                        break;
                    }
                }

                if (!this.worldObj.provider.getHasNoSky())
                {
                    int value = 15;
                    int y = topFilledSegment + 16 - 1;

                    while (true)
                    {
                        int blockLightOpacity = this.getBlockLightOpacity(index, y, localZ);

                        if (blockLightOpacity == 0 && value != 15)
                        {
                            blockLightOpacity = 1;
                        }

                        value -= blockLightOpacity;

                        if (value > 0)
                        {
                            ExtendedBlockStorage extendedBlockStorage = this.storageArrays[y >> 4];

                            if (extendedBlockStorage != null)
                            {
                                extendedBlockStorage.setExtSkylightValue(index, y & 15, localZ, value);
                                this.worldObj.notifyLightSet(new BlockPos((this.xPosition << 4) + index, y, (this.zPosition << 4) + localZ));
                            }
                        }

                        if (--y <= 0 || value <= 0)
                        {
                            break;
                        }
                    }
                }
            }
        }

        this.isModified = true;
    }

    private void propagateSkylightOcclusion(int x, int z)
    {
        this.updateSkylightColumns[x + z * 16] = true;
        this.isGapLightingUpdated = true;
    }

    private void recheckGaps(boolean onlyOne)
    {
        this.worldObj.theProfiler.startSection("recheckGaps");

        if (this.worldObj.isAreaLoaded(new BlockPos(this.xPosition * 16 + 8, 0, this.zPosition * 16 + 8), 16))
        {
            for (int index = 0; index < 16; index++)
            {
                for (int localZ = 0; localZ < 16; localZ++)
                {
                    if (this.updateSkylightColumns[index + localZ * 16])
                    {
                        this.updateSkylightColumns[index + localZ * 16] = false;
                        int heightValue = this.getHeightValue(index, localZ);
                        int x = this.xPosition * 16 + index;
                        int z = this.zPosition * 16 + localZ;
                        int maxValue = Integer.MAX_VALUE;

                        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
                        {
                            maxValue = Math.min(maxValue, this.worldObj.getChunksLowestHorizon(x + facing.getFrontOffsetX(), z + facing.getFrontOffsetZ()));
                        }

                        this.checkSkylightNeighborHeight(x, z, maxValue);

                        for (EnumFacing neighborFacing : EnumFacing.Plane.HORIZONTAL)
                        {
                            this.checkSkylightNeighborHeight(x + neighborFacing.getFrontOffsetX(), z + neighborFacing.getFrontOffsetZ(), heightValue);
                        }

                        if (onlyOne)
                        {
                            this.worldObj.theProfiler.endSection();
                            return;
                        }
                    }
                }
            }

            this.isGapLightingUpdated = false;
        }

        this.worldObj.theProfiler.endSection();
    }

    private void checkSkylightNeighborHeight(int x, int z, int maxValue)
    {
        int y = this.worldObj.getHeight(new BlockPos(x, 0, z)).getY();

        if (y > maxValue)
        {
            this.updateSkylightNeighborHeight(x, z, maxValue, y + 1);
        }
        else if (y < maxValue)
        {
            this.updateSkylightNeighborHeight(x, z, y, maxValue + 1);
        }
    }

    private void updateSkylightNeighborHeight(int x, int z, int startY, int endY)
    {
        if (endY > startY && this.worldObj.isAreaLoaded(new BlockPos(x, 0, z), 16))
        {
            for (int index = startY; index < endY; index++)
            {
                this.worldObj.checkLightFor(EnumSkyBlock.SKY, new BlockPos(x, index, z));
            }

            this.isModified = true;
        }
    }

    private void relightBlock(int x, int y, int z)
    {
        int oldHeight = this.heightMap[z << 4 | x] & 0xFF;
        int newHeight = oldHeight;

        if (y > oldHeight)
        {
            newHeight = y;
        }

        while (newHeight > 0 && this.getBlockLightOpacity(x, newHeight - 1, z) == 0)
        {
            newHeight--;
        }

        if (newHeight != oldHeight)
        {
            this.worldObj.markBlocksDirtyVertical(x + this.xPosition * 16, z + this.zPosition * 16, newHeight, oldHeight);
            this.heightMap[z << 4 | x] = newHeight;
            int blockX = this.xPosition * 16 + x;
            int blockZ = this.zPosition * 16 + z;

            if (!this.worldObj.provider.getHasNoSky())
            {
                if (newHeight < oldHeight)
                {
                    for (int index = newHeight; index < oldHeight; index++)
                    {
                        ExtendedBlockStorage extendedBlockStorage = this.storageArrays[index >> 4];

                        if (extendedBlockStorage != null)
                        {
                            extendedBlockStorage.setExtSkylightValue(x, index & 15, z, 15);
                            this.worldObj.notifyLightSet(new BlockPos((this.xPosition << 4) + x, index, (this.zPosition << 4) + z));
                        }
                    }
                }
                else
                {
                    for (int shadedY = oldHeight; shadedY < newHeight; shadedY++)
                    {
                        ExtendedBlockStorage shadedStorage = this.storageArrays[shadedY >> 4];

                        if (shadedStorage != null)
                        {
                            shadedStorage.setExtSkylightValue(x, shadedY & 15, z, 0);
                            this.worldObj.notifyLightSet(new BlockPos((this.xPosition << 4) + x, shadedY, (this.zPosition << 4) + z));
                        }
                    }
                }

                int value = 15;

                while (newHeight > 0 && value > 0)
                {
                    int blockLightOpacity = this.getBlockLightOpacity(x, --newHeight, z);

                    if (blockLightOpacity == 0)
                    {
                        blockLightOpacity = 1;
                    }

                    value -= blockLightOpacity;

                    if (value < 0)
                    {
                        value = 0;
                    }

                    ExtendedBlockStorage lightStorage = this.storageArrays[newHeight >> 4];

                    if (lightStorage != null)
                    {
                        lightStorage.setExtSkylightValue(x, newHeight & 15, z, value);
                    }
                }
            }

            int heightMapMinimum = this.heightMap[z << 4 | x];
            int startY = oldHeight;
            int endY = heightMapMinimum;

            if (endY < startY)
            {
                int swapY = startY;
                startY = endY;
                endY = swapY;
            }

            if (heightMapMinimum < this.heightMapMinimum)
            {
                this.heightMapMinimum = heightMapMinimum;
            }

            if (!this.worldObj.provider.getHasNoSky())
            {
                for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
                {
                    this.updateSkylightNeighborHeight(blockX + facing.getFrontOffsetX(), blockZ + facing.getFrontOffsetZ(), startY, endY);
                }

                this.updateSkylightNeighborHeight(blockX, blockZ, startY, endY);
            }

            this.isModified = true;
        }
    }

    public int getBlockLightOpacity(BlockPos pos)
    {
        return this.getBlock(pos).getLightOpacity();
    }

    private int getBlockLightOpacity(int x, int y, int z)
    {
        return this.getBlock0(x, y, z).getLightOpacity();
    }

    private Block getBlock0(int x, int y, int z)
    {
        Block air = Blocks.air;

        if (y >= 0 && y >> 4 < this.storageArrays.length)
        {
            ExtendedBlockStorage extendedBlockStorage = this.storageArrays[y >> 4];

            if (extendedBlockStorage != null)
            {
                try
                {
                    air = extendedBlockStorage.getBlockByExtId(x, y & 15, z);
                }
                catch (Throwable throwable)
                {
                    CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Getting block");
                    throw new ReportedException(crashReport);
                }
            }
        }

        return air;
    }

    public Block getBlock(final int x, final int y, final int z)
    {
        try
        {
            return this.getBlock0(x & 15, y, z & 15);
        }
        catch (ReportedException reportedException)
        {
            CrashReportCategory crashReportCategory = reportedException.getCrashReport().makeCategory("Block being got");
            crashReportCategory.addCrashSectionCallable(
                "Location",
                new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return CrashReportCategory.getCoordinateInfo(
                                   new BlockPos(Chunk.this.xPosition * 16 + x, y, Chunk.this.zPosition * 16 + z)
                               );
                    }
                }
            );
            throw reportedException;
        }
    }

    public Block getBlock(final BlockPos pos)
    {
        try
        {
            return this.getBlock0(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
        }
        catch (ReportedException reportedException)
        {
            CrashReportCategory crashReportCategory = reportedException.getCrashReport().makeCategory("Block being got");
            crashReportCategory.addCrashSectionCallable("Location", new Callable<String>()
            {
                public String call() throws Exception
                {
                    return CrashReportCategory.getCoordinateInfo(pos);
                }
            });
            throw reportedException;
        }
    }

    public IBlockState getBlockState(final BlockPos pos)
    {
        if (this.worldObj.getWorldType() == WorldType.DEBUG_WORLD)
        {
            IBlockState blockState = null;

            if (pos.getY() == 60)
            {
                blockState = Blocks.barrier.getDefaultState();
            }

            if (pos.getY() == 70)
            {
                blockState = ChunkProviderDebug.getBlockStateFor(pos.getX(), pos.getZ());
            }

            return blockState == null ? Blocks.air.getDefaultState() : blockState;
        }
        else
        {
            try
            {
                if (pos.getY() >= 0 && pos.getY() >> 4 < this.storageArrays.length)
                {
                    ExtendedBlockStorage extendedBlockStorage = this.storageArrays[pos.getY() >> 4];

                    if (extendedBlockStorage != null)
                    {
                        int x = pos.getX() & 15;
                        int y = pos.getY() & 15;
                        int z = pos.getZ() & 15;
                        return extendedBlockStorage.get(x, y, z);
                    }
                }

                return Blocks.air.getDefaultState();
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Getting block state");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Block being got");
                crashReportCategory.addCrashSectionCallable("Location", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return CrashReportCategory.getCoordinateInfo(pos);
                    }
                });
                throw new ReportedException(crashReport);
            }
        }
    }

    private int getBlockMetadata(int x, int y, int z)
    {
        if (y >> 4 >= this.storageArrays.length)
        {
            return 0;
        }

        ExtendedBlockStorage extendedBlockStorage = this.storageArrays[y >> 4];
        return extendedBlockStorage != null ? extendedBlockStorage.getExtBlockMetadata(x, y & 15, z) : 0;
    }

    public int getBlockMetadata(BlockPos pos)
    {
        return this.getBlockMetadata(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
    }

    public IBlockState setBlockState(BlockPos pos, IBlockState state)
    {
        int x = pos.getX() & 15;
        int y = pos.getY();
        int z = pos.getZ() & 15;
        int columnIndex = z << 4 | x;

        if (y >= this.precipitationHeightMap[columnIndex] - 1)
        {
            this.precipitationHeightMap[columnIndex] = -999;
        }

        int columnHeight = this.heightMap[columnIndex];
        IBlockState blockState = this.getBlockState(pos);

        if (blockState == state)
        {
            return null;
        }

        Block block = state.getBlock();
        Block oldBlock = blockState.getBlock();
        ExtendedBlockStorage extendedBlockStorage = this.storageArrays[y >> 4];
        boolean shouldRegenerateSkylight = false;

        if (extendedBlockStorage == null)
        {
            if (block == Blocks.air)
            {
                return null;
            }

            extendedBlockStorage = this.storageArrays[y >> 4] = new ExtendedBlockStorage(y >> 4 << 4, !this.worldObj.provider.getHasNoSky());
            shouldRegenerateSkylight = y >= columnHeight;
        }

        extendedBlockStorage.set(x, y & 15, z, state);

        if (oldBlock != block)
        {
            if (!this.worldObj.isRemote)
            {
                oldBlock.breakBlock(this.worldObj, pos, blockState);
            }
            else if (oldBlock instanceof ITileEntityProvider)
            {
                this.worldObj.removeTileEntity(pos);
            }
        }

        if (extendedBlockStorage.getBlockByExtId(x, y & 15, z) != block)
        {
            return null;
        }

        if (shouldRegenerateSkylight)
        {
            this.generateSkylightMap();
        }
        else
        {
            int lightOpacity = block.getLightOpacity();
            int oldLightOpacity = oldBlock.getLightOpacity();

            if (lightOpacity > 0)
            {
                if (y >= columnHeight)
                {
                    this.relightBlock(x, y + 1, z);
                }
            }
            else if (y == columnHeight - 1)
            {
                this.relightBlock(x, y, z);
            }

            if (lightOpacity != oldLightOpacity && (lightOpacity < oldLightOpacity || this.getLightFor(EnumSkyBlock.SKY, pos) > 0 || this.getLightFor(EnumSkyBlock.BLOCK, pos) > 0))
            {
                this.propagateSkylightOcclusion(x, z);
            }
        }

        if (oldBlock instanceof ITileEntityProvider)
        {
            TileEntity tileEntity = this.getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK);

            if (tileEntity != null)
            {
                tileEntity.updateContainingBlockInfo();
            }
        }

        if (!this.worldObj.isRemote && oldBlock != block)
        {
            block.onBlockAdded(this.worldObj, pos, state);
        }

        if (block instanceof ITileEntityProvider)
        {
            TileEntity newTileEntity = this.getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK);

            if (newTileEntity == null)
            {
                newTileEntity = ((ITileEntityProvider)block).createNewTileEntity(this.worldObj, block.getMetaFromState(state));
                this.worldObj.setTileEntity(pos, newTileEntity);
            }

            if (newTileEntity != null)
            {
                newTileEntity.updateContainingBlockInfo();
            }
        }

        this.isModified = true;
        return blockState;
    }

    public int getLightFor(EnumSkyBlock type, BlockPos pos)
    {
        int x = pos.getX() & 15;
        int y = pos.getY();
        int z = pos.getZ() & 15;
        ExtendedBlockStorage extendedBlockStorage = this.storageArrays[y >> 4];

        if (extendedBlockStorage == null)
        {
            return this.canSeeSky(pos) ? type.defaultLightValue : 0;
        }
        else if (type == EnumSkyBlock.SKY)
        {
            return this.worldObj.provider.getHasNoSky() ? 0 : extendedBlockStorage.getExtSkylightValue(x, y & 15, z);
        }
        else
        {
            return type == EnumSkyBlock.BLOCK ? extendedBlockStorage.getExtBlocklightValue(x, y & 15, z) : type.defaultLightValue;
        }
    }

    public void setLightFor(EnumSkyBlock type, BlockPos pos, int value)
    {
        int x = pos.getX() & 15;
        int y = pos.getY();
        int z = pos.getZ() & 15;
        ExtendedBlockStorage extendedBlockStorage = this.storageArrays[y >> 4];

        if (extendedBlockStorage == null)
        {
            extendedBlockStorage = this.storageArrays[y >> 4] = new ExtendedBlockStorage(y >> 4 << 4, !this.worldObj.provider.getHasNoSky());
            this.generateSkylightMap();
        }

        this.isModified = true;

        if (type == EnumSkyBlock.SKY)
        {
            if (!this.worldObj.provider.getHasNoSky())
            {
                extendedBlockStorage.setExtSkylightValue(x, y & 15, z, value);
            }
        }
        else if (type == EnumSkyBlock.BLOCK)
        {
            extendedBlockStorage.setExtBlocklightValue(x, y & 15, z, value);
        }
    }

    public int getLightSubtracted(BlockPos pos, int amount)
    {
        int x = pos.getX() & 15;
        int y = pos.getY();
        int z = pos.getZ() & 15;
        ExtendedBlockStorage extendedBlockStorage = this.storageArrays[y >> 4];

        if (extendedBlockStorage == null)
        {
            return !this.worldObj.provider.getHasNoSky() && amount < EnumSkyBlock.SKY.defaultLightValue
                   ? EnumSkyBlock.SKY.defaultLightValue - amount
                   : 0;
        }

        int lightValue = this.worldObj.provider.getHasNoSky() ? 0 : extendedBlockStorage.getExtSkylightValue(x, y & 15, z);
        lightValue -= amount;
        int extBlocklightValue = extendedBlockStorage.getExtBlocklightValue(x, y & 15, z);

        if (extBlocklightValue > lightValue)
        {
            lightValue = extBlocklightValue;
        }

        return lightValue;
    }

    public void addEntity(Entity entityIn)
    {
        this.hasEntities = true;
        int entityChunkX = MathHelper.floor_double(entityIn.posX / 16.0);
        int entityChunkZ = MathHelper.floor_double(entityIn.posZ / 16.0);

        if (entityChunkX != this.xPosition || entityChunkZ != this.zPosition)
        {
            logger.warn(
                "Wrong location! (" + entityChunkX + ", " + entityChunkZ + ") should be (" + this.xPosition + ", " + this.zPosition + "), " + entityIn,
                new Object[] {entityIn}
            );
            entityIn.setDead();
        }

        int chunkCoordY = MathHelper.floor_double(entityIn.posY / 16.0);

        if (chunkCoordY < 0)
        {
            chunkCoordY = 0;
        }

        if (chunkCoordY >= this.entityLists.length)
        {
            chunkCoordY = this.entityLists.length - 1;
        }

        entityIn.addedToChunk = true;
        entityIn.chunkCoordX = this.xPosition;
        entityIn.chunkCoordY = chunkCoordY;
        entityIn.chunkCoordZ = this.zPosition;
        this.entityLists[chunkCoordY].add(entityIn);
    }

    public void removeEntity(Entity entityIn)
    {
        this.removeEntityAtIndex(entityIn, entityIn.chunkCoordY);
    }

    public void removeEntityAtIndex(Entity entityIn, int index)
    {
        if (index < 0)
        {
            index = 0;
        }

        if (index >= this.entityLists.length)
        {
            index = this.entityLists.length - 1;
        }

        this.entityLists[index].remove(entityIn);
    }

    public boolean canSeeSky(BlockPos pos)
    {
        int localX = pos.getX() & 15;
        int y = pos.getY();
        int localZ = pos.getZ() & 15;
        return y >= this.heightMap[localZ << 4 | localX];
    }

    private TileEntity createNewTileEntity(BlockPos pos)
    {
        Block block = this.getBlock(pos);
        return !block.hasTileEntity() ? null : ((ITileEntityProvider)block).createNewTileEntity(this.worldObj, this.getBlockMetadata(pos));
    }

    public TileEntity getTileEntity(BlockPos pos, Chunk.EnumCreateEntityType creationMode)
    {
        TileEntity tileEntity = this.chunkTileEntityMap.get(pos);

        if (tileEntity == null)
        {
            if (creationMode == Chunk.EnumCreateEntityType.IMMEDIATE)
            {
                tileEntity = this.createNewTileEntity(pos);
                this.worldObj.setTileEntity(pos, tileEntity);
            }
            else if (creationMode == Chunk.EnumCreateEntityType.QUEUED)
            {
                this.tileEntityPosQueue.add(pos);
            }
        }
        else if (tileEntity.isInvalid())
        {
            this.chunkTileEntityMap.remove(pos);
            return null;
        }

        return tileEntity;
    }

    public void addTileEntity(TileEntity tileEntityIn)
    {
        this.addTileEntity(tileEntityIn.getPos(), tileEntityIn);

        if (this.isChunkLoaded)
        {
            this.worldObj.addTileEntity(tileEntityIn);
        }
    }

    public void addTileEntity(BlockPos pos, TileEntity tileEntityIn)
    {
        tileEntityIn.setWorldObj(this.worldObj);
        tileEntityIn.setPos(pos);

        if (this.getBlock(pos) instanceof ITileEntityProvider)
        {
            if (this.chunkTileEntityMap.containsKey(pos))
            {
                this.chunkTileEntityMap.get(pos).invalidate();
            }

            tileEntityIn.validate();
            this.chunkTileEntityMap.put(pos, tileEntityIn);
        }
    }

    public void removeTileEntity(BlockPos pos)
    {
        if (this.isChunkLoaded)
        {
            TileEntity tileEntity = this.chunkTileEntityMap.remove(pos);

            if (tileEntity != null)
            {
                tileEntity.invalidate();
            }
        }
    }

    public void onChunkLoad()
    {
        this.isChunkLoaded = true;
        this.worldObj.addTileEntities(this.chunkTileEntityMap.values());

        for (int index = 0; index < this.entityLists.length; index++)
        {
            for (Entity entity : this.entityLists[index])
            {
                entity.onChunkLoad();
            }

            this.worldObj.loadEntities(this.entityLists[index]);
        }
    }

    public void onChunkUnload()
    {
        this.isChunkLoaded = false;

        for (TileEntity tileEntity : this.chunkTileEntityMap.values())
        {
            this.worldObj.markTileEntityForRemoval(tileEntity);
        }

        for (int index = 0; index < this.entityLists.length; index++)
        {
            this.worldObj.unloadEntities(this.entityLists[index]);
        }
    }

    public void setChunkModified()
    {
        this.isModified = true;
    }

    public void getEntitiesWithinAABBForEntity(Entity entityIn, AxisAlignedBB aabb, List<Entity> listToFill, Predicate<? super Entity> filter)
    {
        int minSection = MathHelper.floor_double((aabb.minY - 2.0) / 16.0);
        int maxSection = MathHelper.floor_double((aabb.maxY + 2.0) / 16.0);
        minSection = MathHelper.clamp_int(minSection, 0, this.entityLists.length - 1);
        maxSection = MathHelper.clamp_int(maxSection, 0, this.entityLists.length - 1);

        for (int index = minSection; index <= maxSection; index++)
        {
            if (!this.entityLists[index].isEmpty())
            {
                for (Entity entity : this.entityLists[index])
                {
                    if (entity.getEntityBoundingBox().intersectsWith(aabb) && entity != entityIn)
                    {
                        if (filter == null || filter.apply(entity))
                        {
                            listToFill.add(entity);
                        }

                        Entity[] parts = entity.getParts();

                        if (parts != null)
                        {
                            for (int partIndex = 0; partIndex < parts.length; partIndex++)
                            {
                                entity = parts[partIndex];

                                if (entity != entityIn && entity.getEntityBoundingBox().intersectsWith(aabb) && (filter == null || filter.apply(entity)))
                                {
                                    listToFill.add(entity);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public <T extends Entity> void getEntitiesOfTypeWithinAAAB(
        Class<? extends T> entityClass, AxisAlignedBB aabb, List<T> listToFill, Predicate<? super T> filter
    )
    {
        int minSection = MathHelper.floor_double((aabb.minY - 2.0) / 16.0);
        int maxSection = MathHelper.floor_double((aabb.maxY + 2.0) / 16.0);
        minSection = MathHelper.clamp_int(minSection, 0, this.entityLists.length - 1);
        maxSection = MathHelper.clamp_int(maxSection, 0, this.entityLists.length - 1);

        for (int index = minSection; index <= maxSection; index++)
        {
            for (T entity : this.entityLists[index].getByClass(entityClass))
            {
                if (entity.getEntityBoundingBox().intersectsWith(aabb) && (filter == null || filter.apply(entity)))
                {
                    listToFill.add(entity);
                }
            }
        }
    }

    public boolean needsSaving(boolean saveAllChunks)
    {
        if (saveAllChunks)
        {
            if (this.hasEntities && this.worldObj.getTotalWorldTime() != this.lastSaveTime || this.isModified)
            {
                return true;
            }
        }
        else if (this.hasEntities && this.worldObj.getTotalWorldTime() >= this.lastSaveTime + 600L)
        {
            return true;
        }

        return this.isModified;
    }

    public Random getRandomWithSeed(long seed)
    {
        return new Random(
                   this.worldObj.getSeed()
                   + this.xPosition * this.xPosition * 4987142
                   + this.xPosition * 5947611
                   + this.zPosition * this.zPosition * 4392871L
                   + this.zPosition * 389711
                   ^ seed
               );
    }

    public boolean isEmpty()
    {
        return false;
    }

    public void populateChunk(IChunkProvider chunkProvider, IChunkProvider populatingProvider, int x, int z)
    {
        boolean hasNorthChunk = chunkProvider.chunkExists(x, z - 1);
        boolean hasEastChunk = chunkProvider.chunkExists(x + 1, z);
        boolean hasSouthChunk = chunkProvider.chunkExists(x, z + 1);
        boolean hasWestChunk = chunkProvider.chunkExists(x - 1, z);
        boolean hasNorthWestChunk = chunkProvider.chunkExists(x - 1, z - 1);
        boolean hasSouthEastChunk = chunkProvider.chunkExists(x + 1, z + 1);
        boolean hasSouthWestChunk = chunkProvider.chunkExists(x - 1, z + 1);
        boolean hasNorthEastChunk = chunkProvider.chunkExists(x + 1, z - 1);

        if (hasEastChunk && hasSouthChunk && hasSouthEastChunk)
        {
            if (!this.isTerrainPopulated)
            {
                chunkProvider.populate(populatingProvider, x, z);
            }
            else
            {
                chunkProvider.populateChunk(populatingProvider, this, x, z);
            }
        }

        if (hasWestChunk && hasSouthChunk && hasSouthWestChunk)
        {
            Chunk chunk = chunkProvider.provideChunk(x - 1, z);

            if (!chunk.isTerrainPopulated)
            {
                chunkProvider.populate(populatingProvider, x - 1, z);
            }
            else
            {
                chunkProvider.populateChunk(populatingProvider, chunk, x - 1, z);
            }
        }

        if (hasNorthChunk && hasEastChunk && hasNorthEastChunk)
        {
            Chunk northChunk = chunkProvider.provideChunk(x, z - 1);

            if (!northChunk.isTerrainPopulated)
            {
                chunkProvider.populate(populatingProvider, x, z - 1);
            }
            else
            {
                chunkProvider.populateChunk(populatingProvider, northChunk, x, z - 1);
            }
        }

        if (hasNorthWestChunk && hasNorthChunk && hasWestChunk)
        {
            Chunk northWestChunk = chunkProvider.provideChunk(x - 1, z - 1);

            if (!northWestChunk.isTerrainPopulated)
            {
                chunkProvider.populate(populatingProvider, x - 1, z - 1);
            }
            else
            {
                chunkProvider.populateChunk(populatingProvider, northWestChunk, x - 1, z - 1);
            }
        }
    }

    public BlockPos getPrecipitationHeight(BlockPos pos)
    {
        int localX = pos.getX() & 15;
        int localZ = pos.getZ() & 15;
        int columnIndex = localX | localZ << 4;
        BlockPos blockPos = new BlockPos(pos.getX(), this.precipitationHeightMap[columnIndex], pos.getZ());

        if (blockPos.getY() == -999)
        {
            int y = this.getTopFilledSegment() + 15;
            blockPos = new BlockPos(pos.getX(), y, pos.getZ());
            int precipitationY = -1;

            while (blockPos.getY() > 0 && precipitationY == -1)
            {
                Block block = this.getBlock(blockPos);
                Material material = block.getMaterial();

                if (!material.blocksMovement() && !material.isLiquid())
                {
                    blockPos = blockPos.down();
                }
                else
                {
                    precipitationY = blockPos.getY() + 1;
                }
            }

            this.precipitationHeightMap[columnIndex] = precipitationY;
        }

        return new BlockPos(pos.getX(), this.precipitationHeightMap[columnIndex], pos.getZ());
    }

    public void onTick(boolean skipRecheckGaps)
    {
        if (this.isGapLightingUpdated && !this.worldObj.provider.getHasNoSky() && !skipRecheckGaps)
        {
            this.recheckGaps(this.worldObj.isRemote);
        }

        this.ticked = true;

        if (!this.isLightPopulated && this.isTerrainPopulated)
        {
            this.checkLight();
        }

        while (!this.tileEntityPosQueue.isEmpty())
        {
            BlockPos blockPos = this.tileEntityPosQueue.poll();

            if (this.getTileEntity(blockPos, Chunk.EnumCreateEntityType.CHECK) == null && this.getBlock(blockPos).hasTileEntity())
            {
                TileEntity tileEntity = this.createNewTileEntity(blockPos);
                this.worldObj.setTileEntity(blockPos, tileEntity);
                this.worldObj.markBlockRangeForRenderUpdate(blockPos, blockPos);
            }
        }
    }

    public boolean isPopulated()
    {
        return this.ticked && this.isTerrainPopulated && this.isLightPopulated;
    }

    public ChunkCoordIntPair getChunkCoordIntPair()
    {
        return new ChunkCoordIntPair(this.xPosition, this.zPosition);
    }

    public boolean getAreLevelsEmpty(int startY, int endY)
    {
        if (startY < 0)
        {
            startY = 0;
        }

        if (endY >= 256)
        {
            endY = 255;
        }

        for (int index = startY; index <= endY; index += 16)
        {
            ExtendedBlockStorage extendedBlockStorage = this.storageArrays[index >> 4];

            if (extendedBlockStorage != null && !extendedBlockStorage.isEmpty())
            {
                return false;
            }
        }

        return true;
    }

    public void setStorageArrays(ExtendedBlockStorage[] newStorageArrays)
    {
        if (this.storageArrays.length != newStorageArrays.length)
        {
            logger.warn("Could not set level chunk sections, array length is " + newStorageArrays.length + " instead of " + this.storageArrays.length);
        }
        else
        {
            for (int index = 0; index < this.storageArrays.length; index++)
            {
                this.storageArrays[index] = newStorageArrays[index];
            }
        }
    }

    public void fillChunk(byte[] bytes, int sectionMask, boolean isFullChunk)
    {
        int byteOffset = 0;
        boolean storeSkylight = !this.worldObj.provider.getHasNoSky();

        for (int index = 0; index < this.storageArrays.length; index++)
        {
            if ((sectionMask & 1 << index) != 0)
            {
                if (this.storageArrays[index] == null)
                {
                    this.storageArrays[index] = new ExtendedBlockStorage(index << 4, storeSkylight);
                }

                char[] data = this.storageArrays[index].getData();

                for (int blockIndex = 0; blockIndex < data.length; blockIndex++)
                {
                    data[blockIndex] = (char)((bytes[byteOffset + 1] & 255) << 8 | bytes[byteOffset] & 0xFF);
                    byteOffset += 2;
                }
            }
            else if (isFullChunk && this.storageArrays[index] != null)
            {
                this.storageArrays[index] = null;
            }
        }

        for (int blockLightSection = 0; blockLightSection < this.storageArrays.length; blockLightSection++)
        {
            if ((sectionMask & 1 << blockLightSection) != 0 && this.storageArrays[blockLightSection] != null)
            {
                NibbleArray blocklightArray = this.storageArrays[blockLightSection].getBlocklightArray();
                System.arraycopy(bytes, byteOffset, blocklightArray.getData(), 0, blocklightArray.getData().length);
                byteOffset += blocklightArray.getData().length;
            }
        }

        if (storeSkylight)
        {
            for (int skyLightSection = 0; skyLightSection < this.storageArrays.length; skyLightSection++)
            {
                if ((sectionMask & 1 << skyLightSection) != 0 && this.storageArrays[skyLightSection] != null)
                {
                    NibbleArray skylightArray = this.storageArrays[skyLightSection].getSkylightArray();
                    System.arraycopy(bytes, byteOffset, skylightArray.getData(), 0, skylightArray.getData().length);
                    byteOffset += skylightArray.getData().length;
                }
            }
        }

        if (isFullChunk)
        {
            System.arraycopy(bytes, byteOffset, this.blockBiomeArray, 0, this.blockBiomeArray.length);
            byteOffset += this.blockBiomeArray.length;
        }

        for (int validatedSection = 0; validatedSection < this.storageArrays.length; validatedSection++)
        {
            if (this.storageArrays[validatedSection] != null && (sectionMask & 1 << validatedSection) != 0)
            {
                this.storageArrays[validatedSection].removeInvalidBlocks();
            }
        }

        this.isLightPopulated = true;
        this.isTerrainPopulated = true;
        this.generateHeightMap();

        for (TileEntity tileEntity : this.chunkTileEntityMap.values())
        {
            tileEntity.updateContainingBlockInfo();
        }
    }

    public BiomeGenBase getBiome(BlockPos pos, WorldChunkManager chunkManager)
    {
        int localX = pos.getX() & 15;
        int localZ = pos.getZ() & 15;
        int id = this.blockBiomeArray[localZ << 4 | localX] & 255;

        if (id == 255)
        {
            BiomeGenBase biomeGenerator = chunkManager.getBiomeGenerator(pos, BiomeGenBase.plains);
            id = biomeGenerator.biomeID;
            this.blockBiomeArray[localZ << 4 | localX] = (byte)(id & 0xFF);
        }

        BiomeGenBase biome = BiomeGenBase.getBiome(id);
        return biome == null ? BiomeGenBase.plains : biome;
    }

    public byte[] getBiomeArray()
    {
        return this.blockBiomeArray;
    }

    public void setBiomeArray(byte[] biomeArray)
    {
        if (this.blockBiomeArray.length != biomeArray.length)
        {
            logger.warn("Could not set level chunk biomes, array length is " + biomeArray.length + " instead of " + this.blockBiomeArray.length);
        }
        else
        {
            for (int index = 0; index < this.blockBiomeArray.length; index++)
            {
                this.blockBiomeArray[index] = biomeArray[index];
            }
        }
    }

    public void resetRelightChecks()
    {
        this.queuedLightChecks = 0;
    }

    public void enqueueRelightChecks()
    {
        BlockPos blockPos = new BlockPos(this.xPosition << 4, 0, this.zPosition << 4);

        for (int index = 0; index < 8; index++)
        {
            if (this.queuedLightChecks >= 4096)
            {
                return;
            }

            int sectionIndex = this.queuedLightChecks % 16;
            int x = this.queuedLightChecks / 16 % 16;
            int z = this.queuedLightChecks / 256;
            this.queuedLightChecks++;

            for (int sectionY = 0; sectionY < 16; sectionY++)
            {
                BlockPos checkPos = blockPos.add(x, (sectionIndex << 4) + sectionY, z);
                boolean isOnSectionEdge = sectionY == 0 || sectionY == 15 || x == 0 || x == 15 || z == 0 || z == 15;

                if (this.storageArrays[sectionIndex] == null && isOnSectionEdge
                        || this.storageArrays[sectionIndex] != null && this.storageArrays[sectionIndex].getBlockByExtId(x, sectionY, z).getMaterial() == Material.air)
                {
                    for (EnumFacing facing : EnumFacing.values())
                    {
                        BlockPos neighborPos = checkPos.offset(facing);

                        if (this.worldObj.getBlockState(neighborPos).getBlock().getLightValue() > 0)
                        {
                            this.worldObj.checkLight(neighborPos);
                        }
                    }

                    this.worldObj.checkLight(checkPos);
                }
            }
        }
    }

    /**
     * Marks the chunk populated, rechecks light in every column and then lets the neighbouring chunks recheck their
     * shared edges.
     */
    public void checkLight()
    {
        this.isTerrainPopulated = true;
        this.isLightPopulated = true;
        BlockPos blockPos = new BlockPos(this.xPosition << 4, 0, this.zPosition << 4);

        if (!this.worldObj.provider.getHasNoSky())
        {
            if (this.worldObj.isAreaLoaded(blockPos.add(-1, 0, -1), blockPos.add(16, this.worldObj.getSeaLevel(), 16)))
            {
                label44:

                for (int index = 0; index < 16; index++)
                {
                    for (int localZ = 0; localZ < 16; localZ++)
                    {
                        if (!this.checkColumnLight(index, localZ))
                        {
                            this.isLightPopulated = false;
                            break label44;
                        }
                    }
                }

                if (this.isLightPopulated)
                {
                    for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
                    {
                        int neighborOffset = facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? 16 : 1;
                        this.worldObj.getChunkFromBlockCoords(blockPos.offset(facing, neighborOffset)).checkLightSide(facing.getOpposite());
                    }

                    this.setSkylightUpdated();
                }
            }
            else
            {
                this.isLightPopulated = false;
            }
        }
    }

    private void setSkylightUpdated()
    {
        for (int index = 0; index < this.updateSkylightColumns.length; index++)
        {
            this.updateSkylightColumns[index] = true;
        }

        this.recheckGaps(false);
    }

    private void checkLightSide(EnumFacing facing)
    {
        if (this.isTerrainPopulated)
        {
            if (facing == EnumFacing.EAST)
            {
                for (int index = 0; index < 16; index++)
                {
                    this.checkColumnLight(15, index);
                }
            }
            else if (facing == EnumFacing.WEST)
            {
                for (int westEdgeZ = 0; westEdgeZ < 16; westEdgeZ++)
                {
                    this.checkColumnLight(0, westEdgeZ);
                }
            }
            else if (facing == EnumFacing.SOUTH)
            {
                for (int southEdgeX = 0; southEdgeX < 16; southEdgeX++)
                {
                    this.checkColumnLight(southEdgeX, 15);
                }
            }
            else if (facing == EnumFacing.NORTH)
            {
                for (int northEdgeX = 0; northEdgeX < 16; northEdgeX++)
                {
                    this.checkColumnLight(northEdgeX, 0);
                }
            }
        }
    }

    /**
     * Rechecks light for one block column of the chunk and returns false if a world light check failed.
     */
    private boolean checkColumnLight(int x, int z)
    {
        int topFilledSegment = this.getTopFilledSegment();
        boolean foundOpaqueBlock = false;
        boolean foundSolidBelowSea = false;
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos(
            (this.xPosition << 4) + x, 0, (this.zPosition << 4) + z
        );

        for (int index = topFilledSegment + 16 - 1; index > this.worldObj.getSeaLevel() || index > 0 && !foundSolidBelowSea; index--)
        {
            blockpos$mutableblockpos.set(blockpos$mutableblockpos.getX(), index, blockpos$mutableblockpos.getZ());
            int blockLightOpacity = this.getBlockLightOpacity(blockpos$mutableblockpos);

            if (blockLightOpacity == 255 && blockpos$mutableblockpos.getY() < this.worldObj.getSeaLevel())
            {
                foundSolidBelowSea = true;
            }

            if (!foundOpaqueBlock && blockLightOpacity > 0)
            {
                foundOpaqueBlock = true;
            }
            else if (foundOpaqueBlock && blockLightOpacity == 0 && !this.worldObj.checkLight(blockpos$mutableblockpos))
            {
                return false;
            }
        }

        for (int lowerY = blockpos$mutableblockpos.getY(); lowerY > 0; lowerY--)
        {
            blockpos$mutableblockpos.set(blockpos$mutableblockpos.getX(), lowerY, blockpos$mutableblockpos.getZ());

            if (this.getBlock(blockpos$mutableblockpos).getLightValue() > 0)
            {
                this.worldObj.checkLight(blockpos$mutableblockpos);
            }
        }

        return true;
    }

    public boolean isLoaded()
    {
        return this.isChunkLoaded;
    }

    public void setChunkLoaded(boolean loaded)
    {
        this.isChunkLoaded = loaded;
    }

    public World getWorld()
    {
        return this.worldObj;
    }

    public int[] getHeightMap()
    {
        return this.heightMap;
    }

    public void setHeightMap(int[] newHeightMap)
    {
        if (this.heightMap.length != newHeightMap.length)
        {
            logger.warn("Could not set level chunk heightmap, array length is " + newHeightMap.length + " instead of " + this.heightMap.length);
        }
        else
        {
            for (int index = 0; index < this.heightMap.length; index++)
            {
                this.heightMap[index] = newHeightMap[index];
            }
        }
    }

    public Map<BlockPos, TileEntity> getTileEntityMap()
    {
        return this.chunkTileEntityMap;
    }

    public ClassInheritanceMultiMap<Entity>[] getEntityLists()
    {
        return this.entityLists;
    }

    public boolean isTerrainPopulated()
    {
        return this.isTerrainPopulated;
    }

    public void setTerrainPopulated(boolean terrainPopulated)
    {
        this.isTerrainPopulated = terrainPopulated;
    }

    public boolean isLightPopulated()
    {
        return this.isLightPopulated;
    }

    public void setLightPopulated(boolean lightPopulated)
    {
        this.isLightPopulated = lightPopulated;
    }

    public void setModified(boolean modified)
    {
        this.isModified = modified;
    }

    public void setHasEntities(boolean hasEntitiesIn)
    {
        this.hasEntities = hasEntitiesIn;
    }

    public void setLastSaveTime(long saveTime)
    {
        this.lastSaveTime = saveTime;
    }

    public int getLowestHeight()
    {
        return this.heightMapMinimum;
    }

    public long getInhabitedTime()
    {
        return this.inhabitedTime;
    }

    public void setInhabitedTime(long newInhabitedTime)
    {
        this.inhabitedTime = newInhabitedTime;
    }

    public enum EnumCreateEntityType
    {
        IMMEDIATE,
        QUEUED,
        CHECK;
    }
}
