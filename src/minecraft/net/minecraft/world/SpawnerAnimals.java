package net.minecraft.world;

import com.google.common.collect.Sets;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.WeightedRandom;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

public final class SpawnerAnimals
{
    private static final int MOB_COUNT_DIV = (int)Math.pow(17.0, 2.0);
    private final Set<ChunkCoordIntPair> eligibleChunksForSpawning = Sets.newHashSet();

    public int findChunksForSpawning(WorldServer worldServerIn, boolean spawnHostileMobs, boolean spawnPeacefulMobs, boolean spawnOnSetTickRate)
    {
        if (!spawnHostileMobs && !spawnPeacefulMobs)
        {
            return 0;
        }

        this.eligibleChunksForSpawning.clear();
        int chunkCount = 0;

        for (EntityPlayer entityPlayer : worldServerIn.playerEntities)
        {
            if (!entityPlayer.isSpectator())
            {
                int playerChunkX = MathHelper.floor_double(entityPlayer.posX / 16.0);
                int playerChunkZ = MathHelper.floor_double(entityPlayer.posZ / 16.0);
                int chunkRadius = 8;

                for (int index = -chunkRadius; index <= chunkRadius; index++)
                {
                    for (int chunkOffsetZ = -chunkRadius; chunkOffsetZ <= chunkRadius; chunkOffsetZ++)
                    {
                        boolean isEdgeChunk = index == -chunkRadius || index == chunkRadius || chunkOffsetZ == -chunkRadius || chunkOffsetZ == chunkRadius;
                        ChunkCoordIntPair chunkCoordIntPair = new ChunkCoordIntPair(index + playerChunkX, chunkOffsetZ + playerChunkZ);

                        if (!this.eligibleChunksForSpawning.contains(chunkCoordIntPair))
                        {
                            chunkCount++;

                            if (!isEdgeChunk && worldServerIn.getWorldBorder().contains(chunkCoordIntPair))
                            {
                                this.eligibleChunksForSpawning.add(chunkCoordIntPair);
                            }
                        }
                    }
                }
            }
        }

        int totalSpawned = 0;
        BlockPos spawnPoint = worldServerIn.getSpawnPoint();

        for (EnumCreatureType creatureType : EnumCreatureType.values())
        {
            if ((!creatureType.getPeacefulCreature() || spawnPeacefulMobs)
                    && (creatureType.getPeacefulCreature() || spawnHostileMobs)
                    && (!creatureType.getAnimal() || spawnOnSetTickRate))
            {
                int existingCount = worldServerIn.countEntities(creatureType.getCreatureClass());
                int maxCount = creatureType.getMaxNumberOfCreature() * chunkCount / MOB_COUNT_DIV;

                if (existingCount <= maxCount)
                {
                    label129:

                    for (ChunkCoordIntPair eligibleChunk : this.eligibleChunksForSpawning)
                    {
                        BlockPos randomChunkPosition = getRandomChunkPosition(worldServerIn, eligibleChunk.chunkXPos, eligibleChunk.chunkZPos);
                        int x = randomChunkPosition.getX();
                        int y = randomChunkPosition.getY();
                        int z = randomChunkPosition.getZ();
                        Block block = worldServerIn.getBlockState(randomChunkPosition).getBlock();

                        if (!block.isNormalCube())
                        {
                            int groupSpawnCount = 0;

                            for (int groupAttempt = 0; groupAttempt < 3; groupAttempt++)
                            {
                                int spawnX = x;
                                int spawnY = y;
                                int spawnZ = z;
                                int spreadRange = 6;
                                BiomeGenBase.SpawnListEntry biomegenbase$spawnlistentry = null;
                                IEntityLivingData entityLivingData = null;

                                for (int spawnAttempt = 0; spawnAttempt < 4; spawnAttempt++)
                                {
                                    spawnX += worldServerIn.rand.nextInt(spreadRange) - worldServerIn.rand.nextInt(spreadRange);
                                    spawnY += worldServerIn.rand.nextInt(1) - worldServerIn.rand.nextInt(1);
                                    spawnZ += worldServerIn.rand.nextInt(spreadRange) - worldServerIn.rand.nextInt(spreadRange);
                                    BlockPos blockPos = new BlockPos(spawnX, spawnY, spawnZ);
                                    float entityX = spawnX + 0.5F;
                                    float entityZ = spawnZ + 0.5F;

                                    if (!worldServerIn.isAnyPlayerWithinRangeAt(entityX, spawnY, entityZ, 24.0) && !(spawnPoint.distanceSq(entityX, spawnY, entityZ) < 576.0))
                                    {
                                        if (biomegenbase$spawnlistentry == null)
                                        {
                                            biomegenbase$spawnlistentry = worldServerIn.getSpawnListEntryForTypeAt(creatureType, blockPos);

                                            if (biomegenbase$spawnlistentry == null)
                                            {
                                                break;
                                            }
                                        }

                                        if (worldServerIn.canCreatureTypeSpawnHere(creatureType, biomegenbase$spawnlistentry, blockPos)
                                                && canCreatureTypeSpawnAtLocation(EntitySpawnPlacementRegistry.getPlacementForEntity(biomegenbase$spawnlistentry.entityClass), worldServerIn, blockPos)
                                           )
                                        {
                                            EntityLiving entityLiving;

                                            try
                                            {
                                                entityLiving = biomegenbase$spawnlistentry.entityClass.getConstructor(World.class).newInstance(worldServerIn);
                                            }
                                            catch (Exception exception)
                                            {
                                                exception.printStackTrace();
                                                return totalSpawned;
                                            }

                                            entityLiving.setLocationAndAngles(entityX, spawnY, entityZ, worldServerIn.rand.nextFloat() * 360.0F, 0.0F);

                                            if (entityLiving.getCanSpawnHere() && entityLiving.isNotColliding())
                                            {
                                                entityLivingData = entityLiving.onInitialSpawn(worldServerIn.getDifficultyForLocation(new BlockPos(entityLiving)), entityLivingData);

                                                if (entityLiving.isNotColliding())
                                                {
                                                    groupSpawnCount++;
                                                    worldServerIn.spawnEntityInWorld(entityLiving);
                                                }

                                                if (groupSpawnCount >= entityLiving.getMaxSpawnedInChunk())
                                                {
                                                    continue label129;
                                                }
                                            }

                                            totalSpawned += groupSpawnCount;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return totalSpawned;
    }

    protected static BlockPos getRandomChunkPosition(World worldIn, int x, int z)
    {
        Chunk chunk = worldIn.getChunkFromChunkCoords(x, z);
        int blockX = x * 16 + worldIn.rand.nextInt(16);
        int blockZ = z * 16 + worldIn.rand.nextInt(16);
        int heightLimit = MathHelper.roundUp(chunk.getHeight(new BlockPos(blockX, 0, blockZ)) + 1, 16);
        int y = worldIn.rand.nextInt(heightLimit > 0 ? heightLimit : chunk.getTopFilledSegment() + 16 - 1);
        return new BlockPos(blockX, y, blockZ);
    }

    public static boolean canCreatureTypeSpawnAtLocation(EntityLiving.SpawnPlacementType spawnPlacementTypeIn, World worldIn, BlockPos pos)
    {
        if (!worldIn.getWorldBorder().contains(pos))
        {
            return false;
        }

        Block block = worldIn.getBlockState(pos).getBlock();

        if (spawnPlacementTypeIn == EntityLiving.SpawnPlacementType.IN_WATER)
        {
            return block.getMaterial().isLiquid()
                   && worldIn.getBlockState(pos.down()).getBlock().getMaterial().isLiquid()
                   && !worldIn.getBlockState(pos.up()).getBlock().isNormalCube();
        }

        BlockPos blockPos = pos.down();

        if (!World.doesBlockHaveSolidTopSurface(worldIn, blockPos))
        {
            return false;
        }

        Block blockBelow = worldIn.getBlockState(blockPos).getBlock();
        boolean isValidFloor = blockBelow != Blocks.bedrock && blockBelow != Blocks.barrier;
        return isValidFloor
               && !block.isNormalCube()
               && !block.getMaterial().isLiquid()
               && !worldIn.getBlockState(pos.up()).getBlock().isNormalCube();
    }

    public static void performWorldGenSpawning(World worldIn, BiomeGenBase biomeIn, int centerX, int centerZ, int diameterX, int diameterZ, Random randomIn)
    {
        List<BiomeGenBase.SpawnListEntry> spawnableList = biomeIn.getSpawnableList(EnumCreatureType.CREATURE);

        if (!spawnableList.isEmpty())
        {
            while (randomIn.nextFloat() < biomeIn.getSpawningChance())
            {
                BiomeGenBase.SpawnListEntry biomegenbase$spawnlistentry = WeightedRandom.getRandomItem(worldIn.rand, spawnableList);
                int groupSize = biomegenbase$spawnlistentry.minGroupCount
                        + randomIn.nextInt(1 + biomegenbase$spawnlistentry.maxGroupCount - biomegenbase$spawnlistentry.minGroupCount);
                IEntityLivingData entityLivingData = null;
                int x = centerX + randomIn.nextInt(diameterX);
                int z = centerZ + randomIn.nextInt(diameterZ);
                int startX = x;
                int startZ = z;

                for (int index = 0; index < groupSize; index++)
                {
                    boolean hasSpawned = false;

                    for (int attempt = 0; !hasSpawned && attempt < 4; attempt++)
                    {
                        BlockPos topSolidOrLiquidBlock = worldIn.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));

                        if (canCreatureTypeSpawnAtLocation(EntityLiving.SpawnPlacementType.ON_GROUND, worldIn, topSolidOrLiquidBlock))
                        {
                            EntityLiving entityLiving;

                            try
                            {
                                entityLiving = biomegenbase$spawnlistentry.entityClass.getConstructor(World.class).newInstance(worldIn);
                            }
                            catch (Exception exception)
                            {
                                exception.printStackTrace();
                                continue;
                            }

                            entityLiving.setLocationAndAngles(x + 0.5F, topSolidOrLiquidBlock.getY(), z + 0.5F, randomIn.nextFloat() * 360.0F, 0.0F);
                            worldIn.spawnEntityInWorld(entityLiving);
                            entityLivingData = entityLiving.onInitialSpawn(worldIn.getDifficultyForLocation(new BlockPos(entityLiving)), entityLivingData);
                            hasSpawned = true;
                        }

                        x += randomIn.nextInt(5) - randomIn.nextInt(5);

                        for (z += randomIn.nextInt(5) - randomIn.nextInt(5);
                                x < centerX || x >= centerX + diameterX || z < centerZ || z >= centerZ + diameterX;
                                z = startZ + randomIn.nextInt(5) - randomIn.nextInt(5)
                            )
                        {
                            x = startX + randomIn.nextInt(5) - randomIn.nextInt(5);
                        }
                    }
                }
            }
        }
    }
}
