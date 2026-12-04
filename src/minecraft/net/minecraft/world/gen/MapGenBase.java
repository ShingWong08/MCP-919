package net.minecraft.world.gen;

import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;

public class MapGenBase
{
    protected int range = 8;
    protected Random rand = new Random();
    protected World worldObj;

    public void generate(IChunkProvider chunkProviderIn, World worldIn, int x, int z, ChunkPrimer chunkPrimerIn)
    {
        int range = this.range;
        this.worldObj = worldIn;
        this.rand.setSeed(worldIn.getSeed());
        long xSeedFactor = this.rand.nextLong();
        long zSeedFactor = this.rand.nextLong();

        for (int index = x - range; index <= x + range; index++)
        {
            for (int neighborChunkZ = z - range; neighborChunkZ <= z + range; neighborChunkZ++)
            {
                long xSeedPart = index * xSeedFactor;
                long zSeedPart = neighborChunkZ * zSeedFactor;
                this.rand.setSeed(xSeedPart ^ zSeedPart ^ worldIn.getSeed());
                this.recursiveGenerate(worldIn, index, neighborChunkZ, x, z, chunkPrimerIn);
            }
        }
    }

    protected void recursiveGenerate(World worldIn, int chunkX, int chunkZ, int originalX, int originalZ, ChunkPrimer chunkPrimerIn)
    {
    }
}
