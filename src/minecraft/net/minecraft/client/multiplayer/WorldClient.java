package net.minecraft.client.multiplayer;

import com.google.common.collect.Sets;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSoundMinecart;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.particle.EntityFirework;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.SaveDataMemoryStorage;
import net.minecraft.world.storage.SaveHandlerMP;
import net.minecraft.world.storage.WorldInfo;

public class WorldClient extends World
{
    private NetHandlerPlayClient sendQueue;
    private ChunkProviderClient clientChunkProvider;
    private final Set<Entity> entityList = Sets.newHashSet();
    private final Set<Entity> entitySpawnQueue = Sets.newHashSet();
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Set<ChunkCoordIntPair> previousActiveChunkSet = Sets.newHashSet();

    public WorldClient(NetHandlerPlayClient netHandler, WorldSettings settings, int dimension, EnumDifficulty difficulty, Profiler profilerIn)
    {
        super(new SaveHandlerMP(), new WorldInfo(settings, "MpServer"), WorldProvider.getProviderForDimension(dimension), profilerIn, true);
        this.sendQueue = netHandler;
        this.getWorldInfo().setDifficulty(difficulty);
        this.setSpawnPoint(new BlockPos(8, 64, 8));
        this.provider.registerWorld(this);
        this.chunkProvider = this.createChunkProvider();
        this.mapStorage = new SaveDataMemoryStorage();
        this.calculateInitialSkylight();
        this.calculateInitialWeather();
    }

    @Override
    public void tick()
    {
        super.tick();
        this.setTotalWorldTime(this.getTotalWorldTime() + 1L);

        if (this.getGameRules().getBoolean("doDaylightCycle"))
        {
            this.setWorldTime(this.getWorldTime() + 1L);
        }

        this.theProfiler.startSection("reEntryProcessing");

        for (int index = 0; index < 10 && !this.entitySpawnQueue.isEmpty(); index++)
        {
            Entity entity = this.entitySpawnQueue.iterator().next();
            this.entitySpawnQueue.remove(entity);

            if (!this.loadedEntityList.contains(entity))
            {
                this.spawnEntityInWorld(entity);
            }
        }

        this.theProfiler.endStartSection("chunkCache");
        this.clientChunkProvider.unloadQueuedChunks();
        this.theProfiler.endStartSection("blocks");
        this.updateBlocks();
        this.theProfiler.endSection();
    }

    public void invalidateBlockReceiveRegion(int x1, int y1, int z1, int x2, int y2, int z2)
    {
    }

    @Override
    protected IChunkProvider createChunkProvider()
    {
        this.clientChunkProvider = new ChunkProviderClient(this);
        return this.clientChunkProvider;
    }

    @Override
    protected void updateBlocks()
    {
        super.updateBlocks();
        this.previousActiveChunkSet.retainAll(this.activeChunkSet);

        if (this.previousActiveChunkSet.size() == this.activeChunkSet.size())
        {
            this.previousActiveChunkSet.clear();
        }

        int newChunkCount = 0;

        for (ChunkCoordIntPair chunkCoordIntPair : this.activeChunkSet)
        {
            if (!this.previousActiveChunkSet.contains(chunkCoordIntPair))
            {
                int x = chunkCoordIntPair.chunkXPos * 16;
                int z = chunkCoordIntPair.chunkZPos * 16;
                this.theProfiler.startSection("getChunk");
                Chunk chunk = this.getChunkFromChunkCoords(chunkCoordIntPair.chunkXPos, chunkCoordIntPair.chunkZPos);
                this.playMoodSoundAndCheckLight(x, z, chunk);
                this.theProfiler.endSection();
                this.previousActiveChunkSet.add(chunkCoordIntPair);

                if (++newChunkCount >= 10)
                {
                    return;
                }
            }
        }
    }

    public void doPreChunk(int chuncX, int chuncZ, boolean loadChunk)
    {
        if (loadChunk)
        {
            this.clientChunkProvider.loadChunk(chuncX, chuncZ);
        }
        else
        {
            this.clientChunkProvider.unloadChunk(chuncX, chuncZ);
        }

        if (!loadChunk)
        {
            this.markBlockRangeForRenderUpdate(chuncX * 16, 0, chuncZ * 16, chuncX * 16 + 15, 256, chuncZ * 16 + 15);
        }
    }

    @Override
    public boolean spawnEntityInWorld(Entity entityIn)
    {
        boolean wasSpawned = super.spawnEntityInWorld(entityIn);
        this.entityList.add(entityIn);

        if (!wasSpawned)
        {
            this.entitySpawnQueue.add(entityIn);
        }
        else if (entityIn instanceof EntityMinecart)
        {
            this.mc.getSoundHandler().playSound(new MovingSoundMinecart((EntityMinecart)entityIn));
        }

        return wasSpawned;
    }

    @Override
    public void removeEntity(Entity entityIn)
    {
        super.removeEntity(entityIn);
        this.entityList.remove(entityIn);
    }

    @Override
    protected void onEntityAdded(Entity entityIn)
    {
        super.onEntityAdded(entityIn);

        if (this.entitySpawnQueue.contains(entityIn))
        {
            this.entitySpawnQueue.remove(entityIn);
        }
    }

    @Override
    protected void onEntityRemoved(Entity entityIn)
    {
        super.onEntityRemoved(entityIn);
        boolean wasQueuedForRespawn = false;

        if (this.entityList.contains(entityIn))
        {
            if (entityIn.isEntityAlive())
            {
                this.entitySpawnQueue.add(entityIn);
                wasQueuedForRespawn = true;
            }
            else
            {
                this.entityList.remove(entityIn);
            }
        }
    }

    public void addEntityToWorld(int entityID, Entity entityToSpawn)
    {
        Entity entity = this.getEntityByID(entityID);

        if (entity != null)
        {
            this.removeEntity(entity);
        }

        this.entityList.add(entityToSpawn);
        entityToSpawn.setEntityId(entityID);

        if (!this.spawnEntityInWorld(entityToSpawn))
        {
            this.entitySpawnQueue.add(entityToSpawn);
        }

        this.entitiesById.addKey(entityID, entityToSpawn);
    }

    @Override
    public Entity getEntityByID(int id)
    {
        return id == this.mc.thePlayer.getEntityId() ? this.mc.thePlayer : super.getEntityByID(id);
    }

    public Entity removeEntityFromWorld(int entityID)
    {
        Entity entity = this.entitiesById.removeObject(entityID);

        if (entity != null)
        {
            this.entityList.remove(entity);
            this.removeEntity(entity);
        }

        return entity;
    }

    public boolean invalidateRegionAndSetBlock(BlockPos pos, IBlockState state)
    {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        this.invalidateBlockReceiveRegion(x, y, z, x, y, z);
        return super.setBlockState(pos, state, 3);
    }

    @Override
    public void sendQuittingDisconnectingPacket()
    {
        this.sendQueue.getNetworkManager().closeChannel(new ChatComponentText("Quitting"));
    }

    @Override
    protected void updateWeather()
    {
    }

    @Override
    protected int getRenderDistanceChunks()
    {
        return this.mc.gameSettings.renderDistanceChunks;
    }

    public void doVoidFogParticles(int posX, int posY, int posZ)
    {
        int scatterRange = 16;
        Random random = new Random();
        ItemStack heldItem = this.mc.thePlayer.getHeldItem();
        boolean isHoldingBarrier = this.mc.playerController.getCurrentGameType() == WorldSettings.GameType.CREATIVE
                       && heldItem != null
                       && Block.getBlockFromItem(heldItem.getItem()) == Blocks.barrier;
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = 0; index < 1000; index++)
        {
            int xIn = posX + this.rand.nextInt(scatterRange) - this.rand.nextInt(scatterRange);
            int yIn = posY + this.rand.nextInt(scatterRange) - this.rand.nextInt(scatterRange);
            int zIn = posZ + this.rand.nextInt(scatterRange) - this.rand.nextInt(scatterRange);
            blockpos$mutableblockpos.set(xIn, yIn, zIn);
            IBlockState blockState = this.getBlockState(blockpos$mutableblockpos);
            blockState.getBlock().randomDisplayTick(this, blockpos$mutableblockpos, blockState, random);

            if (isHoldingBarrier && blockState.getBlock() == Blocks.barrier)
            {
                this.spawnParticle(EnumParticleTypes.BARRIER, xIn + 0.5F, yIn + 0.5F, zIn + 0.5F, 0.0, 0.0, 0.0);
            }
        }
    }

    public void removeAllEntities()
    {
        this.loadedEntityList.removeAll(this.unloadedEntityList);

        for (int index = 0; index < this.unloadedEntityList.size(); index++)
        {
            Entity entity = this.unloadedEntityList.get(index);
            int chunkCoordX = entity.chunkCoordX;
            int chunkCoordZ = entity.chunkCoordZ;

            if (entity.addedToChunk && this.isChunkLoaded(chunkCoordX, chunkCoordZ, true))
            {
                this.getChunkFromChunkCoords(chunkCoordX, chunkCoordZ).removeEntity(entity);
            }
        }

        for (int unloadedIndex = 0; unloadedIndex < this.unloadedEntityList.size(); unloadedIndex++)
        {
            this.onEntityRemoved(this.unloadedEntityList.get(unloadedIndex));
        }

        this.unloadedEntityList.clear();

        for (int loadedIndex = 0; loadedIndex < this.loadedEntityList.size(); loadedIndex++)
        {
            Entity loadedEntity = this.loadedEntityList.get(loadedIndex);

            if (loadedEntity.ridingEntity != null)
            {
                if (!loadedEntity.ridingEntity.isDead && loadedEntity.ridingEntity.riddenByEntity == loadedEntity)
                {
                    continue;
                }

                loadedEntity.ridingEntity.riddenByEntity = null;
                loadedEntity.ridingEntity = null;
            }

            if (loadedEntity.isDead)
            {
                int deadChunkX = loadedEntity.chunkCoordX;
                int deadChunkZ = loadedEntity.chunkCoordZ;

                if (loadedEntity.addedToChunk && this.isChunkLoaded(deadChunkX, deadChunkZ, true))
                {
                    this.getChunkFromChunkCoords(deadChunkX, deadChunkZ).removeEntity(loadedEntity);
                }

                this.loadedEntityList.remove(loadedIndex--);
                this.onEntityRemoved(loadedEntity);
            }
        }
    }

    @Override
    public CrashReportCategory addWorldInfoToCrashReport(CrashReport report)
    {
        CrashReportCategory crashReportCategory = super.addWorldInfoToCrashReport(report);
        crashReportCategory.addCrashSectionCallable("Forced entities", new Callable<String>()
        {
            public String call()
            {
                return WorldClient.this.entityList.size() + " total; " + WorldClient.this.entityList.toString();
            }
        });
        crashReportCategory.addCrashSectionCallable("Retry entities", new Callable<String>()
        {
            public String call()
            {
                return WorldClient.this.entitySpawnQueue.size() + " total; " + WorldClient.this.entitySpawnQueue.toString();
            }
        });
        crashReportCategory.addCrashSectionCallable("Server brand", new Callable<String>()
        {
            public String call() throws Exception
            {
                return WorldClient.this.mc.thePlayer.getClientBrand();
            }
        });
        crashReportCategory.addCrashSectionCallable("Server type", new Callable<String>()
        {
            public String call() throws Exception
            {
                return WorldClient.this.mc.getIntegratedServer() == null ? "Non-integrated multiplayer server" : "Integrated singleplayer server";
            }
        });
        return crashReportCategory;
    }

    public void playSoundAtPos(BlockPos pos, String soundName, float volume, float pitch, boolean distanceDelay)
    {
        this.playSound(
            pos.getX() + 0.5,
            pos.getY() + 0.5,
            pos.getZ() + 0.5,
            soundName,
            volume,
            pitch,
            distanceDelay
        );
    }

    @Override
    public void playSound(double x, double y, double z, String soundName, float volume, float pitch, boolean distanceDelay)
    {
        double distanceSq = this.mc.getRenderViewEntity().getDistanceSq(x, y, z);
        PositionedSoundRecord positionedSoundRecord = new PositionedSoundRecord(
            new ResourceLocation(soundName), volume, pitch, (float)x, (float)y, (float)z
        );

        if (distanceDelay && distanceSq > 100.0)
        {
            double delaySeconds = Math.sqrt(distanceSq) / 40.0;
            this.mc.getSoundHandler().playDelayedSound(positionedSoundRecord, (int)(delaySeconds * 20.0));
        }
        else
        {
            this.mc.getSoundHandler().playSound(positionedSoundRecord);
        }
    }

    @Override
    public void makeFireworks(
        double x, double y, double z, double motionX, double motionY, double motionZ, NBTTagCompound compund
    )
    {
        this.mc
        .effectRenderer
        .addEffect(
            new EntityFirework.StarterFX(
                this, x, y, z, motionX, motionY, motionZ, this.mc.effectRenderer, compund
            )
        );
    }

    public void setWorldScoreboard(Scoreboard scoreboardIn)
    {
        this.worldScoreboard = scoreboardIn;
    }

    @Override
    public void setWorldTime(long time)
    {
        if (time < 0L)
        {
            time = -time;
            this.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
        }
        else
        {
            this.getGameRules().setOrCreateGameRule("doDaylightCycle", "true");
        }

        super.setWorldTime(time);
    }
}
