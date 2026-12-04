package net.minecraft.world;

import com.google.common.base.Predicate;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Calendar;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.IntHashMap;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ReportedException;
import net.minecraft.util.Vec3;
import net.minecraft.village.VillageCollection;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldInfo;

public abstract class World implements IBlockAccess
{
    private int seaLevel = 63;
    protected boolean scheduledUpdatesAreImmediate;
    public final List<Entity> loadedEntityList = Lists.newArrayList();
    protected final List<Entity> unloadedEntityList = Lists.newArrayList();
    public final List<TileEntity> loadedTileEntityList = Lists.newArrayList();
    public final List<TileEntity> tickableTileEntities = Lists.newArrayList();
    private final List<TileEntity> addedTileEntityList = Lists.newArrayList();
    private final List<TileEntity> tileEntitiesToBeRemoved = Lists.newArrayList();
    public final List<EntityPlayer> playerEntities = Lists.newArrayList();
    public final List<Entity> weatherEffects = Lists.newArrayList();
    protected final IntHashMap<Entity> entitiesById = new IntHashMap<>();
    private long cloudColour = 16777215L;
    private int skylightSubtracted;
    protected int updateLCG = new Random().nextInt();
    protected final int DIST_HASH_MAGIC = 1013904223;
    protected float prevRainingStrength;
    protected float rainingStrength;
    protected float prevThunderingStrength;
    protected float thunderingStrength;
    private int lastLightningBolt;
    public final Random rand = new Random();
    public final WorldProvider provider;
    protected List<IWorldAccess> worldAccesses = Lists.newArrayList();
    protected IChunkProvider chunkProvider;
    protected final ISaveHandler saveHandler;
    protected WorldInfo worldInfo;
    protected boolean findingSpawnPoint;
    protected MapStorage mapStorage;
    protected VillageCollection villageCollectionObj;
    public final Profiler theProfiler;
    private final Calendar theCalendar = Calendar.getInstance();
    protected Scoreboard worldScoreboard = new Scoreboard();
    public final boolean isRemote;
    protected Set<ChunkCoordIntPair> activeChunkSet = Sets.newHashSet();
    private int ambientTickCountdown = this.rand.nextInt(12000);
    protected boolean spawnHostileMobs = true;
    protected boolean spawnPeacefulMobs = true;
    private boolean processingLoadedTiles;
    private final WorldBorder worldBorder;
    int[] lightUpdateBlockList = new int[32768];

    protected World(ISaveHandler saveHandlerIn, WorldInfo info, WorldProvider providerIn, Profiler profilerIn, boolean client)
    {
        this.saveHandler = saveHandlerIn;
        this.theProfiler = profilerIn;
        this.worldInfo = info;
        this.provider = providerIn;
        this.isRemote = client;
        this.worldBorder = providerIn.getWorldBorder();
    }

    public World init()
    {
        return this;
    }

    @Override
    public BiomeGenBase getBiomeGenForCoords(final BlockPos pos)
    {
        if (this.isBlockLoaded(pos))
        {
            Chunk chunk = this.getChunkFromBlockCoords(pos);

            try
            {
                return chunk.getBiome(pos, this.provider.getWorldChunkManager());
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Getting biome");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Coordinates of biome request");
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
        else
        {
            return this.provider.getWorldChunkManager().getBiomeGenerator(pos, BiomeGenBase.plains);
        }
    }

    public WorldChunkManager getWorldChunkManager()
    {
        return this.provider.getWorldChunkManager();
    }

    protected abstract IChunkProvider createChunkProvider();

    public void initialize(WorldSettings settings)
    {
        this.worldInfo.setServerInitialized(true);
    }

    public void setInitialSpawnLocation()
    {
        this.setSpawnPoint(new BlockPos(8, 64, 8));
    }

    public Block getGroundAboveSeaLevel(BlockPos pos)
    {
        BlockPos blockPos = new BlockPos(pos.getX(), this.getSeaLevel(), pos.getZ());

        while (!this.isAirBlock(blockPos.up()))
        {
            blockPos = blockPos.up();
        }

        return this.getBlockState(blockPos).getBlock();
    }

    private boolean isValid(BlockPos pos)
    {
        return pos.getX() >= -30000000
               && pos.getZ() >= -30000000
               && pos.getX() < 30000000
               && pos.getZ() < 30000000
               && pos.getY() >= 0
               && pos.getY() < 256;
    }

    @Override
    public boolean isAirBlock(BlockPos pos)
    {
        return this.getBlockState(pos).getBlock().getMaterial() == Material.air;
    }

    public boolean isBlockLoaded(BlockPos pos)
    {
        return this.isBlockLoaded(pos, true);
    }

    public boolean isBlockLoaded(BlockPos pos, boolean allowEmpty)
    {
        return !this.isValid(pos) ? false : this.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4, allowEmpty);
    }

    public boolean isAreaLoaded(BlockPos center, int radius)
    {
        return this.isAreaLoaded(center, radius, true);
    }

    public boolean isAreaLoaded(BlockPos center, int radius, boolean allowEmpty)
    {
        return this.isAreaLoaded(
                   center.getX() - radius,
                   center.getY() - radius,
                   center.getZ() - radius,
                   center.getX() + radius,
                   center.getY() + radius,
                   center.getZ() + radius,
                   allowEmpty
               );
    }

    public boolean isAreaLoaded(BlockPos from, BlockPos to)
    {
        return this.isAreaLoaded(from, to, true);
    }

    public boolean isAreaLoaded(BlockPos from, BlockPos to, boolean allowEmpty)
    {
        return this.isAreaLoaded(
                   from.getX(),
                   from.getY(),
                   from.getZ(),
                   to.getX(),
                   to.getY(),
                   to.getZ(),
                   allowEmpty
               );
    }

    public boolean isAreaLoaded(StructureBoundingBox box)
    {
        return this.isAreaLoaded(box, true);
    }

    public boolean isAreaLoaded(StructureBoundingBox box, boolean allowEmpty)
    {
        return this.isAreaLoaded(
                   box.minX,
                   box.minY,
                   box.minZ,
                   box.maxX,
                   box.maxY,
                   box.maxZ,
                   allowEmpty
               );
    }

    private boolean isAreaLoaded(int xStart, int yStart, int zStart, int xEnd, int yEnd, int zEnd, boolean allowEmpty)
    {
        if (yEnd >= 0 && yStart < 256)
        {
            xStart >>= 4;
            zStart >>= 4;
            xEnd >>= 4;
            zEnd >>= 4;

            for (int index = xStart; index <= xEnd; index++)
            {
                for (int chunkZ = zStart; chunkZ <= zEnd; chunkZ++)
                {
                    if (!this.isChunkLoaded(index, chunkZ, allowEmpty))
                    {
                        return false;
                    }
                }
            }

            return true;
        }
        else
        {
            return false;
        }
    }

    protected boolean isChunkLoaded(int x, int z, boolean allowEmpty)
    {
        return this.chunkProvider.chunkExists(x, z)
               && (allowEmpty || !this.chunkProvider.provideChunk(x, z).isEmpty());
    }

    public Chunk getChunkFromBlockCoords(BlockPos pos)
    {
        return this.getChunkFromChunkCoords(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public Chunk getChunkFromChunkCoords(int chunkX, int chunkZ)
    {
        return this.chunkProvider.provideChunk(chunkX, chunkZ);
    }

    public boolean setBlockState(BlockPos pos, IBlockState newState, int flags)
    {
        if (!this.isValid(pos))
        {
            return false;
        }

        if (!this.isRemote && this.worldInfo.getTerrainType() == WorldType.DEBUG_WORLD)
        {
            return false;
        }

        Chunk chunk = this.getChunkFromBlockCoords(pos);
        Block block = newState.getBlock();
        IBlockState blockState = chunk.setBlockState(pos, newState);

        if (blockState == null)
        {
            return false;
        }

        Block previousBlock = blockState.getBlock();

        if (block.getLightOpacity() != previousBlock.getLightOpacity() || block.getLightValue() != previousBlock.getLightValue())
        {
            this.theProfiler.startSection("checkLight");
            this.checkLight(pos);
            this.theProfiler.endSection();
        }

        if ((flags & 2) != 0 && (!this.isRemote || (flags & 4) == 0) && chunk.isPopulated())
        {
            this.markBlockForUpdate(pos);
        }

        if (!this.isRemote && (flags & 1) != 0)
        {
            this.notifyNeighborsRespectDebug(pos, blockState.getBlock());

            if (block.hasComparatorInputOverride())
            {
                this.updateComparatorOutputLevel(pos, block);
            }
        }

        return true;
    }

    public boolean setBlockToAir(BlockPos pos)
    {
        return this.setBlockState(pos, Blocks.air.getDefaultState(), 3);
    }

    public boolean destroyBlock(BlockPos pos, boolean dropBlock)
    {
        IBlockState blockState = this.getBlockState(pos);
        Block block = blockState.getBlock();

        if (block.getMaterial() == Material.air)
        {
            return false;
        }

        this.playAuxSFX(2001, pos, Block.getStateId(blockState));

        if (dropBlock)
        {
            block.dropBlockAsItem(this, pos, blockState, 0);
        }

        return this.setBlockState(pos, Blocks.air.getDefaultState(), 3);
    }

    public boolean setBlockState(BlockPos pos, IBlockState state)
    {
        return this.setBlockState(pos, state, 3);
    }

    public void markBlockForUpdate(BlockPos pos)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).markBlockForUpdate(pos);
        }
    }

    public void notifyNeighborsRespectDebug(BlockPos pos, Block blockType)
    {
        if (this.worldInfo.getTerrainType() != WorldType.DEBUG_WORLD)
        {
            this.notifyNeighborsOfStateChange(pos, blockType);
        }
    }

    public void markBlocksDirtyVertical(int x1, int z1, int x2, int z2)
    {
        if (x2 > z2)
        {
            int lowerY = z2;
            z2 = x2;
            x2 = lowerY;
        }

        if (!this.provider.getHasNoSky())
        {
            for (int index = x2; index <= z2; index++)
            {
                this.checkLightFor(EnumSkyBlock.SKY, new BlockPos(x1, index, z1));
            }
        }

        this.markBlockRangeForRenderUpdate(x1, x2, z1, x1, z2, z1);
    }

    public void markBlockRangeForRenderUpdate(BlockPos rangeMin, BlockPos rangeMax)
    {
        this.markBlockRangeForRenderUpdate(
            rangeMin.getX(),
            rangeMin.getY(),
            rangeMin.getZ(),
            rangeMax.getX(),
            rangeMax.getY(),
            rangeMax.getZ()
        );
    }

    public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).markBlockRangeForRenderUpdate(x1, y1, z1, x2, y2, z2);
        }
    }

    public void notifyNeighborsOfStateChange(BlockPos pos, Block blockType)
    {
        this.notifyBlockOfStateChange(pos.west(), blockType);
        this.notifyBlockOfStateChange(pos.east(), blockType);
        this.notifyBlockOfStateChange(pos.down(), blockType);
        this.notifyBlockOfStateChange(pos.up(), blockType);
        this.notifyBlockOfStateChange(pos.north(), blockType);
        this.notifyBlockOfStateChange(pos.south(), blockType);
    }

    public void notifyNeighborsOfStateExcept(BlockPos pos, Block blockType, EnumFacing skipSide)
    {
        if (skipSide != EnumFacing.WEST)
        {
            this.notifyBlockOfStateChange(pos.west(), blockType);
        }

        if (skipSide != EnumFacing.EAST)
        {
            this.notifyBlockOfStateChange(pos.east(), blockType);
        }

        if (skipSide != EnumFacing.DOWN)
        {
            this.notifyBlockOfStateChange(pos.down(), blockType);
        }

        if (skipSide != EnumFacing.UP)
        {
            this.notifyBlockOfStateChange(pos.up(), blockType);
        }

        if (skipSide != EnumFacing.NORTH)
        {
            this.notifyBlockOfStateChange(pos.north(), blockType);
        }

        if (skipSide != EnumFacing.SOUTH)
        {
            this.notifyBlockOfStateChange(pos.south(), blockType);
        }
    }

    public void notifyBlockOfStateChange(BlockPos pos, final Block blockIn)
    {
        if (!this.isRemote)
        {
            IBlockState blockState = this.getBlockState(pos);

            try
            {
                blockState.getBlock().onNeighborBlockChange(this, pos, blockState, blockIn);
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Exception while updating neighbours");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Block being updated");
                crashReportCategory.addCrashSectionCallable(
                    "Source block type",
                    new Callable<String>()
                    {
                        public String call() throws Exception
                        {
                            try
                            {
                                return String.format(
                                           "ID #%d (%s // %s)", Block.getIdFromBlock(blockIn), blockIn.getUnlocalizedName(), blockIn.getClass().getCanonicalName()
                                       );
                            }
                            catch (Throwable blockInfoException)
                            {
                                return "ID #" + Block.getIdFromBlock(blockIn);
                            }
                        }
                    }
                );
                CrashReportCategory.addBlockInfo(crashReportCategory, pos, blockState);
                throw new ReportedException(crashReport);
            }
        }
    }

    public boolean isBlockTickPending(BlockPos pos, Block blockType)
    {
        return false;
    }

    public boolean canSeeSky(BlockPos pos)
    {
        return this.getChunkFromBlockCoords(pos).canSeeSky(pos);
    }

    public boolean canBlockSeeSky(BlockPos pos)
    {
        if (pos.getY() >= this.getSeaLevel())
        {
            return this.canSeeSky(pos);
        }

        BlockPos blockPos = new BlockPos(pos.getX(), this.getSeaLevel(), pos.getZ());

        if (!this.canSeeSky(blockPos))
        {
            return false;
        }

        for (BlockPos belowPos = blockPos.down(); belowPos.getY() > pos.getY(); belowPos = belowPos.down())
        {
            Block block = this.getBlockState(belowPos).getBlock();

            if (block.getLightOpacity() > 0 && !block.getMaterial().isLiquid())
            {
                return false;
            }
        }

        return true;
    }

    public int getLight(BlockPos pos)
    {
        if (pos.getY() < 0)
        {
            return 0;
        }

        if (pos.getY() >= 256)
        {
            pos = new BlockPos(pos.getX(), 255, pos.getZ());
        }

        return this.getChunkFromBlockCoords(pos).getLightSubtracted(pos, 0);
    }

    public int getLightFromNeighbors(BlockPos pos)
    {
        return this.getLight(pos, true);
    }

    public int getLight(BlockPos pos, boolean checkNeighbors)
    {
        if (pos.getX() < -30000000
                || pos.getZ() < -30000000
                || pos.getX() >= 30000000
                || pos.getZ() >= 30000000)
        {
            return 15;
        }

        if (checkNeighbors && this.getBlockState(pos).getBlock().getUseNeighborBrightness())
        {
            int light = this.getLight(pos.up(), false);
            int lightEast = this.getLight(pos.east(), false);
            int lightWest = this.getLight(pos.west(), false);
            int lightSouth = this.getLight(pos.south(), false);
            int lightNorth = this.getLight(pos.north(), false);

            if (lightEast > light)
            {
                light = lightEast;
            }

            if (lightWest > light)
            {
                light = lightWest;
            }

            if (lightSouth > light)
            {
                light = lightSouth;
            }

            if (lightNorth > light)
            {
                light = lightNorth;
            }

            return light;
        }
        else
        {
            if (pos.getY() < 0)
            {
                return 0;
            }

            if (pos.getY() >= 256)
            {
                pos = new BlockPos(pos.getX(), 255, pos.getZ());
            }

            Chunk chunk = this.getChunkFromBlockCoords(pos);
            return chunk.getLightSubtracted(pos, this.skylightSubtracted);
        }
    }

    public BlockPos getHeight(BlockPos pos)
    {
        int y;

        if (pos.getX() >= -30000000
                && pos.getZ() >= -30000000
                && pos.getX() < 30000000
                && pos.getZ() < 30000000)
        {
            if (this.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4, true))
            {
                y = this.getChunkFromChunkCoords(pos.getX() >> 4, pos.getZ() >> 4)
                    .getHeightValue(pos.getX() & 15, pos.getZ() & 15);
            }
            else
            {
                y = 0;
            }
        }
        else
        {
            y = this.getSeaLevel() + 1;
        }

        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    public int getChunksLowestHorizon(int x, int z)
    {
        if (x >= -30000000 && z >= -30000000 && x < 30000000 && z < 30000000)
        {
            if (!this.isChunkLoaded(x >> 4, z >> 4, true))
            {
                return 0;
            }

            Chunk chunk = this.getChunkFromChunkCoords(x >> 4, z >> 4);
            return chunk.getLowestHeight();
        }
        else
        {
            return this.getSeaLevel() + 1;
        }
    }

    public int getLightFromNeighborsFor(EnumSkyBlock type, BlockPos pos)
    {
        if (this.provider.getHasNoSky() && type == EnumSkyBlock.SKY)
        {
            return 0;
        }

        if (pos.getY() < 0)
        {
            pos = new BlockPos(pos.getX(), 0, pos.getZ());
        }

        if (!this.isValid(pos))
        {
            return type.defaultLightValue;
        }

        if (!this.isBlockLoaded(pos))
        {
            return type.defaultLightValue;
        }

        if (this.getBlockState(pos).getBlock().getUseNeighborBrightness())
        {
            int light = this.getLightFor(type, pos.up());
            int lightEast = this.getLightFor(type, pos.east());
            int lightWest = this.getLightFor(type, pos.west());
            int lightSouth = this.getLightFor(type, pos.south());
            int lightNorth = this.getLightFor(type, pos.north());

            if (lightEast > light)
            {
                light = lightEast;
            }

            if (lightWest > light)
            {
                light = lightWest;
            }

            if (lightSouth > light)
            {
                light = lightSouth;
            }

            if (lightNorth > light)
            {
                light = lightNorth;
            }

            return light;
        }
        else
        {
            Chunk chunk = this.getChunkFromBlockCoords(pos);
            return chunk.getLightFor(type, pos);
        }
    }

    public int getLightFor(EnumSkyBlock type, BlockPos pos)
    {
        if (pos.getY() < 0)
        {
            pos = new BlockPos(pos.getX(), 0, pos.getZ());
        }

        if (!this.isValid(pos))
        {
            return type.defaultLightValue;
        }

        if (!this.isBlockLoaded(pos))
        {
            return type.defaultLightValue;
        }

        Chunk chunk = this.getChunkFromBlockCoords(pos);
        return chunk.getLightFor(type, pos);
    }

    public void setLightFor(EnumSkyBlock type, BlockPos pos, int lightValue)
    {
        if (this.isValid(pos))
        {
            if (this.isBlockLoaded(pos))
            {
                Chunk chunk = this.getChunkFromBlockCoords(pos);
                chunk.setLightFor(type, pos, lightValue);
                this.notifyLightSet(pos);
            }
        }
    }

    public void notifyLightSet(BlockPos pos)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).notifyLightSet(pos);
        }
    }

    @Override
    public int getCombinedLight(BlockPos pos, int lightValue)
    {
        int light = this.getLightFromNeighborsFor(EnumSkyBlock.SKY, pos);
        int blockLight = this.getLightFromNeighborsFor(EnumSkyBlock.BLOCK, pos);

        if (blockLight < lightValue)
        {
            blockLight = lightValue;
        }

        return light << 20 | blockLight << 4;
    }

    public float getLightBrightness(BlockPos pos)
    {
        return this.provider.getLightBrightnessTable()[this.getLightFromNeighbors(pos)];
    }

    @Override
    public IBlockState getBlockState(BlockPos pos)
    {
        if (!this.isValid(pos))
        {
            return Blocks.air.getDefaultState();
        }

        Chunk chunk = this.getChunkFromBlockCoords(pos);
        return chunk.getBlockState(pos);
    }

    public boolean isDaytime()
    {
        return this.skylightSubtracted < 4;
    }

    public MovingObjectPosition rayTraceBlocks(Vec3 start, Vec3 end)
    {
        return this.rayTraceBlocks(start, end, false, false, false);
    }

    public MovingObjectPosition rayTraceBlocks(Vec3 start, Vec3 end, boolean stopOnLiquid)
    {
        return this.rayTraceBlocks(start, end, stopOnLiquid, false, false);
    }

    public MovingObjectPosition rayTraceBlocks(Vec3 vec31, Vec3 vec32, boolean stopOnLiquid, boolean ignoreBlockWithoutBoundingBox, boolean returnLastUncollidableBlock)
    {
        if (Double.isNaN(vec31.xCoord) || Double.isNaN(vec31.yCoord) || Double.isNaN(vec31.zCoord))
        {
            return null;
        }

        if (!Double.isNaN(vec32.xCoord) && !Double.isNaN(vec32.yCoord) && !Double.isNaN(vec32.zCoord))
        {
            int endBlockX = MathHelper.floor_double(vec32.xCoord);
            int endBlockY = MathHelper.floor_double(vec32.yCoord);
            int endBlockZ = MathHelper.floor_double(vec32.zCoord);
            int x = MathHelper.floor_double(vec31.xCoord);
            int y = MathHelper.floor_double(vec31.yCoord);
            int z = MathHelper.floor_double(vec31.zCoord);
            BlockPos blockPos = new BlockPos(x, y, z);
            IBlockState blockState = this.getBlockState(blockPos);
            Block block = blockState.getBlock();

            if ((!ignoreBlockWithoutBoundingBox || block.getCollisionBoundingBox(this, blockPos, blockState) != null) && block.canCollideCheck(blockState, stopOnLiquid))
            {
                MovingObjectPosition movingObjectPosition = block.collisionRayTrace(this, blockPos, vec31, vec32);

                if (movingObjectPosition != null)
                {
                    return movingObjectPosition;
                }
            }

            MovingObjectPosition lastMissResult = null;
            int remainingSteps = 200;

            while (remainingSteps-- >= 0)
            {
                if (Double.isNaN(vec31.xCoord) || Double.isNaN(vec31.yCoord) || Double.isNaN(vec31.zCoord))
                {
                    return null;
                }

                if (x == endBlockX && y == endBlockY && z == endBlockZ)
                {
                    return returnLastUncollidableBlock ? lastMissResult : null;
                }

                boolean crossesX = true;
                boolean crossesY = true;
                boolean crossesZ = true;
                double nextBoundaryX = 999.0;
                double nextBoundaryY = 999.0;
                double nextBoundaryZ = 999.0;

                if (endBlockX > x)
                {
                    nextBoundaryX = x + 1.0;
                }
                else if (endBlockX < x)
                {
                    nextBoundaryX = x + 0.0;
                }
                else
                {
                    crossesX = false;
                }

                if (endBlockY > y)
                {
                    nextBoundaryY = y + 1.0;
                }
                else if (endBlockY < y)
                {
                    nextBoundaryY = y + 0.0;
                }
                else
                {
                    crossesY = false;
                }

                if (endBlockZ > z)
                {
                    nextBoundaryZ = z + 1.0;
                }
                else if (endBlockZ < z)
                {
                    nextBoundaryZ = z + 0.0;
                }
                else
                {
                    crossesZ = false;
                }

                double stepFractionX = 999.0;
                double stepFractionY = 999.0;
                double stepFractionZ = 999.0;
                double deltaX = vec32.xCoord - vec31.xCoord;
                double deltaY = vec32.yCoord - vec31.yCoord;
                double deltaZ = vec32.zCoord - vec31.zCoord;

                if (crossesX)
                {
                    stepFractionX = (nextBoundaryX - vec31.xCoord) / deltaX;
                }

                if (crossesY)
                {
                    stepFractionY = (nextBoundaryY - vec31.yCoord) / deltaY;
                }

                if (crossesZ)
                {
                    stepFractionZ = (nextBoundaryZ - vec31.zCoord) / deltaZ;
                }

                if (stepFractionX == -0.0)
                {
                    stepFractionX = -1.0E-4;
                }

                if (stepFractionY == -0.0)
                {
                    stepFractionY = -1.0E-4;
                }

                if (stepFractionZ == -0.0)
                {
                    stepFractionZ = -1.0E-4;
                }

                EnumFacing facing;

                if (stepFractionX < stepFractionY && stepFractionX < stepFractionZ)
                {
                    facing = endBlockX > x ? EnumFacing.WEST : EnumFacing.EAST;
                    vec31 = new Vec3(nextBoundaryX, vec31.yCoord + deltaY * stepFractionX, vec31.zCoord + deltaZ * stepFractionX);
                }
                else if (stepFractionY < stepFractionZ)
                {
                    facing = endBlockY > y ? EnumFacing.DOWN : EnumFacing.UP;
                    vec31 = new Vec3(vec31.xCoord + deltaX * stepFractionY, nextBoundaryY, vec31.zCoord + deltaZ * stepFractionY);
                }
                else
                {
                    facing = endBlockZ > z ? EnumFacing.NORTH : EnumFacing.SOUTH;
                    vec31 = new Vec3(vec31.xCoord + deltaX * stepFractionZ, vec31.yCoord + deltaY * stepFractionZ, nextBoundaryZ);
                }

                x = MathHelper.floor_double(vec31.xCoord) - (facing == EnumFacing.EAST ? 1 : 0);
                y = MathHelper.floor_double(vec31.yCoord) - (facing == EnumFacing.UP ? 1 : 0);
                z = MathHelper.floor_double(vec31.zCoord) - (facing == EnumFacing.SOUTH ? 1 : 0);
                blockPos = new BlockPos(x, y, z);
                IBlockState nextBlockState = this.getBlockState(blockPos);
                Block nextBlock = nextBlockState.getBlock();

                if (!ignoreBlockWithoutBoundingBox || nextBlock.getCollisionBoundingBox(this, blockPos, nextBlockState) != null)
                {
                    if (nextBlock.canCollideCheck(nextBlockState, stopOnLiquid))
                    {
                        MovingObjectPosition nextHitResult = nextBlock.collisionRayTrace(this, blockPos, vec31, vec32);

                        if (nextHitResult != null)
                        {
                            return nextHitResult;
                        }
                    }
                    else
                    {
                        lastMissResult = new MovingObjectPosition(MovingObjectPosition.MovingObjectType.MISS, vec31, facing, blockPos);
                    }
                }
            }

            return returnLastUncollidableBlock ? lastMissResult : null;
        }
        else
        {
            return null;
        }
    }

    public void playSoundAtEntity(Entity entityIn, String name, float volume, float pitch)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses
            .get(index)
            .playSound(name, entityIn.posX, entityIn.posY, entityIn.posZ, volume, pitch);
        }
    }

    public void playSoundToNearExcept(EntityPlayer player, String name, float volume, float pitch)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses
            .get(index)
            .playSoundToNearExcept(player, name, player.posX, player.posY, player.posZ, volume, pitch);
        }
    }

    public void playSoundEffect(double x, double y, double z, String soundName, float volume, float pitch)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).playSound(soundName, x, y, z, volume, pitch);
        }
    }

    public void playSound(double x, double y, double z, String soundName, float volume, float pitch, boolean distanceDelay)
    {
    }

    public void playRecord(BlockPos pos, String name)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).playRecord(name, pos);
        }
    }

    public void spawnParticle(
        EnumParticleTypes particleType,
        double xCoord,
        double yCoord,
        double zCoord,
        double xOffset,
        double yOffset,
        double zOffset,
        int... parameters
    )
    {
        this.spawnParticle(
            particleType.getParticleID(), particleType.getShouldIgnoreRange(), xCoord, yCoord, zCoord, xOffset, yOffset, zOffset, parameters
        );
    }

    public void spawnParticle(
        EnumParticleTypes particleType,
        boolean forceIgnoreRange,
        double xCoord,
        double yCoord,
        double zCoord,
        double xOffset,
        double yOffset,
        double zOffset,
        int... ints
    )
    {
        this.spawnParticle(
            particleType.getParticleID(),
            particleType.getShouldIgnoreRange() | forceIgnoreRange,
            xCoord,
            yCoord,
            zCoord,
            xOffset,
            yOffset,
            zOffset,
            ints
        );
    }

    private void spawnParticle(
        int particleID,
        boolean ignoreRange,
        double xCood,
        double yCoord,
        double zCoord,
        double xOffset,
        double yOffset,
        double zOffset,
        int... parameters
    )
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses
            .get(index)
            .spawnParticle(particleID, ignoreRange, xCood, yCoord, zCoord, xOffset, yOffset, zOffset, parameters);
        }
    }

    public boolean addWeatherEffect(Entity entityIn)
    {
        this.weatherEffects.add(entityIn);
        return true;
    }

    public boolean spawnEntityInWorld(Entity entityIn)
    {
        int x = MathHelper.floor_double(entityIn.posX / 16.0);
        int z = MathHelper.floor_double(entityIn.posZ / 16.0);
        boolean forceSpawn = entityIn.forceSpawn;

        if (entityIn instanceof EntityPlayer)
        {
            forceSpawn = true;
        }

        if (!forceSpawn && !this.isChunkLoaded(x, z, true))
        {
            return false;
        }

        if (entityIn instanceof EntityPlayer)
        {
            EntityPlayer entityPlayer = (EntityPlayer)entityIn;
            this.playerEntities.add(entityPlayer);
            this.updateAllPlayersSleepingFlag();
        }

        this.getChunkFromChunkCoords(x, z).addEntity(entityIn);
        this.loadedEntityList.add(entityIn);
        this.onEntityAdded(entityIn);
        return true;
    }

    protected void onEntityAdded(Entity entityIn)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).onEntityAdded(entityIn);
        }
    }

    protected void onEntityRemoved(Entity entityIn)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).onEntityRemoved(entityIn);
        }
    }

    public void removeEntity(Entity entityIn)
    {
        if (entityIn.riddenByEntity != null)
        {
            entityIn.riddenByEntity.mountEntity(null);
        }

        if (entityIn.ridingEntity != null)
        {
            entityIn.mountEntity(null);
        }

        entityIn.setDead();

        if (entityIn instanceof EntityPlayer)
        {
            this.playerEntities.remove(entityIn);
            this.updateAllPlayersSleepingFlag();
            this.onEntityRemoved(entityIn);
        }
    }

    public void removePlayerEntityDangerously(Entity entityIn)
    {
        entityIn.setDead();

        if (entityIn instanceof EntityPlayer)
        {
            this.playerEntities.remove(entityIn);
            this.updateAllPlayersSleepingFlag();
        }

        int chunkCoordX = entityIn.chunkCoordX;
        int chunkCoordZ = entityIn.chunkCoordZ;

        if (entityIn.addedToChunk && this.isChunkLoaded(chunkCoordX, chunkCoordZ, true))
        {
            this.getChunkFromChunkCoords(chunkCoordX, chunkCoordZ).removeEntity(entityIn);
        }

        this.loadedEntityList.remove(entityIn);
        this.onEntityRemoved(entityIn);
    }

    public void addWorldAccess(IWorldAccess worldAccess)
    {
        this.worldAccesses.add(worldAccess);
    }

    public void removeWorldAccess(IWorldAccess worldAccess)
    {
        this.worldAccesses.remove(worldAccess);
    }

    public List<AxisAlignedBB> getCollidingBoundingBoxes(Entity entityIn, AxisAlignedBB bb)
    {
        List<AxisAlignedBB> list = Lists.newArrayList();
        int minBlockX = MathHelper.floor_double(bb.minX);
        int maxBlockX = MathHelper.floor_double(bb.maxX + 1.0);
        int minBlockY = MathHelper.floor_double(bb.minY);
        int maxBlockY = MathHelper.floor_double(bb.maxY + 1.0);
        int minBlockZ = MathHelper.floor_double(bb.minZ);
        int maxBlockZ = MathHelper.floor_double(bb.maxZ + 1.0);
        WorldBorder worldBorder = this.getWorldBorder();
        boolean isOutsideBorder = entityIn.isOutsideBorder();
        boolean isInsideBorder = this.isInsideBorder(worldBorder, entityIn);
        IBlockState defaultState = Blocks.stone.getDefaultState();
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = minBlockX; index < maxBlockX; index++)
        {
            for (int blockZ = minBlockZ; blockZ < maxBlockZ; blockZ++)
            {
                if (this.isBlockLoaded(blockpos$mutableblockpos.set(index, 64, blockZ)))
                {
                    for (int blockY = minBlockY - 1; blockY < maxBlockY; blockY++)
                    {
                        blockpos$mutableblockpos.set(index, blockY, blockZ);

                        if (isOutsideBorder && isInsideBorder)
                        {
                            entityIn.setOutsideBorder(false);
                        }
                        else if (!isOutsideBorder && !isInsideBorder)
                        {
                            entityIn.setOutsideBorder(true);
                        }

                        IBlockState blockState = defaultState;

                        if (worldBorder.contains(blockpos$mutableblockpos) || !isInsideBorder)
                        {
                            blockState = this.getBlockState(blockpos$mutableblockpos);
                        }

                        blockState.getBlock().addCollisionBoxesToList(this, blockpos$mutableblockpos, blockState, bb, list, entityIn);
                    }
                }
            }
        }

        double x = 0.25;
        List<Entity> entities = this.getEntitiesWithinAABBExcludingEntity(entityIn, bb.expand(x, x, x));

        for (int entityIndex = 0; entityIndex < entities.size(); entityIndex++)
        {
            if (entityIn.riddenByEntity != entities && entityIn.ridingEntity != entities)
            {
                AxisAlignedBB collisionBoundingBox = entities.get(entityIndex).getCollisionBoundingBox();

                if (collisionBoundingBox != null && collisionBoundingBox.intersectsWith(bb))
                {
                    list.add(collisionBoundingBox);
                }

                collisionBoundingBox = entityIn.getCollisionBox(entities.get(entityIndex));

                if (collisionBoundingBox != null && collisionBoundingBox.intersectsWith(bb))
                {
                    list.add(collisionBoundingBox);
                }
            }
        }

        return list;
    }

    public boolean isInsideBorder(WorldBorder worldBorderIn, Entity entityIn)
    {
        double borderMinX = worldBorderIn.minX();
        double borderMinZ = worldBorderIn.minZ();
        double borderMaxX = worldBorderIn.maxX();
        double borderMaxZ = worldBorderIn.maxZ();

        if (entityIn.isOutsideBorder())
        {
            borderMinX++;
            borderMinZ++;
            borderMaxX--;
            borderMaxZ--;
        }
        else
        {
            borderMinX--;
            borderMinZ--;
            borderMaxX++;
            borderMaxZ++;
        }

        return entityIn.posX > borderMinX && entityIn.posX < borderMaxX && entityIn.posZ > borderMinZ && entityIn.posZ < borderMaxZ;
    }

    public List<AxisAlignedBB> getCollisionBoxes(AxisAlignedBB bb)
    {
        List<AxisAlignedBB> list = Lists.newArrayList();
        int minBlockX = MathHelper.floor_double(bb.minX);
        int maxBlockX = MathHelper.floor_double(bb.maxX + 1.0);
        int minBlockY = MathHelper.floor_double(bb.minY);
        int maxBlockY = MathHelper.floor_double(bb.maxY + 1.0);
        int minBlockZ = MathHelper.floor_double(bb.minZ);
        int maxBlockZ = MathHelper.floor_double(bb.maxZ + 1.0);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = minBlockX; index < maxBlockX; index++)
        {
            for (int blockZ = minBlockZ; blockZ < maxBlockZ; blockZ++)
            {
                if (this.isBlockLoaded(blockpos$mutableblockpos.set(index, 64, blockZ)))
                {
                    for (int blockY = minBlockY - 1; blockY < maxBlockY; blockY++)
                    {
                        blockpos$mutableblockpos.set(index, blockY, blockZ);
                        IBlockState blockState;

                        if (index >= -30000000 && index < 30000000 && blockZ >= -30000000 && blockZ < 30000000)
                        {
                            blockState = this.getBlockState(blockpos$mutableblockpos);
                        }
                        else
                        {
                            blockState = Blocks.bedrock.getDefaultState();
                        }

                        blockState.getBlock().addCollisionBoxesToList(this, blockpos$mutableblockpos, blockState, bb, list, null);
                    }
                }
            }
        }

        return list;
    }

    public int calculateSkylightSubtracted(float partialTicks)
    {
        float celestialAngle = this.getCelestialAngle(partialTicks);
        float skyLightFactor = 1.0F - (MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) * 2.0F + 0.5F);
        skyLightFactor = MathHelper.clamp_float(skyLightFactor, 0.0F, 1.0F);
        skyLightFactor = 1.0F - skyLightFactor;
        skyLightFactor = (float)(skyLightFactor * (1.0 - this.getRainStrength(partialTicks) * 5.0F / 16.0));
        skyLightFactor = (float)(skyLightFactor * (1.0 - this.getThunderStrength(partialTicks) * 5.0F / 16.0));
        skyLightFactor = 1.0F - skyLightFactor;
        return (int)(skyLightFactor * 11.0F);
    }

    public float getSunBrightness(float partialTicks)
    {
        float celestialAngle = this.getCelestialAngle(partialTicks);
        float brightness = 1.0F - (MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) * 2.0F + 0.2F);
        brightness = MathHelper.clamp_float(brightness, 0.0F, 1.0F);
        brightness = 1.0F - brightness;
        brightness = (float)(brightness * (1.0 - this.getRainStrength(partialTicks) * 5.0F / 16.0));
        brightness = (float)(brightness * (1.0 - this.getThunderStrength(partialTicks) * 5.0F / 16.0));
        return brightness * 0.8F + 0.2F;
    }

    public Vec3 getSkyColor(Entity entityIn, float partialTicks)
    {
        float celestialAngle = this.getCelestialAngle(partialTicks);
        float brightness = MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
        brightness = MathHelper.clamp_float(brightness, 0.0F, 1.0F);
        int x = MathHelper.floor_double(entityIn.posX);
        int y = MathHelper.floor_double(entityIn.posY);
        int z = MathHelper.floor_double(entityIn.posZ);
        BlockPos blockPos = new BlockPos(x, y, z);
        BiomeGenBase biomeGen = this.getBiomeGenForCoords(blockPos);
        float floatTemperature = biomeGen.getFloatTemperature(blockPos);
        int skyColor = biomeGen.getSkyColorByTemp(floatTemperature);
        float red = (skyColor >> 16 & 0xFF) / 255.0F;
        float green = (skyColor >> 8 & 0xFF) / 255.0F;
        float blue = (skyColor & 0xFF) / 255.0F;
        red *= brightness;
        green *= brightness;
        blue *= brightness;
        float rainStrength = this.getRainStrength(partialTicks);

        if (rainStrength > 0.0F)
        {
            float rainGray = (red * 0.3F + green * 0.59F + blue * 0.11F) * 0.6F;
            float rainColorWeight = 1.0F - rainStrength * 0.75F;
            red = red * rainColorWeight + rainGray * (1.0F - rainColorWeight);
            green = green * rainColorWeight + rainGray * (1.0F - rainColorWeight);
            blue = blue * rainColorWeight + rainGray * (1.0F - rainColorWeight);
        }

        float thunderStrength = this.getThunderStrength(partialTicks);

        if (thunderStrength > 0.0F)
        {
            float thunderGray = (red * 0.3F + green * 0.59F + blue * 0.11F) * 0.2F;
            float thunderColorWeight = 1.0F - thunderStrength * 0.75F;
            red = red * thunderColorWeight + thunderGray * (1.0F - thunderColorWeight);
            green = green * thunderColorWeight + thunderGray * (1.0F - thunderColorWeight);
            blue = blue * thunderColorWeight + thunderGray * (1.0F - thunderColorWeight);
        }

        if (this.lastLightningBolt > 0)
        {
            float lightningFlash = this.lastLightningBolt - partialTicks;

            if (lightningFlash > 1.0F)
            {
                lightningFlash = 1.0F;
            }

            lightningFlash *= 0.45F;
            red = red * (1.0F - lightningFlash) + 0.8F * lightningFlash;
            green = green * (1.0F - lightningFlash) + 0.8F * lightningFlash;
            blue = blue * (1.0F - lightningFlash) + 1.0F * lightningFlash;
        }

        return new Vec3(red, green, blue);
    }

    public float getCelestialAngle(float partialTicks)
    {
        return this.provider.calculateCelestialAngle(this.worldInfo.getWorldTime(), partialTicks);
    }

    public int getMoonPhase()
    {
        return this.provider.getMoonPhase(this.worldInfo.getWorldTime());
    }

    public float getCurrentMoonPhaseFactor()
    {
        return WorldProvider.moonPhaseFactors[this.provider.getMoonPhase(this.worldInfo.getWorldTime())];
    }

    public float getCelestialAngleRadians(float partialTicks)
    {
        float celestialAngle = this.getCelestialAngle(partialTicks);
        return celestialAngle * (float) Math.PI * 2.0F;
    }

    public Vec3 getCloudColour(float partialTicks)
    {
        float celestialAngle = this.getCelestialAngle(partialTicks);
        float brightness = MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
        brightness = MathHelper.clamp_float(brightness, 0.0F, 1.0F);
        float x = (float)(this.cloudColour >> 16 & 255L) / 255.0F;
        float y = (float)(this.cloudColour >> 8 & 255L) / 255.0F;
        float z = (float)(this.cloudColour & 255L) / 255.0F;
        float rainStrength = this.getRainStrength(partialTicks);

        if (rainStrength > 0.0F)
        {
            float rainGray = (x * 0.3F + y * 0.59F + z * 0.11F) * 0.6F;
            float rainColorWeight = 1.0F - rainStrength * 0.95F;
            x = x * rainColorWeight + rainGray * (1.0F - rainColorWeight);
            y = y * rainColorWeight + rainGray * (1.0F - rainColorWeight);
            z = z * rainColorWeight + rainGray * (1.0F - rainColorWeight);
        }

        x *= brightness * 0.9F + 0.1F;
        y *= brightness * 0.9F + 0.1F;
        z *= brightness * 0.85F + 0.15F;
        float thunderStrength = this.getThunderStrength(partialTicks);

        if (thunderStrength > 0.0F)
        {
            float thunderGray = (x * 0.3F + y * 0.59F + z * 0.11F) * 0.2F;
            float thunderColorWeight = 1.0F - thunderStrength * 0.95F;
            x = x * thunderColorWeight + thunderGray * (1.0F - thunderColorWeight);
            y = y * thunderColorWeight + thunderGray * (1.0F - thunderColorWeight);
            z = z * thunderColorWeight + thunderGray * (1.0F - thunderColorWeight);
        }

        return new Vec3(x, y, z);
    }

    public Vec3 getFogColor(float partialTicks)
    {
        float celestialAngle = this.getCelestialAngle(partialTicks);
        return this.provider.getFogColor(celestialAngle, partialTicks);
    }

    public BlockPos getPrecipitationHeight(BlockPos pos)
    {
        return this.getChunkFromBlockCoords(pos).getPrecipitationHeight(pos);
    }

    public BlockPos getTopSolidOrLiquidBlock(BlockPos pos)
    {
        Chunk chunk = this.getChunkFromBlockCoords(pos);
        BlockPos blockPos = new BlockPos(pos.getX(), chunk.getTopFilledSegment() + 16, pos.getZ());

        while (blockPos.getY() >= 0)
        {
            BlockPos belowPos = blockPos.down();
            Material material = chunk.getBlock(belowPos).getMaterial();

            if (material.blocksMovement() && material != Material.leaves)
            {
                break;
            }

            blockPos = belowPos;
        }

        return blockPos;
    }

    public float getStarBrightness(float partialTicks)
    {
        float celestialAngle = this.getCelestialAngle(partialTicks);
        float darkness = 1.0F - (MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) * 2.0F + 0.25F);
        darkness = MathHelper.clamp_float(darkness, 0.0F, 1.0F);
        return darkness * darkness * 0.5F;
    }

    public void scheduleUpdate(BlockPos pos, Block blockIn, int delay)
    {
    }

    public void updateBlockTick(BlockPos pos, Block blockIn, int delay, int priority)
    {
    }

    public void scheduleBlockUpdate(BlockPos pos, Block blockIn, int delay, int priority)
    {
    }

    public void updateEntities()
    {
        this.theProfiler.startSection("entities");
        this.theProfiler.startSection("global");

        for (int index = 0; index < this.weatherEffects.size(); index++)
        {
            Entity entity = this.weatherEffects.get(index);

            try
            {
                entity.ticksExisted++;
                entity.onUpdate();
            }
            catch (Throwable weatherTickException)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(weatherTickException, "Ticking entity");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Entity being ticked");

                if (entity == null)
                {
                    crashReportCategory.addCrashSection("Entity", "~~NULL~~");
                }
                else
                {
                    entity.addEntityCrashInfo(crashReportCategory);
                }

                throw new ReportedException(crashReport);
            }

            if (entity.isDead)
            {
                this.weatherEffects.remove(index--);
            }
        }

        this.theProfiler.endStartSection("remove");
        this.loadedEntityList.removeAll(this.unloadedEntityList);

        for (int unloadedIndex = 0; unloadedIndex < this.unloadedEntityList.size(); unloadedIndex++)
        {
            Entity unloadedEntity = this.unloadedEntityList.get(unloadedIndex);
            int chunkCoordX = unloadedEntity.chunkCoordX;
            int chunkCoordZ = unloadedEntity.chunkCoordZ;

            if (unloadedEntity.addedToChunk && this.isChunkLoaded(chunkCoordX, chunkCoordZ, true))
            {
                this.getChunkFromChunkCoords(chunkCoordX, chunkCoordZ).removeEntity(unloadedEntity);
            }
        }

        for (int removedIndex = 0; removedIndex < this.unloadedEntityList.size(); removedIndex++)
        {
            this.onEntityRemoved(this.unloadedEntityList.get(removedIndex));
        }

        this.unloadedEntityList.clear();
        this.theProfiler.endStartSection("regular");

        for (int entityIndex = 0; entityIndex < this.loadedEntityList.size(); entityIndex++)
        {
            Entity loadedEntity = this.loadedEntityList.get(entityIndex);

            if (loadedEntity.ridingEntity != null)
            {
                if (!loadedEntity.ridingEntity.isDead && loadedEntity.ridingEntity.riddenByEntity == loadedEntity)
                {
                    continue;
                }

                loadedEntity.ridingEntity.riddenByEntity = null;
                loadedEntity.ridingEntity = null;
            }

            this.theProfiler.startSection("tick");

            if (!loadedEntity.isDead)
            {
                try
                {
                    this.updateEntity(loadedEntity);
                }
                catch (Throwable entityTickException)
                {
                    CrashReport entityCrashReport = CrashReport.makeCrashReport(entityTickException, "Ticking entity");
                    CrashReportCategory entityCrashCategory = entityCrashReport.makeCategory("Entity being ticked");
                    loadedEntity.addEntityCrashInfo(entityCrashCategory);
                    throw new ReportedException(entityCrashReport);
                }
            }

            this.theProfiler.endSection();
            this.theProfiler.startSection("remove");

            if (loadedEntity.isDead)
            {
                int deadChunkX = loadedEntity.chunkCoordX;
                int deadChunkZ = loadedEntity.chunkCoordZ;

                if (loadedEntity.addedToChunk && this.isChunkLoaded(deadChunkX, deadChunkZ, true))
                {
                    this.getChunkFromChunkCoords(deadChunkX, deadChunkZ).removeEntity(loadedEntity);
                }

                this.loadedEntityList.remove(entityIndex--);
                this.onEntityRemoved(loadedEntity);
            }

            this.theProfiler.endSection();
        }

        this.theProfiler.endStartSection("blockEntities");
        this.processingLoadedTiles = true;
        Iterator<TileEntity> iterator = this.tickableTileEntities.iterator();

        while (iterator.hasNext())
        {
            TileEntity tileEntity = iterator.next();

            if (!tileEntity.isInvalid() && tileEntity.hasWorldObj())
            {
                BlockPos pos = tileEntity.getPos();

                if (this.isBlockLoaded(pos) && this.worldBorder.contains(pos))
                {
                    try
                    {
                        ((ITickable)tileEntity).update();
                    }
                    catch (Throwable throwable)
                    {
                        CrashReport tileCrashReport = CrashReport.makeCrashReport(throwable, "Ticking block entity");
                        CrashReportCategory tileCrashCategory = tileCrashReport.makeCategory("Block entity being ticked");
                        tileEntity.addInfoToCrashReport(tileCrashCategory);
                        throw new ReportedException(tileCrashReport);
                    }
                }
            }

            if (tileEntity.isInvalid())
            {
                iterator.remove();
                this.loadedTileEntityList.remove(tileEntity);

                if (this.isBlockLoaded(tileEntity.getPos()))
                {
                    this.getChunkFromBlockCoords(tileEntity.getPos()).removeTileEntity(tileEntity.getPos());
                }
            }
        }

        this.processingLoadedTiles = false;

        if (!this.tileEntitiesToBeRemoved.isEmpty())
        {
            this.tickableTileEntities.removeAll(this.tileEntitiesToBeRemoved);
            this.loadedTileEntityList.removeAll(this.tileEntitiesToBeRemoved);
            this.tileEntitiesToBeRemoved.clear();
        }

        this.theProfiler.endStartSection("pendingBlockEntities");

        if (!this.addedTileEntityList.isEmpty())
        {
            for (int addedIndex = 0; addedIndex < this.addedTileEntityList.size(); addedIndex++)
            {
                TileEntity addedTileEntity = this.addedTileEntityList.get(addedIndex);

                if (!addedTileEntity.isInvalid())
                {
                    if (!this.loadedTileEntityList.contains(addedTileEntity))
                    {
                        this.addTileEntity(addedTileEntity);
                    }

                    if (this.isBlockLoaded(addedTileEntity.getPos()))
                    {
                        this.getChunkFromBlockCoords(addedTileEntity.getPos()).addTileEntity(addedTileEntity.getPos(), addedTileEntity);
                    }

                    this.markBlockForUpdate(addedTileEntity.getPos());
                }
            }

            this.addedTileEntityList.clear();
        }

        this.theProfiler.endSection();
        this.theProfiler.endSection();
    }

    public boolean addTileEntity(TileEntity tile)
    {
        boolean wasAdded = this.loadedTileEntityList.add(tile);

        if (wasAdded && tile instanceof ITickable)
        {
            this.tickableTileEntities.add(tile);
        }

        return wasAdded;
    }

    public void addTileEntities(Collection<TileEntity> tileEntityCollection)
    {
        if (this.processingLoadedTiles)
        {
            this.addedTileEntityList.addAll(tileEntityCollection);
        }
        else
        {
            for (TileEntity tileEntity : tileEntityCollection)
            {
                this.loadedTileEntityList.add(tileEntity);

                if (tileEntity instanceof ITickable)
                {
                    this.tickableTileEntities.add(tileEntity);
                }
            }
        }
    }

    public void updateEntity(Entity ent)
    {
        this.updateEntityWithOptionalForce(ent, true);
    }

    public void updateEntityWithOptionalForce(Entity entityIn, boolean forceUpdate)
    {
        int blockX = MathHelper.floor_double(entityIn.posX);
        int blockZ = MathHelper.floor_double(entityIn.posZ);
        int loadRadius = 32;

        if (!forceUpdate || this.isAreaLoaded(blockX - loadRadius, 0, blockZ - loadRadius, blockX + loadRadius, 0, blockZ + loadRadius, true))
        {
            entityIn.lastTickPosX = entityIn.posX;
            entityIn.lastTickPosY = entityIn.posY;
            entityIn.lastTickPosZ = entityIn.posZ;
            entityIn.prevRotationYaw = entityIn.rotationYaw;
            entityIn.prevRotationPitch = entityIn.rotationPitch;

            if (forceUpdate && entityIn.addedToChunk)
            {
                entityIn.ticksExisted++;

                if (entityIn.ridingEntity != null)
                {
                    entityIn.updateRidden();
                }
                else
                {
                    entityIn.onUpdate();
                }
            }

            this.theProfiler.startSection("chunkCheck");

            if (Double.isNaN(entityIn.posX) || Double.isInfinite(entityIn.posX))
            {
                entityIn.posX = entityIn.lastTickPosX;
            }

            if (Double.isNaN(entityIn.posY) || Double.isInfinite(entityIn.posY))
            {
                entityIn.posY = entityIn.lastTickPosY;
            }

            if (Double.isNaN(entityIn.posZ) || Double.isInfinite(entityIn.posZ))
            {
                entityIn.posZ = entityIn.lastTickPosZ;
            }

            if (Double.isNaN(entityIn.rotationPitch) || Double.isInfinite(entityIn.rotationPitch))
            {
                entityIn.rotationPitch = entityIn.prevRotationPitch;
            }

            if (Double.isNaN(entityIn.rotationYaw) || Double.isInfinite(entityIn.rotationYaw))
            {
                entityIn.rotationYaw = entityIn.prevRotationYaw;
            }

            int x = MathHelper.floor_double(entityIn.posX / 16.0);
            int chunkY = MathHelper.floor_double(entityIn.posY / 16.0);
            int z = MathHelper.floor_double(entityIn.posZ / 16.0);

            if (!entityIn.addedToChunk || entityIn.chunkCoordX != x || entityIn.chunkCoordY != chunkY || entityIn.chunkCoordZ != z)
            {
                if (entityIn.addedToChunk && this.isChunkLoaded(entityIn.chunkCoordX, entityIn.chunkCoordZ, true))
                {
                    this.getChunkFromChunkCoords(entityIn.chunkCoordX, entityIn.chunkCoordZ).removeEntityAtIndex(entityIn, entityIn.chunkCoordY);
                }

                if (this.isChunkLoaded(x, z, true))
                {
                    entityIn.addedToChunk = true;
                    this.getChunkFromChunkCoords(x, z).addEntity(entityIn);
                }
                else
                {
                    entityIn.addedToChunk = false;
                }
            }

            this.theProfiler.endSection();

            if (forceUpdate && entityIn.addedToChunk && entityIn.riddenByEntity != null)
            {
                if (!entityIn.riddenByEntity.isDead && entityIn.riddenByEntity.ridingEntity == entityIn)
                {
                    this.updateEntity(entityIn.riddenByEntity);
                }
                else
                {
                    entityIn.riddenByEntity.ridingEntity = null;
                    entityIn.riddenByEntity = null;
                }
            }
        }
    }

    public boolean checkNoEntityCollision(AxisAlignedBB bb)
    {
        return this.checkNoEntityCollision(bb, null);
    }

    public boolean checkNoEntityCollision(AxisAlignedBB bb, Entity entityIn)
    {
        List<Entity> entities = this.getEntitiesWithinAABBExcludingEntity(null, bb);

        for (int index = 0; index < entities.size(); index++)
        {
            Entity entity = entities.get(index);

            if (!entity.isDead
                    && entity.preventEntitySpawning
                    && entity != entityIn
                    && (entityIn == null || entityIn.ridingEntity != entity && entityIn.riddenByEntity != entity))
            {
                return false;
            }
        }

        return true;
    }

    public boolean checkBlockCollision(AxisAlignedBB bb)
    {
        int minBlockX = MathHelper.floor_double(bb.minX);
        int maxBlockX = MathHelper.floor_double(bb.maxX);
        int minBlockY = MathHelper.floor_double(bb.minY);
        int maxBlockY = MathHelper.floor_double(bb.maxY);
        int minBlockZ = MathHelper.floor_double(bb.minZ);
        int maxBlockZ = MathHelper.floor_double(bb.maxZ);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = minBlockX; index <= maxBlockX; index++)
        {
            for (int blockY = minBlockY; blockY <= maxBlockY; blockY++)
            {
                for (int blockZ = minBlockZ; blockZ <= maxBlockZ; blockZ++)
                {
                    Block block = this.getBlockState(blockpos$mutableblockpos.set(index, blockY, blockZ)).getBlock();

                    if (block.getMaterial() != Material.air)
                    {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public boolean isAnyLiquid(AxisAlignedBB bb)
    {
        int minBlockX = MathHelper.floor_double(bb.minX);
        int maxBlockX = MathHelper.floor_double(bb.maxX);
        int minBlockY = MathHelper.floor_double(bb.minY);
        int maxBlockY = MathHelper.floor_double(bb.maxY);
        int minBlockZ = MathHelper.floor_double(bb.minZ);
        int maxBlockZ = MathHelper.floor_double(bb.maxZ);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = minBlockX; index <= maxBlockX; index++)
        {
            for (int blockY = minBlockY; blockY <= maxBlockY; blockY++)
            {
                for (int blockZ = minBlockZ; blockZ <= maxBlockZ; blockZ++)
                {
                    Block block = this.getBlockState(blockpos$mutableblockpos.set(index, blockY, blockZ)).getBlock();

                    if (block.getMaterial().isLiquid())
                    {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public boolean isFlammableWithin(AxisAlignedBB bb)
    {
        int xStart = MathHelper.floor_double(bb.minX);
        int xEnd = MathHelper.floor_double(bb.maxX + 1.0);
        int yStart = MathHelper.floor_double(bb.minY);
        int yEnd = MathHelper.floor_double(bb.maxY + 1.0);
        int zStart = MathHelper.floor_double(bb.minZ);
        int zEnd = MathHelper.floor_double(bb.maxZ + 1.0);

        if (this.isAreaLoaded(xStart, yStart, zStart, xEnd, yEnd, zEnd, true))
        {
            BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

            for (int index = xStart; index < xEnd; index++)
            {
                for (int blockY = yStart; blockY < yEnd; blockY++)
                {
                    for (int blockZ = zStart; blockZ < zEnd; blockZ++)
                    {
                        Block block = this.getBlockState(blockpos$mutableblockpos.set(index, blockY, blockZ)).getBlock();

                        if (block == Blocks.fire || block == Blocks.flowing_lava || block == Blocks.lava)
                        {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public boolean handleMaterialAcceleration(AxisAlignedBB bb, Material materialIn, Entity entityIn)
    {
        int xStart = MathHelper.floor_double(bb.minX);
        int xEnd = MathHelper.floor_double(bb.maxX + 1.0);
        int yStart = MathHelper.floor_double(bb.minY);
        int yEnd = MathHelper.floor_double(bb.maxY + 1.0);
        int zStart = MathHelper.floor_double(bb.minZ);
        int zEnd = MathHelper.floor_double(bb.maxZ + 1.0);

        if (!this.isAreaLoaded(xStart, yStart, zStart, xEnd, yEnd, zEnd, true))
        {
            return false;
        }

        boolean isInMaterial = false;
        Vec3 vec3 = new Vec3(0.0, 0.0, 0.0);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = xStart; index < xEnd; index++)
        {
            for (int blockY = yStart; blockY < yEnd; blockY++)
            {
                for (int blockZ = zStart; blockZ < zEnd; blockZ++)
                {
                    blockpos$mutableblockpos.set(index, blockY, blockZ);
                    IBlockState blockState = this.getBlockState(blockpos$mutableblockpos);
                    Block block = blockState.getBlock();

                    if (block.getMaterial() == materialIn)
                    {
                        double liquidSurfaceY = blockY + 1 - BlockLiquid.getLiquidHeightPercent(blockState.getValue(BlockLiquid.LEVEL));

                        if (yEnd >= liquidSurfaceY)
                        {
                            isInMaterial = true;
                            vec3 = block.modifyAcceleration(this, blockpos$mutableblockpos, entityIn, vec3);
                        }
                    }
                }
            }
        }

        if (vec3.lengthVector() > 0.0 && entityIn.isPushedByWater())
        {
            vec3 = vec3.normalize();
            double pushStrength = 0.014;
            entityIn.motionX = entityIn.motionX + vec3.xCoord * pushStrength;
            entityIn.motionY = entityIn.motionY + vec3.yCoord * pushStrength;
            entityIn.motionZ = entityIn.motionZ + vec3.zCoord * pushStrength;
        }

        return isInMaterial;
    }

    public boolean isMaterialInBB(AxisAlignedBB bb, Material materialIn)
    {
        int minBlockX = MathHelper.floor_double(bb.minX);
        int maxBlockX = MathHelper.floor_double(bb.maxX + 1.0);
        int minBlockY = MathHelper.floor_double(bb.minY);
        int maxBlockY = MathHelper.floor_double(bb.maxY + 1.0);
        int minBlockZ = MathHelper.floor_double(bb.minZ);
        int maxBlockZ = MathHelper.floor_double(bb.maxZ + 1.0);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = minBlockX; index < maxBlockX; index++)
        {
            for (int blockY = minBlockY; blockY < maxBlockY; blockY++)
            {
                for (int blockZ = minBlockZ; blockZ < maxBlockZ; blockZ++)
                {
                    if (this.getBlockState(blockpos$mutableblockpos.set(index, blockY, blockZ)).getBlock().getMaterial() == materialIn)
                    {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public boolean isAABBInMaterial(AxisAlignedBB bb, Material materialIn)
    {
        int minBlockX = MathHelper.floor_double(bb.minX);
        int maxBlockX = MathHelper.floor_double(bb.maxX + 1.0);
        int minBlockY = MathHelper.floor_double(bb.minY);
        int maxBlockY = MathHelper.floor_double(bb.maxY + 1.0);
        int minBlockZ = MathHelper.floor_double(bb.minZ);
        int maxBlockZ = MathHelper.floor_double(bb.maxZ + 1.0);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = minBlockX; index < maxBlockX; index++)
        {
            for (int blockY = minBlockY; blockY < maxBlockY; blockY++)
            {
                for (int blockZ = minBlockZ; blockZ < maxBlockZ; blockZ++)
                {
                    IBlockState blockState = this.getBlockState(blockpos$mutableblockpos.set(index, blockY, blockZ));
                    Block block = blockState.getBlock();

                    if (block.getMaterial() == materialIn)
                    {
                        int value = blockState.getValue(BlockLiquid.LEVEL);
                        double liquidTopY = blockY + 1;

                        if (value < 8)
                        {
                            liquidTopY = blockY + 1 - value / 8.0;
                        }

                        if (liquidTopY >= bb.minY)
                        {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public Explosion createExplosion(Entity entityIn, double x, double y, double z, float strength, boolean isSmoking)
    {
        return this.newExplosion(entityIn, x, y, z, strength, false, isSmoking);
    }

    public Explosion newExplosion(
        Entity entityIn, double x, double y, double z, float strength, boolean isFlaming, boolean isSmoking
    )
    {
        Explosion explosion = new Explosion(this, entityIn, x, y, z, strength, isFlaming, isSmoking);
        explosion.doExplosionA();
        explosion.doExplosionB(true);
        return explosion;
    }

    public float getBlockDensity(Vec3 vec, AxisAlignedBB bb)
    {
        double stepX = 1.0 / ((bb.maxX - bb.minX) * 2.0 + 1.0);
        double stepY = 1.0 / ((bb.maxY - bb.minY) * 2.0 + 1.0);
        double stepZ = 1.0 / ((bb.maxZ - bb.minZ) * 2.0 + 1.0);
        double offsetX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
        double offsetZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;

        if (!(stepX < 0.0) && !(stepY < 0.0) && !(stepZ < 0.0))
        {
            int unobstructedCount = 0;
            int sampleCount = 0;

            for (float fractionX = 0.0F; fractionX <= 1.0F; fractionX = (float)(fractionX + stepX))
            {
                for (float fractionY = 0.0F; fractionY <= 1.0F; fractionY = (float)(fractionY + stepY))
                {
                    for (float fractionZ = 0.0F; fractionZ <= 1.0F; fractionZ = (float)(fractionZ + stepZ))
                    {
                        double sampleX = bb.minX + (bb.maxX - bb.minX) * fractionX;
                        double y = bb.minY + (bb.maxY - bb.minY) * fractionY;
                        double sampleZ = bb.minZ + (bb.maxZ - bb.minZ) * fractionZ;

                        if (this.rayTraceBlocks(new Vec3(sampleX + offsetX, y, sampleZ + offsetZ), vec) == null)
                        {
                            unobstructedCount++;
                        }

                        sampleCount++;
                    }
                }
            }

            return (float)unobstructedCount / sampleCount;
        }
        else
        {
            return 0.0F;
        }
    }

    public boolean extinguishFire(EntityPlayer player, BlockPos pos, EnumFacing side)
    {
        pos = pos.offset(side);

        if (this.getBlockState(pos).getBlock() == Blocks.fire)
        {
            this.playAuxSFXAtEntity(player, 1004, pos, 0);
            this.setBlockToAir(pos);
            return true;
        }
        else
        {
            return false;
        }
    }

    public String getDebugLoadedEntities()
    {
        return "All: " + this.loadedEntityList.size();
    }

    public String getProviderName()
    {
        return this.chunkProvider.makeString();
    }

    @Override
    public TileEntity getTileEntity(BlockPos pos)
    {
        if (!this.isValid(pos))
        {
            return null;
        }

        TileEntity tileEntity = null;

        if (this.processingLoadedTiles)
        {
            for (int index = 0; index < this.addedTileEntityList.size(); index++)
            {
                TileEntity pendingTileEntity = this.addedTileEntityList.get(index);

                if (!pendingTileEntity.isInvalid() && pendingTileEntity.getPos().equals(pos))
                {
                    tileEntity = pendingTileEntity;
                    break;
                }
            }
        }

        if (tileEntity == null)
        {
            tileEntity = this.getChunkFromBlockCoords(pos).getTileEntity(pos, Chunk.EnumCreateEntityType.IMMEDIATE);
        }

        if (tileEntity == null)
        {
            for (int pendingIndex = 0; pendingIndex < this.addedTileEntityList.size(); pendingIndex++)
            {
                TileEntity addedTileEntity = this.addedTileEntityList.get(pendingIndex);

                if (!addedTileEntity.isInvalid() && addedTileEntity.getPos().equals(pos))
                {
                    tileEntity = addedTileEntity;
                    break;
                }
            }
        }

        return tileEntity;
    }

    public void setTileEntity(BlockPos pos, TileEntity tileEntityIn)
    {
        if (tileEntityIn != null && !tileEntityIn.isInvalid())
        {
            if (this.processingLoadedTiles)
            {
                tileEntityIn.setPos(pos);
                Iterator<TileEntity> iterator = this.addedTileEntityList.iterator();

                while (iterator.hasNext())
                {
                    TileEntity tileEntity = iterator.next();

                    if (tileEntity.getPos().equals(pos))
                    {
                        tileEntity.invalidate();
                        iterator.remove();
                    }
                }

                this.addedTileEntityList.add(tileEntityIn);
            }
            else
            {
                this.addTileEntity(tileEntityIn);
                this.getChunkFromBlockCoords(pos).addTileEntity(pos, tileEntityIn);
            }
        }
    }

    public void removeTileEntity(BlockPos pos)
    {
        TileEntity tileEntity = this.getTileEntity(pos);

        if (tileEntity != null && this.processingLoadedTiles)
        {
            tileEntity.invalidate();
            this.addedTileEntityList.remove(tileEntity);
        }
        else
        {
            if (tileEntity != null)
            {
                this.addedTileEntityList.remove(tileEntity);
                this.loadedTileEntityList.remove(tileEntity);
                this.tickableTileEntities.remove(tileEntity);
            }

            this.getChunkFromBlockCoords(pos).removeTileEntity(pos);
        }
    }

    public void markTileEntityForRemoval(TileEntity tileEntityIn)
    {
        this.tileEntitiesToBeRemoved.add(tileEntityIn);
    }

    public boolean isBlockFullCube(BlockPos pos)
    {
        IBlockState blockState = this.getBlockState(pos);
        AxisAlignedBB collisionBoundingBox = blockState.getBlock().getCollisionBoundingBox(this, pos, blockState);
        return collisionBoundingBox != null && collisionBoundingBox.getAverageEdgeLength() >= 1.0;
    }

    public static boolean doesBlockHaveSolidTopSurface(IBlockAccess blockAccess, BlockPos pos)
    {
        IBlockState blockState = blockAccess.getBlockState(pos);
        Block block = blockState.getBlock();

        if (block.getMaterial().isOpaque() && block.isFullCube())
        {
            return true;
        }
        else if (block instanceof BlockStairs)
        {
            return blockState.getValue(BlockStairs.HALF) == BlockStairs.EnumHalf.TOP;
        }
        else if (block instanceof BlockSlab)
        {
            return blockState.getValue(BlockSlab.HALF) == BlockSlab.EnumBlockHalf.TOP;
        }
        else if (block instanceof BlockHopper)
        {
            return true;
        }
        else
        {
            return block instanceof BlockSnow ? blockState.getValue(BlockSnow.LAYERS) == 7 : false;
        }
    }

    public boolean isBlockNormalCube(BlockPos pos, boolean _default)
    {
        if (!this.isValid(pos))
        {
            return _default;
        }

        Chunk chunk = this.chunkProvider.provideChunk(pos);

        if (chunk.isEmpty())
        {
            return _default;
        }

        Block block = this.getBlockState(pos).getBlock();
        return block.getMaterial().isOpaque() && block.isFullCube();
    }

    public void calculateInitialSkylight()
    {
        int skylightSubtracted = this.calculateSkylightSubtracted(1.0F);

        if (skylightSubtracted != this.skylightSubtracted)
        {
            this.skylightSubtracted = skylightSubtracted;
        }
    }

    public void setAllowedSpawnTypes(boolean hostile, boolean peaceful)
    {
        this.spawnHostileMobs = hostile;
        this.spawnPeacefulMobs = peaceful;
    }

    public void tick()
    {
        this.updateWeather();
    }

    protected void calculateInitialWeather()
    {
        if (this.worldInfo.isRaining())
        {
            this.rainingStrength = 1.0F;

            if (this.worldInfo.isThundering())
            {
                this.thunderingStrength = 1.0F;
            }
        }
    }

    protected void updateWeather()
    {
        if (!this.provider.getHasNoSky())
        {
            if (!this.isRemote)
            {
                int cleanWeatherTime = this.worldInfo.getCleanWeatherTime();

                if (cleanWeatherTime > 0)
                {
                    this.worldInfo.setCleanWeatherTime(--cleanWeatherTime);
                    this.worldInfo.setThunderTime(this.worldInfo.isThundering() ? 1 : 2);
                    this.worldInfo.setRainTime(this.worldInfo.isRaining() ? 1 : 2);
                }

                int thunderTime = this.worldInfo.getThunderTime();

                if (thunderTime <= 0)
                {
                    if (this.worldInfo.isThundering())
                    {
                        this.worldInfo.setThunderTime(this.rand.nextInt(12000) + 3600);
                    }
                    else
                    {
                        this.worldInfo.setThunderTime(this.rand.nextInt(168000) + 12000);
                    }
                }
                else
                {
                    this.worldInfo.setThunderTime(--thunderTime);

                    if (thunderTime <= 0)
                    {
                        this.worldInfo.setThundering(!this.worldInfo.isThundering());
                    }
                }

                this.prevThunderingStrength = this.thunderingStrength;

                if (this.worldInfo.isThundering())
                {
                    this.thunderingStrength = (float)(this.thunderingStrength + 0.01);
                }
                else
                {
                    this.thunderingStrength = (float)(this.thunderingStrength - 0.01);
                }

                this.thunderingStrength = MathHelper.clamp_float(this.thunderingStrength, 0.0F, 1.0F);
                int rainTime = this.worldInfo.getRainTime();

                if (rainTime <= 0)
                {
                    if (this.worldInfo.isRaining())
                    {
                        this.worldInfo.setRainTime(this.rand.nextInt(12000) + 12000);
                    }
                    else
                    {
                        this.worldInfo.setRainTime(this.rand.nextInt(168000) + 12000);
                    }
                }
                else
                {
                    this.worldInfo.setRainTime(--rainTime);

                    if (rainTime <= 0)
                    {
                        this.worldInfo.setRaining(!this.worldInfo.isRaining());
                    }
                }

                this.prevRainingStrength = this.rainingStrength;

                if (this.worldInfo.isRaining())
                {
                    this.rainingStrength = (float)(this.rainingStrength + 0.01);
                }
                else
                {
                    this.rainingStrength = (float)(this.rainingStrength - 0.01);
                }

                this.rainingStrength = MathHelper.clamp_float(this.rainingStrength, 0.0F, 1.0F);
            }
        }
    }

    protected void setActivePlayerChunksAndCheckLight()
    {
        this.activeChunkSet.clear();
        this.theProfiler.startSection("buildList");

        for (int index = 0; index < this.playerEntities.size(); index++)
        {
            EntityPlayer entityPlayer = this.playerEntities.get(index);
            int playerChunkX = MathHelper.floor_double(entityPlayer.posX / 16.0);
            int playerChunkZ = MathHelper.floor_double(entityPlayer.posZ / 16.0);
            int renderDistanceChunks = this.getRenderDistanceChunks();

            for (int chunkOffsetX = -renderDistanceChunks; chunkOffsetX <= renderDistanceChunks; chunkOffsetX++)
            {
                for (int chunkOffsetZ = -renderDistanceChunks; chunkOffsetZ <= renderDistanceChunks; chunkOffsetZ++)
                {
                    this.activeChunkSet.add(new ChunkCoordIntPair(chunkOffsetX + playerChunkX, chunkOffsetZ + playerChunkZ));
                }
            }
        }

        this.theProfiler.endSection();

        if (this.ambientTickCountdown > 0)
        {
            this.ambientTickCountdown--;
        }

        this.theProfiler.startSection("playerCheckLight");

        if (!this.playerEntities.isEmpty())
        {
            int playerIndex = this.rand.nextInt(this.playerEntities.size());
            EntityPlayer randomPlayer = this.playerEntities.get(playerIndex);
            int x = MathHelper.floor_double(randomPlayer.posX) + this.rand.nextInt(11) - 5;
            int y = MathHelper.floor_double(randomPlayer.posY) + this.rand.nextInt(11) - 5;
            int z = MathHelper.floor_double(randomPlayer.posZ) + this.rand.nextInt(11) - 5;
            this.checkLight(new BlockPos(x, y, z));
        }

        this.theProfiler.endSection();
    }

    protected abstract int getRenderDistanceChunks();

    protected void playMoodSoundAndCheckLight(int x, int z, Chunk chunkIn)
    {
        this.theProfiler.endStartSection("moodSound");

        if (this.ambientTickCountdown == 0 && !this.isRemote)
        {
            this.updateLCG = this.updateLCG * 3 + 1013904223;
            int randomBits = this.updateLCG >> 2;
            int blockX = randomBits & 15;
            int blockZ = randomBits >> 8 & 15;
            int y = randomBits >> 16 & 0xFF;
            BlockPos blockPos = new BlockPos(blockX, y, blockZ);
            Block block = chunkIn.getBlock(blockPos);
            blockX += x;
            blockZ += z;

            if (block.getMaterial() == Material.air
                    && this.getLight(blockPos) <= this.rand.nextInt(8)
                    && this.getLightFor(EnumSkyBlock.SKY, blockPos) <= 0)
            {
                EntityPlayer closestPlayer = this.getClosestPlayer(blockX + 0.5, y + 0.5, blockZ + 0.5, 8.0);

                if (closestPlayer != null && closestPlayer.getDistanceSq(blockX + 0.5, y + 0.5, blockZ + 0.5) > 4.0)
                {
                    this.playSoundEffect(blockX + 0.5, y + 0.5, blockZ + 0.5, "ambient.cave.cave", 0.7F, 0.8F + this.rand.nextFloat() * 0.2F);
                    this.ambientTickCountdown = this.rand.nextInt(12000) + 6000;
                }
            }
        }

        this.theProfiler.endStartSection("checkLight");
        chunkIn.enqueueRelightChecks();
    }

    protected void updateBlocks()
    {
        this.setActivePlayerChunksAndCheckLight();
    }

    public void forceBlockUpdateTick(Block blockType, BlockPos pos, Random random)
    {
        this.scheduledUpdatesAreImmediate = true;
        blockType.updateTick(this, pos, this.getBlockState(pos), random);
        this.scheduledUpdatesAreImmediate = false;
    }

    public boolean canBlockFreezeWater(BlockPos pos)
    {
        return this.canBlockFreeze(pos, false);
    }

    public boolean canBlockFreezeNoWater(BlockPos pos)
    {
        return this.canBlockFreeze(pos, true);
    }

    public boolean canBlockFreeze(BlockPos pos, boolean noWaterAdj)
    {
        BiomeGenBase biomeGen = this.getBiomeGenForCoords(pos);
        float floatTemperature = biomeGen.getFloatTemperature(pos);

        if (floatTemperature > 0.15F)
        {
            return false;
        }

        if (pos.getY() >= 0 && pos.getY() < 256 && this.getLightFor(EnumSkyBlock.BLOCK, pos) < 10)
        {
            IBlockState blockState = this.getBlockState(pos);
            Block block = blockState.getBlock();

            if ((block == Blocks.water || block == Blocks.flowing_water) && blockState.getValue(BlockLiquid.LEVEL) == 0)
            {
                if (!noWaterAdj)
                {
                    return true;
                }

                boolean surroundedByWater = this.isWater(pos.west())
                               && this.isWater(pos.east())
                               && this.isWater(pos.north())
                               && this.isWater(pos.south());

                if (!surroundedByWater)
                {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean isWater(BlockPos pos)
    {
        return this.getBlockState(pos).getBlock().getMaterial() == Material.water;
    }

    public boolean canSnowAt(BlockPos pos, boolean checkLight)
    {
        BiomeGenBase biomeGen = this.getBiomeGenForCoords(pos);
        float floatTemperature = biomeGen.getFloatTemperature(pos);

        if (floatTemperature > 0.15F)
        {
            return false;
        }

        if (!checkLight)
        {
            return true;
        }

        if (pos.getY() >= 0 && pos.getY() < 256 && this.getLightFor(EnumSkyBlock.BLOCK, pos) < 10)
        {
            Block block = this.getBlockState(pos).getBlock();

            if (block.getMaterial() == Material.air && Blocks.snow_layer.canPlaceBlockAt(this, pos))
            {
                return true;
            }
        }

        return false;
    }

    public boolean checkLight(BlockPos pos)
    {
        boolean lightChanged = false;

        if (!this.provider.getHasNoSky())
        {
            lightChanged |= this.checkLightFor(EnumSkyBlock.SKY, pos);
        }

        return lightChanged | this.checkLightFor(EnumSkyBlock.BLOCK, pos);
    }

    private int getRawLight(BlockPos pos, EnumSkyBlock lightType)
    {
        if (lightType == EnumSkyBlock.SKY && this.canSeeSky(pos))
        {
            return 15;
        }

        Block block = this.getBlockState(pos).getBlock();
        int lightLevel = lightType == EnumSkyBlock.SKY ? 0 : block.getLightValue();
        int lightOpacity = block.getLightOpacity();

        if (lightOpacity >= 15 && block.getLightValue() > 0)
        {
            lightOpacity = 1;
        }

        if (lightOpacity < 1)
        {
            lightOpacity = 1;
        }

        if (lightOpacity >= 15)
        {
            return 0;
        }

        if (lightLevel >= 14)
        {
            return lightLevel;
        }

        for (EnumFacing facing : EnumFacing.values())
        {
            BlockPos blockPos = pos.offset(facing);
            int neighborLight = this.getLightFor(lightType, blockPos) - lightOpacity;

            if (neighborLight > lightLevel)
            {
                lightLevel = neighborLight;
            }

            if (lightLevel >= 14)
            {
                return lightLevel;
            }
        }

        return lightLevel;
    }

    public boolean checkLightFor(EnumSkyBlock lightType, BlockPos pos)
    {
        if (!this.isAreaLoaded(pos, 17, false))
        {
            return false;
        }

        int queueReadIndex = 0;
        int queueWriteIndex = 0;
        this.theProfiler.startSection("getBrightness");
        int light = this.getLightFor(lightType, pos);
        int rawLight = this.getRawLight(pos, lightType);
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        if (rawLight > light)
        {
            this.lightUpdateBlockList[queueWriteIndex++] = 133152;
        }
        else if (rawLight < light)
        {
            this.lightUpdateBlockList[queueWriteIndex++] = 133152 | light << 18;

            while (queueReadIndex < queueWriteIndex)
            {
                int packedEntry = this.lightUpdateBlockList[queueReadIndex++];
                int entryX = (packedEntry & 63) - 32 + x;
                int entryY = (packedEntry >> 6 & 63) - 32 + y;
                int entryZ = (packedEntry >> 12 & 63) - 32 + z;
                int entryLight = packedEntry >> 18 & 15;
                BlockPos blockPos = new BlockPos(entryX, entryY, entryZ);
                int storedLight = this.getLightFor(lightType, blockPos);

                if (storedLight == entryLight)
                {
                    this.setLightFor(lightType, blockPos, 0);

                    if (entryLight > 0)
                    {
                        int distanceX = MathHelper.abs_int(entryX - x);
                        int distanceY = MathHelper.abs_int(entryY - y);
                        int distanceZ = MathHelper.abs_int(entryZ - z);

                        if (distanceX + distanceY + distanceZ < 17)
                        {
                            BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                            for (EnumFacing facing : EnumFacing.values())
                            {
                                int xIn = entryX + facing.getFrontOffsetX();
                                int yIn = entryY + facing.getFrontOffsetY();
                                int zIn = entryZ + facing.getFrontOffsetZ();
                                blockpos$mutableblockpos.set(xIn, yIn, zIn);
                                int neighborOpacity = Math.max(1, this.getBlockState(blockpos$mutableblockpos).getBlock().getLightOpacity());
                                storedLight = this.getLightFor(lightType, blockpos$mutableblockpos);

                                if (storedLight == entryLight - neighborOpacity && queueWriteIndex < this.lightUpdateBlockList.length)
                                {
                                    this.lightUpdateBlockList[queueWriteIndex++] = xIn - x + 32 | yIn - y + 32 << 6 | zIn - z + 32 << 12 | entryLight - neighborOpacity << 18;
                                }
                            }
                        }
                    }
                }
            }

            queueReadIndex = 0;
        }

        this.theProfiler.endSection();
        this.theProfiler.startSection("checkedPosition < toCheckCount");

        while (queueReadIndex < queueWriteIndex)
        {
            int relightEntry = this.lightUpdateBlockList[queueReadIndex++];
            int relightX = (relightEntry & 63) - 32 + x;
            int relightY = (relightEntry >> 6 & 63) - 32 + y;
            int relightZ = (relightEntry >> 12 & 63) - 32 + z;
            BlockPos relightPos = new BlockPos(relightX, relightY, relightZ);
            int currentLight = this.getLightFor(lightType, relightPos);
            int computedLight = this.getRawLight(relightPos, lightType);

            if (computedLight != currentLight)
            {
                this.setLightFor(lightType, relightPos, computedLight);

                if (computedLight > currentLight)
                {
                    int relightDistanceX = Math.abs(relightX - x);
                    int relightDistanceY = Math.abs(relightY - y);
                    int relightDistanceZ = Math.abs(relightZ - z);
                    boolean hasQueueSpace = queueWriteIndex < this.lightUpdateBlockList.length - 6;

                    if (relightDistanceX + relightDistanceY + relightDistanceZ < 17 && hasQueueSpace)
                    {
                        if (this.getLightFor(lightType, relightPos.west()) < computedLight)
                        {
                            this.lightUpdateBlockList[queueWriteIndex++] = relightX - 1 - x + 32 + (relightY - y + 32 << 6) + (relightZ - z + 32 << 12);
                        }

                        if (this.getLightFor(lightType, relightPos.east()) < computedLight)
                        {
                            this.lightUpdateBlockList[queueWriteIndex++] = relightX + 1 - x + 32 + (relightY - y + 32 << 6) + (relightZ - z + 32 << 12);
                        }

                        if (this.getLightFor(lightType, relightPos.down()) < computedLight)
                        {
                            this.lightUpdateBlockList[queueWriteIndex++] = relightX - x + 32 + (relightY - 1 - y + 32 << 6) + (relightZ - z + 32 << 12);
                        }

                        if (this.getLightFor(lightType, relightPos.up()) < computedLight)
                        {
                            this.lightUpdateBlockList[queueWriteIndex++] = relightX - x + 32 + (relightY + 1 - y + 32 << 6) + (relightZ - z + 32 << 12);
                        }

                        if (this.getLightFor(lightType, relightPos.north()) < computedLight)
                        {
                            this.lightUpdateBlockList[queueWriteIndex++] = relightX - x + 32 + (relightY - y + 32 << 6) + (relightZ - 1 - z + 32 << 12);
                        }

                        if (this.getLightFor(lightType, relightPos.south()) < computedLight)
                        {
                            this.lightUpdateBlockList[queueWriteIndex++] = relightX - x + 32 + (relightY - y + 32 << 6) + (relightZ + 1 - z + 32 << 12);
                        }
                    }
                }
            }
        }

        this.theProfiler.endSection();
        return true;
    }

    public boolean tickUpdates(boolean runAllPending)
    {
        return false;
    }

    public List<NextTickListEntry> getPendingBlockUpdates(Chunk chunkIn, boolean remove)
    {
        return null;
    }

    public List<NextTickListEntry> getPendingBlockUpdatesInBox(StructureBoundingBox structureBB, boolean remove)
    {
        return null;
    }

    public List<Entity> getEntitiesWithinAABBExcludingEntity(Entity entityIn, AxisAlignedBB bb)
    {
        return this.getEntitiesInAABBexcluding(entityIn, bb, EntitySelectors.NOT_SPECTATING);
    }

    public List<Entity> getEntitiesInAABBexcluding(Entity entityIn, AxisAlignedBB boundingBox, Predicate<? super Entity> predicate)
    {
        List<Entity> list = Lists.newArrayList();
        int minChunkX = MathHelper.floor_double((boundingBox.minX - 2.0) / 16.0);
        int maxChunkX = MathHelper.floor_double((boundingBox.maxX + 2.0) / 16.0);
        int minChunkZ = MathHelper.floor_double((boundingBox.minZ - 2.0) / 16.0);
        int maxChunkZ = MathHelper.floor_double((boundingBox.maxZ + 2.0) / 16.0);

        for (int index = minChunkX; index <= maxChunkX; index++)
        {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++)
            {
                if (this.isChunkLoaded(index, chunkZ, true))
                {
                    this.getChunkFromChunkCoords(index, chunkZ).getEntitiesWithinAABBForEntity(entityIn, boundingBox, list, predicate);
                }
            }
        }

        return list;
    }

    public <T extends Entity> List<T> getEntities(Class<? extends T> entityType, Predicate<? super T> filter)
    {
        List<T> list = Lists.newArrayList();

        for (Entity entity : this.loadedEntityList)
        {
            if (entityType.isAssignableFrom(entity.getClass()) && filter.apply((T)entity))
            {
                list.add((T)entity);
            }
        }

        return list;
    }

    public <T extends Entity> List<T> getPlayers(Class<? extends T> playerType, Predicate<? super T> filter)
    {
        List<T> list = Lists.newArrayList();

        for (Entity entity : this.playerEntities)
        {
            if (playerType.isAssignableFrom(entity.getClass()) && filter.apply((T)entity))
            {
                list.add((T)entity);
            }
        }

        return list;
    }

    public <T extends Entity> List<T> getEntitiesWithinAABB(Class<? extends T> classEntity, AxisAlignedBB bb)
    {
        return this.getEntitiesWithinAABB(classEntity, bb, EntitySelectors.NOT_SPECTATING);
    }

    public <T extends Entity> List<T> getEntitiesWithinAABB(Class<? extends T> clazz, AxisAlignedBB aabb, Predicate<? super T> filter)
    {
        int minChunkX = MathHelper.floor_double((aabb.minX - 2.0) / 16.0);
        int maxChunkX = MathHelper.floor_double((aabb.maxX + 2.0) / 16.0);
        int minChunkZ = MathHelper.floor_double((aabb.minZ - 2.0) / 16.0);
        int maxChunkZ = MathHelper.floor_double((aabb.maxZ + 2.0) / 16.0);
        List<T> list = Lists.newArrayList();

        for (int index = minChunkX; index <= maxChunkX; index++)
        {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++)
            {
                if (this.isChunkLoaded(index, chunkZ, true))
                {
                    this.getChunkFromChunkCoords(index, chunkZ).getEntitiesOfTypeWithinAAAB(clazz, aabb, list, filter);
                }
            }
        }

        return list;
    }

    public <T extends Entity> T findNearestEntityWithinAABB(Class<? extends T> entityType, AxisAlignedBB aabb, T closestTo)
    {
        List<T> entities = this.getEntitiesWithinAABB(entityType, aabb);
        T nearestEntity = null;
        double nearestDistanceSq = Double.MAX_VALUE;

        for (int index = 0; index < entities.size(); index++)
        {
            T candidateEntity = (T)entities.get(index);

            if (candidateEntity != closestTo && EntitySelectors.NOT_SPECTATING.apply(candidateEntity))
            {
                double distanceSqToEntity = closestTo.getDistanceSqToEntity(candidateEntity);

                if (!(distanceSqToEntity > nearestDistanceSq))
                {
                    nearestEntity = candidateEntity;
                    nearestDistanceSq = distanceSqToEntity;
                }
            }
        }

        return nearestEntity;
    }

    public Entity getEntityByID(int id)
    {
        return this.entitiesById.lookup(id);
    }

    public List<Entity> getLoadedEntityList()
    {
        return this.loadedEntityList;
    }

    public void markChunkDirty(BlockPos pos, TileEntity unusedTileEntity)
    {
        if (this.isBlockLoaded(pos))
        {
            this.getChunkFromBlockCoords(pos).setChunkModified();
        }
    }

    public int countEntities(Class<?> entityType)
    {
        int entityCount = 0;

        for (Entity entity : this.loadedEntityList)
        {
            if ((!(entity instanceof EntityLiving) || !((EntityLiving)entity).isNoDespawnRequired()) && entityType.isAssignableFrom(entity.getClass()))
            {
                entityCount++;
            }
        }

        return entityCount;
    }

    public void loadEntities(Collection<Entity> entityCollection)
    {
        this.loadedEntityList.addAll(entityCollection);

        for (Entity entity : entityCollection)
        {
            this.onEntityAdded(entity);
        }
    }

    public void unloadEntities(Collection<Entity> entityCollection)
    {
        this.unloadedEntityList.addAll(entityCollection);
    }

    public boolean canBlockBePlaced(Block blockIn, BlockPos pos, boolean skipCollisionCheck, EnumFacing side, Entity entityIn, ItemStack itemStackIn)
    {
        Block block = this.getBlockState(pos).getBlock();
        AxisAlignedBB axisAlignedBB = skipCollisionCheck ? null : blockIn.getCollisionBoundingBox(this, pos, blockIn.getDefaultState());

        if (axisAlignedBB != null && !this.checkNoEntityCollision(axisAlignedBB, entityIn))
        {
            return false;
        }
        else
        {
            return block.getMaterial() == Material.circuits && blockIn == Blocks.anvil
                   ? true
                   : block.getMaterial().isReplaceable() && blockIn.canReplace(this, pos, side, itemStackIn);
        }
    }

    public int getSeaLevel()
    {
        return this.seaLevel;
    }

    public void setSeaLevel(int seaLevelIn)
    {
        this.seaLevel = seaLevelIn;
    }

    @Override
    public int getStrongPower(BlockPos pos, EnumFacing direction)
    {
        IBlockState blockState = this.getBlockState(pos);
        return blockState.getBlock().getStrongPower(this, pos, blockState, direction);
    }

    @Override
    public WorldType getWorldType()
    {
        return this.worldInfo.getTerrainType();
    }

    public int getStrongPower(BlockPos pos)
    {
        int maxPower = 0;
        maxPower = Math.max(maxPower, this.getStrongPower(pos.down(), EnumFacing.DOWN));

        if (maxPower >= 15)
        {
            return maxPower;
        }

        maxPower = Math.max(maxPower, this.getStrongPower(pos.up(), EnumFacing.UP));

        if (maxPower >= 15)
        {
            return maxPower;
        }

        maxPower = Math.max(maxPower, this.getStrongPower(pos.north(), EnumFacing.NORTH));

        if (maxPower >= 15)
        {
            return maxPower;
        }

        maxPower = Math.max(maxPower, this.getStrongPower(pos.south(), EnumFacing.SOUTH));

        if (maxPower >= 15)
        {
            return maxPower;
        }

        maxPower = Math.max(maxPower, this.getStrongPower(pos.west(), EnumFacing.WEST));

        if (maxPower >= 15)
        {
            return maxPower;
        }

        maxPower = Math.max(maxPower, this.getStrongPower(pos.east(), EnumFacing.EAST));
        return maxPower >= 15 ? maxPower : maxPower;
    }

    public boolean isSidePowered(BlockPos pos, EnumFacing side)
    {
        return this.getRedstonePower(pos, side) > 0;
    }

    public int getRedstonePower(BlockPos pos, EnumFacing facing)
    {
        IBlockState blockState = this.getBlockState(pos);
        Block block = blockState.getBlock();
        return block.isNormalCube() ? this.getStrongPower(pos) : block.getWeakPower(this, pos, blockState, facing);
    }

    public boolean isBlockPowered(BlockPos pos)
    {
        if (this.getRedstonePower(pos.down(), EnumFacing.DOWN) > 0)
        {
            return true;
        }
        else if (this.getRedstonePower(pos.up(), EnumFacing.UP) > 0)
        {
            return true;
        }
        else if (this.getRedstonePower(pos.north(), EnumFacing.NORTH) > 0)
        {
            return true;
        }
        else if (this.getRedstonePower(pos.south(), EnumFacing.SOUTH) > 0)
        {
            return true;
        }
        else
        {
            return this.getRedstonePower(pos.west(), EnumFacing.WEST) > 0
                   ? true
                   : this.getRedstonePower(pos.east(), EnumFacing.EAST) > 0;
        }
    }

    public int isBlockIndirectlyGettingPowered(BlockPos pos)
    {
        int maxPower = 0;

        for (EnumFacing facing : EnumFacing.values())
        {
            int redstonePower = this.getRedstonePower(pos.offset(facing), facing);

            if (redstonePower >= 15)
            {
                return 15;
            }

            if (redstonePower > maxPower)
            {
                maxPower = redstonePower;
            }
        }

        return maxPower;
    }

    public EntityPlayer getClosestPlayerToEntity(Entity entityIn, double distance)
    {
        return this.getClosestPlayer(entityIn.posX, entityIn.posY, entityIn.posZ, distance);
    }

    public EntityPlayer getClosestPlayer(double x, double y, double z, double distance)
    {
        double closestDistanceSq = -1.0;
        EntityPlayer entityPlayer = null;

        for (int index = 0; index < this.playerEntities.size(); index++)
        {
            EntityPlayer candidatePlayer = this.playerEntities.get(index);

            if (EntitySelectors.NOT_SPECTATING.apply(candidatePlayer))
            {
                double distanceSq = candidatePlayer.getDistanceSq(x, y, z);

                if ((distance < 0.0 || distanceSq < distance * distance) && (closestDistanceSq == -1.0 || distanceSq < closestDistanceSq))
                {
                    closestDistanceSq = distanceSq;
                    entityPlayer = candidatePlayer;
                }
            }
        }

        return entityPlayer;
    }

    public boolean isAnyPlayerWithinRangeAt(double x, double y, double z, double range)
    {
        for (int index = 0; index < this.playerEntities.size(); index++)
        {
            EntityPlayer entityPlayer = this.playerEntities.get(index);

            if (EntitySelectors.NOT_SPECTATING.apply(entityPlayer))
            {
                double distanceSq = entityPlayer.getDistanceSq(x, y, z);

                if (range < 0.0 || distanceSq < range * range)
                {
                    return true;
                }
            }
        }

        return false;
    }

    public EntityPlayer getPlayerEntityByName(String name)
    {
        for (int index = 0; index < this.playerEntities.size(); index++)
        {
            EntityPlayer entityPlayer = this.playerEntities.get(index);

            if (name.equals(entityPlayer.getName()))
            {
                return entityPlayer;
            }
        }

        return null;
    }

    public EntityPlayer getPlayerEntityByUUID(UUID uuid)
    {
        for (int index = 0; index < this.playerEntities.size(); index++)
        {
            EntityPlayer entityPlayer = this.playerEntities.get(index);

            if (uuid.equals(entityPlayer.getUniqueID()))
            {
                return entityPlayer;
            }
        }

        return null;
    }

    public void sendQuittingDisconnectingPacket()
    {
    }

    public void checkSessionLock() throws MinecraftException
    {
        this.saveHandler.checkSessionLock();
    }

    public void setTotalWorldTime(long worldTime)
    {
        this.worldInfo.setWorldTotalTime(worldTime);
    }

    public long getSeed()
    {
        return this.worldInfo.getSeed();
    }

    public long getTotalWorldTime()
    {
        return this.worldInfo.getWorldTotalTime();
    }

    public long getWorldTime()
    {
        return this.worldInfo.getWorldTime();
    }

    public void setWorldTime(long time)
    {
        this.worldInfo.setWorldTime(time);
    }

    public BlockPos getSpawnPoint()
    {
        BlockPos blockPos = new BlockPos(this.worldInfo.getSpawnX(), this.worldInfo.getSpawnY(), this.worldInfo.getSpawnZ());

        if (!this.getWorldBorder().contains(blockPos))
        {
            blockPos = this.getHeight(new BlockPos(this.getWorldBorder().getCenterX(), 0.0, this.getWorldBorder().getCenterZ()));
        }

        return blockPos;
    }

    public void setSpawnPoint(BlockPos pos)
    {
        this.worldInfo.setSpawn(pos);
    }

    public void joinEntityInSurroundings(Entity entityIn)
    {
        int entityChunkX = MathHelper.floor_double(entityIn.posX / 16.0);
        int entityChunkZ = MathHelper.floor_double(entityIn.posZ / 16.0);
        int chunkRadius = 2;

        for (int index = entityChunkX - chunkRadius; index <= entityChunkX + chunkRadius; index++)
        {
            for (int chunkZ = entityChunkZ - chunkRadius; chunkZ <= entityChunkZ + chunkRadius; chunkZ++)
            {
                this.getChunkFromChunkCoords(index, chunkZ);
            }
        }

        if (!this.loadedEntityList.contains(entityIn))
        {
            this.loadedEntityList.add(entityIn);
        }
    }

    public boolean isBlockModifiable(EntityPlayer player, BlockPos pos)
    {
        return true;
    }

    public void setEntityState(Entity entityIn, byte state)
    {
    }

    public IChunkProvider getChunkProvider()
    {
        return this.chunkProvider;
    }

    public void addBlockEvent(BlockPos pos, Block blockIn, int eventID, int eventParam)
    {
        blockIn.onBlockEventReceived(this, pos, this.getBlockState(pos), eventID, eventParam);
    }

    public ISaveHandler getSaveHandler()
    {
        return this.saveHandler;
    }

    public WorldInfo getWorldInfo()
    {
        return this.worldInfo;
    }

    public GameRules getGameRules()
    {
        return this.worldInfo.getGameRulesInstance();
    }

    public void updateAllPlayersSleepingFlag()
    {
    }

    public float getThunderStrength(float delta)
    {
        return (this.prevThunderingStrength + (this.thunderingStrength - this.prevThunderingStrength) * delta) * this.getRainStrength(delta);
    }

    public void setThunderStrength(float strength)
    {
        this.prevThunderingStrength = strength;
        this.thunderingStrength = strength;
    }

    public float getRainStrength(float delta)
    {
        return this.prevRainingStrength + (this.rainingStrength - this.prevRainingStrength) * delta;
    }

    public void setRainStrength(float strength)
    {
        this.prevRainingStrength = strength;
        this.rainingStrength = strength;
    }

    public boolean isThundering()
    {
        return this.getThunderStrength(1.0F) > 0.9;
    }

    public boolean isRaining()
    {
        return this.getRainStrength(1.0F) > 0.2;
    }

    public boolean isRainingAt(BlockPos strikePosition)
    {
        if (!this.isRaining())
        {
            return false;
        }
        else if (!this.canSeeSky(strikePosition))
        {
            return false;
        }
        else if (this.getPrecipitationHeight(strikePosition).getY() > strikePosition.getY())
        {
            return false;
        }
        else
        {
            BiomeGenBase biomeGen = this.getBiomeGenForCoords(strikePosition);

            if (biomeGen.getEnableSnow())
            {
                return false;
            }
            else
            {
                return this.canSnowAt(strikePosition, false) ? false : biomeGen.canRain();
            }
        }
    }

    public boolean isBlockinHighHumidity(BlockPos pos)
    {
        BiomeGenBase biomeGen = this.getBiomeGenForCoords(pos);
        return biomeGen.isHighHumidity();
    }

    public MapStorage getMapStorage()
    {
        return this.mapStorage;
    }

    public void setItemData(String dataID, WorldSavedData worldSavedDataIn)
    {
        this.mapStorage.setData(dataID, worldSavedDataIn);
    }

    public WorldSavedData loadItemData(Class<? extends WorldSavedData> clazz, String dataID)
    {
        return this.mapStorage.loadData(clazz, dataID);
    }

    public int getUniqueDataId(String key)
    {
        return this.mapStorage.getUniqueDataId(key);
    }

    public void playBroadcastSound(int id, BlockPos pos, int data)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            this.worldAccesses.get(index).broadcastSound(id, pos, data);
        }
    }

    public void playAuxSFX(int type, BlockPos pos, int data)
    {
        this.playAuxSFXAtEntity(null, type, pos, data);
    }

    public void playAuxSFXAtEntity(EntityPlayer player, int sfxType, BlockPos pos, int data)
    {
        try
        {
            for (int index = 0; index < this.worldAccesses.size(); index++)
            {
                this.worldAccesses.get(index).playAuxSFX(player, sfxType, pos, data);
            }
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Playing level event");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Level event being played");
            crashReportCategory.addCrashSection("Block coordinates", CrashReportCategory.getCoordinateInfo(pos));
            crashReportCategory.addCrashSection("Event source", player);
            crashReportCategory.addCrashSection("Event type", sfxType);
            crashReportCategory.addCrashSection("Event data", data);
            throw new ReportedException(crashReport);
        }
    }

    public int getHeight()
    {
        return 256;
    }

    public int getActualHeight()
    {
        return this.provider.getHasNoSky() ? 128 : 256;
    }

    public Random setRandomSeed(int seedX, int seedY, int seedZ)
    {
        long combinedSeed = seedX * 341873128712L + seedY * 132897987541L + this.getWorldInfo().getSeed() + seedZ;
        this.rand.setSeed(combinedSeed);
        return this.rand;
    }

    public BlockPos getStrongholdPos(String name, BlockPos pos)
    {
        return this.getChunkProvider().getStrongholdGen(this, name, pos);
    }

    @Override
    public boolean extendedLevelsInChunkCache()
    {
        return false;
    }

    public double getHorizon()
    {
        return this.worldInfo.getTerrainType() == WorldType.FLAT ? 0.0 : 63.0;
    }

    public CrashReportCategory addWorldInfoToCrashReport(CrashReport report)
    {
        CrashReportCategory crashReportCategory = report.makeCategoryDepth("Affected level", 1);
        crashReportCategory.addCrashSection("Level name", this.worldInfo == null ? "????" : this.worldInfo.getWorldName());
        crashReportCategory.addCrashSectionCallable("All players", new Callable<String>()
        {
            public String call()
            {
                return World.this.playerEntities.size() + " total; " + World.this.playerEntities.toString();
            }
        });
        crashReportCategory.addCrashSectionCallable("Chunk stats", new Callable<String>()
        {
            public String call()
            {
                return World.this.chunkProvider.makeString();
            }
        });

        try
        {
            this.worldInfo.addToCrashReport(crashReportCategory);
        }
        catch (Throwable throwable)
        {
            crashReportCategory.addCrashSectionThrowable("Level Data Unobtainable", throwable);
        }

        return crashReportCategory;
    }

    public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress)
    {
        for (int index = 0; index < this.worldAccesses.size(); index++)
        {
            IWorldAccess worldAccess = this.worldAccesses.get(index);
            worldAccess.sendBlockBreakProgress(breakerId, pos, progress);
        }
    }

    public Calendar getCurrentDate()
    {
        if (this.getTotalWorldTime() % 600L == 0L)
        {
            this.theCalendar.setTimeInMillis(MinecraftServer.getCurrentTimeMillis());
        }

        return this.theCalendar;
    }

    public void makeFireworks(
        double x, double y, double z, double motionX, double motionY, double motionZ, NBTTagCompound compund
    )
    {
    }

    public Scoreboard getScoreboard()
    {
        return this.worldScoreboard;
    }

    public void updateComparatorOutputLevel(BlockPos pos, Block blockIn)
    {
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            BlockPos blockPos = pos.offset(facing);

            if (this.isBlockLoaded(blockPos))
            {
                IBlockState blockState = this.getBlockState(blockPos);

                if (Blocks.unpowered_comparator.isAssociated(blockState.getBlock()))
                {
                    blockState.getBlock().onNeighborBlockChange(this, blockPos, blockState, blockIn);
                }
                else if (blockState.getBlock().isNormalCube())
                {
                    blockPos = blockPos.offset(facing);
                    blockState = this.getBlockState(blockPos);

                    if (Blocks.unpowered_comparator.isAssociated(blockState.getBlock()))
                    {
                        blockState.getBlock().onNeighborBlockChange(this, blockPos, blockState, blockIn);
                    }
                }
            }
        }
    }

    public DifficultyInstance getDifficultyForLocation(BlockPos pos)
    {
        long chunkInhabitedTime = 0L;
        float moonPhaseFactor = 0.0F;

        if (this.isBlockLoaded(pos))
        {
            moonPhaseFactor = this.getCurrentMoonPhaseFactor();
            chunkInhabitedTime = this.getChunkFromBlockCoords(pos).getInhabitedTime();
        }

        return new DifficultyInstance(this.getDifficulty(), this.getWorldTime(), chunkInhabitedTime, moonPhaseFactor);
    }

    public EnumDifficulty getDifficulty()
    {
        return this.getWorldInfo().getDifficulty();
    }

    public int getSkylightSubtracted()
    {
        return this.skylightSubtracted;
    }

    public void setSkylightSubtracted(int newSkylightSubtracted)
    {
        this.skylightSubtracted = newSkylightSubtracted;
    }

    public int getLastLightningBolt()
    {
        return this.lastLightningBolt;
    }

    public void setLastLightningBolt(int lastLightningBoltIn)
    {
        this.lastLightningBolt = lastLightningBoltIn;
    }

    public boolean isFindingSpawnPoint()
    {
        return this.findingSpawnPoint;
    }

    public VillageCollection getVillageCollection()
    {
        return this.villageCollectionObj;
    }

    public WorldBorder getWorldBorder()
    {
        return this.worldBorder;
    }

    public boolean isSpawnChunk(int x, int z)
    {
        BlockPos spawnPoint = this.getSpawnPoint();
        int spawnDistanceX = x * 16 + 8 - spawnPoint.getX();
        int spawnDistanceZ = z * 16 + 8 - spawnPoint.getZ();
        int maxSpawnDistance = 128;
        return spawnDistanceX >= -maxSpawnDistance && spawnDistanceX <= maxSpawnDistance && spawnDistanceZ >= -maxSpawnDistance && spawnDistanceZ <= maxSpawnDistance;
    }
}
