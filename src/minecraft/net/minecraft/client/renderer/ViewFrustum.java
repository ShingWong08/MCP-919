package net.minecraft.client.renderer;

import net.minecraft.client.renderer.chunk.IRenderChunkFactory;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class ViewFrustum
{
    protected final RenderGlobal renderGlobal;
    protected final World world;
    protected int countChunksY;
    protected int countChunksX;
    protected int countChunksZ;
    public RenderChunk[] renderChunks;

    public ViewFrustum(World worldIn, int renderDistanceChunks, RenderGlobal renderGlobalIn, IRenderChunkFactory renderChunkFactory)
    {
        this.renderGlobal = renderGlobalIn;
        this.world = worldIn;
        this.setCountChunksXYZ(renderDistanceChunks);
        this.createRenderChunks(renderChunkFactory);
    }

    protected void createRenderChunks(IRenderChunkFactory renderChunkFactory)
    {
        int chunkCount = this.countChunksX * this.countChunksY * this.countChunksZ;
        this.renderChunks = new RenderChunk[chunkCount];
        int nextChunkIndex = 0;

        for (int index = 0; index < this.countChunksX; index++)
        {
            for (int chunkY = 0; chunkY < this.countChunksY; chunkY++)
            {
                for (int chunkZ = 0; chunkZ < this.countChunksZ; chunkZ++)
                {
                    int arrayIndex = (chunkZ * this.countChunksY + chunkY) * this.countChunksX + index;
                    BlockPos blockPos = new BlockPos(index * 16, chunkY * 16, chunkZ * 16);
                    this.renderChunks[arrayIndex] = renderChunkFactory.makeRenderChunk(this.world, this.renderGlobal, blockPos, nextChunkIndex++);
                }
            }
        }
    }

    public void deleteGlResources()
    {
        for (RenderChunk renderChunk : this.renderChunks)
        {
            renderChunk.deleteGlResources();
        }
    }

    protected void setCountChunksXYZ(int renderDistanceChunks)
    {
        int countChunksX = renderDistanceChunks * 2 + 1;
        this.countChunksX = countChunksX;
        this.countChunksY = 16;
        this.countChunksZ = countChunksX;
    }

    public void updateChunkPositions(double viewEntityX, double viewEntityZ)
    {
        int originX = MathHelper.floor_double(viewEntityX) - 8;
        int originZ = MathHelper.floor_double(viewEntityZ) - 8;
        int areaSize = this.countChunksX * 16;

        for (int index = 0; index < this.countChunksX; index++)
        {
            int baseCoordinate = this.getBaseCoordinate(originX, areaSize, index);

            for (int chunkZ = 0; chunkZ < this.countChunksZ; chunkZ++)
            {
                int baseCoordinateZ = this.getBaseCoordinate(originZ, areaSize, chunkZ);

                for (int chunkY = 0; chunkY < this.countChunksY; chunkY++)
                {
                    int y = chunkY * 16;
                    RenderChunk renderChunk = this.renderChunks[(chunkZ * this.countChunksY + chunkY) * this.countChunksX + index];
                    BlockPos blockPos = new BlockPos(baseCoordinate, y, baseCoordinateZ);

                    if (!blockPos.equals(renderChunk.getPosition()))
                    {
                        renderChunk.setPosition(blockPos);
                    }
                }
            }
        }
    }

    private int getBaseCoordinate(int viewPos, int areaSize, int slotIndex)
    {
        int slotPos = slotIndex * 16;
        int relativePos = slotPos - viewPos + areaSize / 2;

        if (relativePos < 0)
        {
            relativePos -= areaSize - 1;
        }

        return slotPos - relativePos / areaSize * areaSize;
    }

    public void markBlocksForUpdate(int fromX, int fromY, int fromZ, int toX, int toY, int toZ)
    {
        int minChunkX = MathHelper.bucketInt(fromX, 16);
        int minChunkY = MathHelper.bucketInt(fromY, 16);
        int minChunkZ = MathHelper.bucketInt(fromZ, 16);
        int maxChunkX = MathHelper.bucketInt(toX, 16);
        int maxChunkY = MathHelper.bucketInt(toY, 16);
        int maxChunkZ = MathHelper.bucketInt(toZ, 16);

        for (int index = minChunkX; index <= maxChunkX; index++)
        {
            int wrappedX = index % this.countChunksX;

            if (wrappedX < 0)
            {
                wrappedX += this.countChunksX;
            }

            for (int chunkY = minChunkY; chunkY <= maxChunkY; chunkY++)
            {
                int wrappedY = chunkY % this.countChunksY;

                if (wrappedY < 0)
                {
                    wrappedY += this.countChunksY;
                }

                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++)
                {
                    int wrappedZ = chunkZ % this.countChunksZ;

                    if (wrappedZ < 0)
                    {
                        wrappedZ += this.countChunksZ;
                    }

                    int arrayIndex = (wrappedZ * this.countChunksY + wrappedY) * this.countChunksX + wrappedX;
                    RenderChunk renderChunk = this.renderChunks[arrayIndex];
                    renderChunk.setNeedsUpdate(true);
                }
            }
        }
    }

    protected RenderChunk getRenderChunk(BlockPos pos)
    {
        int chunkX = MathHelper.bucketInt(pos.getX(), 16);
        int chunkY = MathHelper.bucketInt(pos.getY(), 16);
        int chunkZ = MathHelper.bucketInt(pos.getZ(), 16);

        if (chunkY >= 0 && chunkY < this.countChunksY)
        {
            chunkX %= this.countChunksX;

            if (chunkX < 0)
            {
                chunkX += this.countChunksX;
            }

            chunkZ %= this.countChunksZ;

            if (chunkZ < 0)
            {
                chunkZ += this.countChunksZ;
            }

            int arrayIndex = (chunkZ * this.countChunksY + chunkY) * this.countChunksX + chunkX;
            return this.renderChunks[arrayIndex];
        }
        else
        {
            return null;
        }
    }
}
