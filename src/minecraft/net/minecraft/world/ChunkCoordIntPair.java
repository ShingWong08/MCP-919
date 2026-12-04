package net.minecraft.world;

import net.minecraft.util.BlockPos;

public class ChunkCoordIntPair
{
    public final int chunkXPos;
    public final int chunkZPos;

    public ChunkCoordIntPair(int x, int z)
    {
        this.chunkXPos = x;
        this.chunkZPos = z;
    }

    public static long chunkXZ2Int(int x, int z)
    {
        return x & 4294967295L | (z & 4294967295L) << 32;
    }

    @Override
    public int hashCode()
    {
        int hashX = 1664525 * this.chunkXPos + 1013904223;
        int hashZ = 1664525 * (this.chunkZPos ^ -559038737) + 1013904223;
        return hashX ^ hashZ;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }

        if (!(p_equals_1_ instanceof ChunkCoordIntPair))
        {
            return false;
        }

        ChunkCoordIntPair chunkCoordIntPair = (ChunkCoordIntPair)p_equals_1_;
        return this.chunkXPos == chunkCoordIntPair.chunkXPos && this.chunkZPos == chunkCoordIntPair.chunkZPos;
    }

    public int getCenterXPos()
    {
        return (this.chunkXPos << 4) + 8;
    }

    public int getCenterZPosition()
    {
        return (this.chunkZPos << 4) + 8;
    }

    public int getXStart()
    {
        return this.chunkXPos << 4;
    }

    public int getZStart()
    {
        return this.chunkZPos << 4;
    }

    public int getXEnd()
    {
        return (this.chunkXPos << 4) + 15;
    }

    public int getZEnd()
    {
        return (this.chunkZPos << 4) + 15;
    }

    public BlockPos getBlock(int x, int y, int z)
    {
        return new BlockPos((this.chunkXPos << 4) + x, y, (this.chunkZPos << 4) + z);
    }

    public BlockPos getCenterBlock(int y)
    {
        return new BlockPos(this.getCenterXPos(), y, this.getCenterZPosition());
    }

    @Override
    public String toString()
    {
        return "[" + this.chunkXPos + ", " + this.chunkZPos + "]";
    }
}
