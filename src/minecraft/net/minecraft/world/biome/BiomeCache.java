package net.minecraft.world.biome;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.LongHashMap;

public class BiomeCache
{
    private final WorldChunkManager chunkManager;
    private long lastCleanupTime;
    private LongHashMap<BiomeCache.Block> cacheMap = new LongHashMap<>();
    private List<BiomeCache.Block> cache = Lists.newArrayList();

    public BiomeCache(WorldChunkManager chunkManagerIn)
    {
        this.chunkManager = chunkManagerIn;
    }

    public BiomeCache.Block getBiomeCacheBlock(int x, int z)
    {
        x >>= 4;
        z >>= 4;
        long chunkKey = x & 4294967295L | (z & 4294967295L) << 32;
        BiomeCache.Block biomecache$block = this.cacheMap.getValueByKey(chunkKey);

        if (biomecache$block == null)
        {
            biomecache$block = new BiomeCache.Block(x, z);
            this.cacheMap.add(chunkKey, biomecache$block);
            this.cache.add(biomecache$block);
        }

        biomecache$block.lastAccessTime = MinecraftServer.getCurrentTimeMillis();
        return biomecache$block;
    }

    public BiomeGenBase getBiome(int x, int z, BiomeGenBase defaultValue)
    {
        BiomeGenBase biomeGenAt = this.getBiomeCacheBlock(x, z).getBiomeGenAt(x, z);
        return biomeGenAt == null ? defaultValue : biomeGenAt;
    }

    public void cleanupCache()
    {
        long currentTimeMillis = MinecraftServer.getCurrentTimeMillis();
        long timeSinceCleanup = currentTimeMillis - this.lastCleanupTime;

        if (timeSinceCleanup > 7500L || timeSinceCleanup < 0L)
        {
            this.lastCleanupTime = currentTimeMillis;

            for (int index = 0; index < this.cache.size(); index++)
            {
                BiomeCache.Block biomecache$block = this.cache.get(index);
                long timeSinceAccess = currentTimeMillis - biomecache$block.lastAccessTime;

                if (timeSinceAccess > 30000L || timeSinceAccess < 0L)
                {
                    this.cache.remove(index--);
                    long chunkKey = biomecache$block.xPosition & 4294967295L | (biomecache$block.zPosition & 4294967295L) << 32;
                    this.cacheMap.remove(chunkKey);
                }
            }
        }
    }

    public BiomeGenBase[] getCachedBiomes(int x, int z)
    {
        return this.getBiomeCacheBlock(x, z).biomes;
    }

    public class Block
    {
        public float[] rainfallValues = new float[256];
        public BiomeGenBase[] biomes = new BiomeGenBase[256];
        public int xPosition;
        public int zPosition;
        public long lastAccessTime;

        public Block(int x, int z)
        {
            this.xPosition = x;
            this.zPosition = z;
            BiomeCache.this.chunkManager.getRainfall(this.rainfallValues, x << 4, z << 4, 16, 16);
            BiomeCache.this.chunkManager.getBiomeGenAt(this.biomes, x << 4, z << 4, 16, 16, false);
        }

        public BiomeGenBase getBiomeGenAt(int x, int z)
        {
            return this.biomes[x & 15 | (z & 15) << 4];
        }
    }
}
