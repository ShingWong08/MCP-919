package net.minecraft.server.management;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S22PacketMultiBlockChange;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.LongHashMap;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PlayerManager
{
    private static final Logger pmLogger = LogManager.getLogger();
    private final WorldServer theWorldServer;
    private final List<EntityPlayerMP> players = Lists.newArrayList();
    private final LongHashMap<PlayerManager.PlayerInstance> playerInstances = new LongHashMap<>();
    private final List<PlayerManager.PlayerInstance> playerInstancesToUpdate = Lists.newArrayList();
    private final List<PlayerManager.PlayerInstance> playerInstanceList = Lists.newArrayList();
    private int playerViewRadius;
    private long previousTotalWorldTime;
    private final int[][] xzDirectionsConst = new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    public PlayerManager(WorldServer serverWorld)
    {
        this.theWorldServer = serverWorld;
        this.setPlayerViewRadius(serverWorld.getMinecraftServer().getConfigurationManager().getViewDistance());
    }

    public WorldServer getWorldServer()
    {
        return this.theWorldServer;
    }

    public void updatePlayerInstances()
    {
        long totalWorldTime = this.theWorldServer.getTotalWorldTime();

        if (totalWorldTime - this.previousTotalWorldTime > 8000L)
        {
            this.previousTotalWorldTime = totalWorldTime;

            for (int index = 0; index < this.playerInstanceList.size(); index++)
            {
                PlayerManager.PlayerInstance playermanager$playerinstance = this.playerInstanceList.get(index);
                playermanager$playerinstance.onUpdate();
                playermanager$playerinstance.processChunk();
            }
        }
        else
        {
            for (int pendingInstanceIndex = 0; pendingInstanceIndex < this.playerInstancesToUpdate.size(); pendingInstanceIndex++)
            {
                PlayerManager.PlayerInstance playermanager$playerinstance1 = this.playerInstancesToUpdate.get(pendingInstanceIndex);
                playermanager$playerinstance1.onUpdate();
            }
        }

        this.playerInstancesToUpdate.clear();

        if (this.players.isEmpty())
        {
            WorldProvider provider = this.theWorldServer.provider;

            if (!provider.canRespawnHere())
            {
                this.theWorldServer.theChunkProviderServer.unloadAllChunks();
            }
        }
    }

    public boolean hasPlayerInstance(int chunkX, int chunkZ)
    {
        long chunkKey = chunkX + 2147483647L | chunkZ + 2147483647L << 32;
        return this.playerInstances.getValueByKey(chunkKey) != null;
    }

    private PlayerManager.PlayerInstance getPlayerInstance(int chunkX, int chunkZ, boolean createIfAbsent)
    {
        long chunkKey = chunkX + 2147483647L | chunkZ + 2147483647L << 32;
        PlayerManager.PlayerInstance playermanager$playerinstance = this.playerInstances.getValueByKey(chunkKey);

        if (playermanager$playerinstance == null && createIfAbsent)
        {
            playermanager$playerinstance = new PlayerManager.PlayerInstance(chunkX, chunkZ);
            this.playerInstances.add(chunkKey, playermanager$playerinstance);
            this.playerInstanceList.add(playermanager$playerinstance);
        }

        return playermanager$playerinstance;
    }

    public void markBlockForUpdate(BlockPos pos)
    {
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        PlayerManager.PlayerInstance playermanager$playerinstance = this.getPlayerInstance(chunkX, chunkZ, false);

        if (playermanager$playerinstance != null)
        {
            playermanager$playerinstance.flagChunkForUpdate(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
        }
    }

    public void addPlayer(EntityPlayerMP player)
    {
        int playerChunkX = (int)player.posX >> 4;
        int playerChunkZ = (int)player.posZ >> 4;
        player.managedPosX = player.posX;
        player.managedPosZ = player.posZ;

        for (int index = playerChunkX - this.playerViewRadius; index <= playerChunkX + this.playerViewRadius; index++)
        {
            for (int nearbyChunkZ = playerChunkZ - this.playerViewRadius; nearbyChunkZ <= playerChunkZ + this.playerViewRadius; nearbyChunkZ++)
            {
                this.getPlayerInstance(index, nearbyChunkZ, true).addPlayer(player);
            }
        }

        this.players.add(player);
        this.filterChunkLoadQueue(player);
    }

    public void filterChunkLoadQueue(EntityPlayerMP player)
    {
        List<ChunkCoordIntPair> list = Lists.newArrayList(player.loadedChunks);
        int directionIndex = 0;
        int playerViewRadius = this.playerViewRadius;
        int chunkX = (int)player.posX >> 4;
        int chunkZ = (int)player.posZ >> 4;
        int spiralOffsetX = 0;
        int spiralOffsetZ = 0;
        ChunkCoordIntPair chunkCoords = this.getPlayerInstance(chunkX, chunkZ, true).chunkCoords;
        player.loadedChunks.clear();

        if (list.contains(chunkCoords))
        {
            player.loadedChunks.add(chunkCoords);
        }

        for (int index = 1; index <= playerViewRadius * 2; index++)
        {
            for (int legIndex = 0; legIndex < 2; legIndex++)
            {
                int[] ints = this.xzDirectionsConst[directionIndex++ % 4];

                for (int stepIndex = 0; stepIndex < index; stepIndex++)
                {
                    spiralOffsetX += ints[0];
                    spiralOffsetZ += ints[1];
                    chunkCoords = this.getPlayerInstance(chunkX + spiralOffsetX, chunkZ + spiralOffsetZ, true).chunkCoords;

                    if (list.contains(chunkCoords))
                    {
                        player.loadedChunks.add(chunkCoords);
                    }
                }
            }
        }

        directionIndex %= 4;

        for (int finalLegStep = 0; finalLegStep < playerViewRadius * 2; finalLegStep++)
        {
            spiralOffsetX += this.xzDirectionsConst[directionIndex][0];
            spiralOffsetZ += this.xzDirectionsConst[directionIndex][1];
            chunkCoords = this.getPlayerInstance(chunkX + spiralOffsetX, chunkZ + spiralOffsetZ, true).chunkCoords;

            if (list.contains(chunkCoords))
            {
                player.loadedChunks.add(chunkCoords);
            }
        }
    }

    public void removePlayer(EntityPlayerMP player)
    {
        int managedChunkX = (int)player.managedPosX >> 4;
        int managedChunkZ = (int)player.managedPosZ >> 4;

        for (int index = managedChunkX - this.playerViewRadius; index <= managedChunkX + this.playerViewRadius; index++)
        {
            for (int nearbyChunkZ = managedChunkZ - this.playerViewRadius; nearbyChunkZ <= managedChunkZ + this.playerViewRadius; nearbyChunkZ++)
            {
                PlayerManager.PlayerInstance playermanager$playerinstance = this.getPlayerInstance(index, nearbyChunkZ, false);

                if (playermanager$playerinstance != null)
                {
                    playermanager$playerinstance.removePlayer(player);
                }
            }
        }

        this.players.remove(player);
    }

    private boolean overlaps(int x1, int z1, int x2, int z2, int radius)
    {
        int deltaX = x1 - x2;
        int deltaZ = z1 - z2;
        return deltaX < -radius || deltaX > radius ? false : deltaZ >= -radius && deltaZ <= radius;
    }

    public void updateMountedMovingPlayer(EntityPlayerMP player)
    {
        int playerChunkX = (int)player.posX >> 4;
        int playerChunkZ = (int)player.posZ >> 4;
        double managedDeltaX = player.managedPosX - player.posX;
        double managedDeltaZ = player.managedPosZ - player.posZ;
        double managedDistanceSq = managedDeltaX * managedDeltaX + managedDeltaZ * managedDeltaZ;

        if (!(managedDistanceSq < 64.0))
        {
            int managedChunkX = (int)player.managedPosX >> 4;
            int managedChunkZ = (int)player.managedPosZ >> 4;
            int playerViewRadius = this.playerViewRadius;
            int chunkDeltaX = playerChunkX - managedChunkX;
            int chunkDeltaZ = playerChunkZ - managedChunkZ;

            if (chunkDeltaX != 0 || chunkDeltaZ != 0)
            {
                for (int index = playerChunkX - playerViewRadius; index <= playerChunkX + playerViewRadius; index++)
                {
                    for (int nearbyChunkZ = playerChunkZ - playerViewRadius; nearbyChunkZ <= playerChunkZ + playerViewRadius; nearbyChunkZ++)
                    {
                        if (!this.overlaps(index, nearbyChunkZ, managedChunkX, managedChunkZ, playerViewRadius))
                        {
                            this.getPlayerInstance(index, nearbyChunkZ, true).addPlayer(player);
                        }

                        if (!this.overlaps(index - chunkDeltaX, nearbyChunkZ - chunkDeltaZ, playerChunkX, playerChunkZ, playerViewRadius))
                        {
                            PlayerManager.PlayerInstance playermanager$playerinstance = this.getPlayerInstance(index - chunkDeltaX, nearbyChunkZ - chunkDeltaZ, false);

                            if (playermanager$playerinstance != null)
                            {
                                playermanager$playerinstance.removePlayer(player);
                            }
                        }
                    }
                }

                this.filterChunkLoadQueue(player);
                player.managedPosX = player.posX;
                player.managedPosZ = player.posZ;
            }
        }
    }

    public boolean isPlayerWatchingChunk(EntityPlayerMP player, int chunkX, int chunkZ)
    {
        PlayerManager.PlayerInstance playermanager$playerinstance = this.getPlayerInstance(chunkX, chunkZ, false);
        return playermanager$playerinstance != null
               && playermanager$playerinstance.playersWatchingChunk.contains(player)
               && !player.loadedChunks.contains(playermanager$playerinstance.chunkCoords);
    }

    public void setPlayerViewRadius(int radius)
    {
        radius = MathHelper.clamp_int(radius, 3, 32);

        if (radius != this.playerViewRadius)
        {
            int radiusChange = radius - this.playerViewRadius;

            for (EntityPlayerMP entityPlayerMP : Lists.newArrayList(this.players))
            {
                int playerChunkX = (int)entityPlayerMP.posX >> 4;
                int playerChunkZ = (int)entityPlayerMP.posZ >> 4;

                if (radiusChange > 0)
                {
                    for (int index = playerChunkX - radius; index <= playerChunkX + radius; index++)
                    {
                        for (int nearbyChunkZ = playerChunkZ - radius; nearbyChunkZ <= playerChunkZ + radius; nearbyChunkZ++)
                        {
                            PlayerManager.PlayerInstance playermanager$playerinstance = this.getPlayerInstance(index, nearbyChunkZ, true);

                            if (!playermanager$playerinstance.playersWatchingChunk.contains(entityPlayerMP))
                            {
                                playermanager$playerinstance.addPlayer(entityPlayerMP);
                            }
                        }
                    }
                }
                else
                {
                    for (int oldRangeChunkX = playerChunkX - this.playerViewRadius; oldRangeChunkX <= playerChunkX + this.playerViewRadius; oldRangeChunkX++)
                    {
                        for (int oldRangeChunkZ = playerChunkZ - this.playerViewRadius; oldRangeChunkZ <= playerChunkZ + this.playerViewRadius; oldRangeChunkZ++)
                        {
                            if (!this.overlaps(oldRangeChunkX, oldRangeChunkZ, playerChunkX, playerChunkZ, radius))
                            {
                                this.getPlayerInstance(oldRangeChunkX, oldRangeChunkZ, true).removePlayer(entityPlayerMP);
                            }
                        }
                    }
                }
            }

            this.playerViewRadius = radius;
        }
    }

    public static int getFurthestViewableBlock(int distance)
    {
        return distance * 16 - 16;
    }

    class PlayerInstance
    {
        private final List<EntityPlayerMP> playersWatchingChunk = Lists.newArrayList();
        private final ChunkCoordIntPair chunkCoords;
        private short[] locationOfBlockChange = new short[64];
        private int numBlocksToUpdate;
        private int flagsYAreasToUpdate;
        private long previousWorldTime;

        public PlayerInstance(int chunkX, int chunkZ)
        {
            this.chunkCoords = new ChunkCoordIntPair(chunkX, chunkZ);
            PlayerManager.this.getWorldServer().theChunkProviderServer.loadChunk(chunkX, chunkZ);
        }

        public void addPlayer(EntityPlayerMP player)
        {
            if (this.playersWatchingChunk.contains(player))
            {
                PlayerManager.pmLogger
                .debug("Failed to add player. {} already is in chunk {}, {}", player, this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos);
            }
            else
            {
                if (this.playersWatchingChunk.isEmpty())
                {
                    this.previousWorldTime = PlayerManager.this.theWorldServer.getTotalWorldTime();
                }

                this.playersWatchingChunk.add(player);
                player.loadedChunks.add(this.chunkCoords);
            }
        }

        public void removePlayer(EntityPlayerMP player)
        {
            if (this.playersWatchingChunk.contains(player))
            {
                Chunk chunk = PlayerManager.this.theWorldServer.getChunkFromChunkCoords(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos);

                if (chunk.isPopulated())
                {
                    player.playerNetServerHandler.sendPacket(new S21PacketChunkData(chunk, true, 0));
                }

                this.playersWatchingChunk.remove(player);
                player.loadedChunks.remove(this.chunkCoords);

                if (this.playersWatchingChunk.isEmpty())
                {
                    long chunkKey = this.chunkCoords.chunkXPos + 2147483647L | this.chunkCoords.chunkZPos + 2147483647L << 32;
                    this.increaseInhabitedTime(chunk);
                    PlayerManager.this.playerInstances.remove(chunkKey);
                    PlayerManager.this.playerInstanceList.remove(this);

                    if (this.numBlocksToUpdate > 0)
                    {
                        PlayerManager.this.playerInstancesToUpdate.remove(this);
                    }

                    PlayerManager.this.getWorldServer().theChunkProviderServer.dropChunk(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos);
                }
            }
        }

        public void processChunk()
        {
            this.increaseInhabitedTime(PlayerManager.this.theWorldServer.getChunkFromChunkCoords(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos));
        }

        private void increaseInhabitedTime(Chunk theChunk)
        {
            theChunk.setInhabitedTime(theChunk.getInhabitedTime() + PlayerManager.this.theWorldServer.getTotalWorldTime() - this.previousWorldTime);
            this.previousWorldTime = PlayerManager.this.theWorldServer.getTotalWorldTime();
        }

        public void flagChunkForUpdate(int x, int y, int z)
        {
            if (this.numBlocksToUpdate == 0)
            {
                PlayerManager.this.playerInstancesToUpdate.add(this);
            }

            this.flagsYAreasToUpdate |= 1 << (y >> 4);

            if (this.numBlocksToUpdate < 64)
            {
                short packedLocation = (short)(x << 12 | z << 8 | y);

                for (int index = 0; index < this.numBlocksToUpdate; index++)
                {
                    if (this.locationOfBlockChange[index] == packedLocation)
                    {
                        return;
                    }
                }

                this.locationOfBlockChange[this.numBlocksToUpdate++] = packedLocation;
            }
        }

        public void sendToAllPlayersWatchingChunk(Packet thePacket)
        {
            for (int index = 0; index < this.playersWatchingChunk.size(); index++)
            {
                EntityPlayerMP entityPlayerMP = this.playersWatchingChunk.get(index);

                if (!entityPlayerMP.loadedChunks.contains(this.chunkCoords))
                {
                    entityPlayerMP.playerNetServerHandler.sendPacket(thePacket);
                }
            }
        }

        public void onUpdate()
        {
            if (this.numBlocksToUpdate != 0)
            {
                if (this.numBlocksToUpdate == 1)
                {
                    int x = (this.locationOfBlockChange[0] >> 12 & 15) + this.chunkCoords.chunkXPos * 16;
                    int y = this.locationOfBlockChange[0] & 255;
                    int z = (this.locationOfBlockChange[0] >> 8 & 15) + this.chunkCoords.chunkZPos * 16;
                    BlockPos blockPos = new BlockPos(x, y, z);
                    this.sendToAllPlayersWatchingChunk(new S23PacketBlockChange(PlayerManager.this.theWorldServer, blockPos));

                    if (PlayerManager.this.theWorldServer.getBlockState(blockPos).getBlock().hasTileEntity())
                    {
                        this.sendTileToAllPlayersWatchingChunk(PlayerManager.this.theWorldServer.getTileEntity(blockPos));
                    }
                }
                else if (this.numBlocksToUpdate == 64)
                {
                    int minX = this.chunkCoords.chunkXPos * 16;
                    int minZ = this.chunkCoords.chunkZPos * 16;
                    this.sendToAllPlayersWatchingChunk(
                        new S21PacketChunkData(
                            PlayerManager.this.theWorldServer.getChunkFromChunkCoords(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos),
                            false,
                            this.flagsYAreasToUpdate
                        )
                    );

                    for (int index = 0; index < 16; index++)
                    {
                        if ((this.flagsYAreasToUpdate & 1 << index) != 0)
                        {
                            int minY = index << 4;
                            List<TileEntity> tileEntitiesIn = PlayerManager.this.theWorldServer.getTileEntitiesIn(minX, minY, minZ, minX + 16, minY + 16, minZ + 16);

                            for (int tileEntityIndex = 0; tileEntityIndex < tileEntitiesIn.size(); tileEntityIndex++)
                            {
                                this.sendTileToAllPlayersWatchingChunk(tileEntitiesIn.get(tileEntityIndex));
                            }
                        }
                    }
                }
                else
                {
                    this.sendToAllPlayersWatchingChunk(
                        new S22PacketMultiBlockChange(
                            this.numBlocksToUpdate,
                            this.locationOfBlockChange,
                            PlayerManager.this.theWorldServer.getChunkFromChunkCoords(this.chunkCoords.chunkXPos, this.chunkCoords.chunkZPos)
                        )
                    );

                    for (int changeIndex = 0; changeIndex < this.numBlocksToUpdate; changeIndex++)
                    {
                        int blockX = (this.locationOfBlockChange[changeIndex] >> 12 & 15) + this.chunkCoords.chunkXPos * 16;
                        int blockY = this.locationOfBlockChange[changeIndex] & 255;
                        int blockZ = (this.locationOfBlockChange[changeIndex] >> 8 & 15) + this.chunkCoords.chunkZPos * 16;
                        BlockPos changedPos = new BlockPos(blockX, blockY, blockZ);

                        if (PlayerManager.this.theWorldServer.getBlockState(changedPos).getBlock().hasTileEntity())
                        {
                            this.sendTileToAllPlayersWatchingChunk(PlayerManager.this.theWorldServer.getTileEntity(changedPos));
                        }
                    }
                }

                this.numBlocksToUpdate = 0;
                this.flagsYAreasToUpdate = 0;
            }
        }

        private void sendTileToAllPlayersWatchingChunk(TileEntity theTileEntity)
        {
            if (theTileEntity != null)
            {
                Packet descriptionPacket = theTileEntity.getDescriptionPacket();

                if (descriptionPacket != null)
                {
                    this.sendToAllPlayersWatchingChunk(descriptionPacket);
                }
            }
        }
    }
}
