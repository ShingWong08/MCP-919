package net.minecraft.client.renderer.chunk;

import com.google.common.collect.Lists;
import com.google.common.collect.Queues;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListenableFutureTask;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ThreadFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RegionRenderCacheBuilder;
import net.minecraft.client.renderer.VertexBufferUploader;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.WorldVertexBufferUploader;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.EnumWorldBlockLayer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;

public class ChunkRenderDispatcher
{
    private static final Logger logger = LogManager.getLogger();
    private static final ThreadFactory threadFactory = new ThreadFactoryBuilder().setNameFormat("Chunk Batcher %d").setDaemon(true).build();
    private final List<ChunkRenderWorker> listThreadedWorkers = Lists.newArrayList();
    private final BlockingQueue<ChunkCompileTaskGenerator> queueChunkUpdates = Queues.newArrayBlockingQueue(100);
    private final BlockingQueue<RegionRenderCacheBuilder> queueFreeRenderBuilders = Queues.newArrayBlockingQueue(5);
    private final WorldVertexBufferUploader worldVertexUploader = new WorldVertexBufferUploader();
    private final VertexBufferUploader vertexUploader = new VertexBufferUploader();
    private final Queue<ListenableFutureTask<?>> queueChunkUploads = Queues.newArrayDeque();
    private final ChunkRenderWorker renderWorker;

    public ChunkRenderDispatcher()
    {
        for (int index = 0; index < 2; index++)
        {
            ChunkRenderWorker chunkRenderWorker = new ChunkRenderWorker(this);
            Thread thread = threadFactory.newThread(chunkRenderWorker);
            thread.start();
            this.listThreadedWorkers.add(chunkRenderWorker);
        }

        for (int builderIndex = 0; builderIndex < 5; builderIndex++)
        {
            this.queueFreeRenderBuilders.add(new RegionRenderCacheBuilder());
        }

        this.renderWorker = new ChunkRenderWorker(this, new RegionRenderCacheBuilder());
    }

    public String getDebugInfo()
    {
        return String.format("pC: %03d, pU: %1d, aB: %1d", this.queueChunkUpdates.size(), this.queueChunkUploads.size(), this.queueFreeRenderBuilders.size());
    }

    public boolean runChunkUploads(long finishTimeNano)
    {
        boolean hasUploaded = false;
        long remainingNanos;

        do
        {
            boolean uploadedThisPass = false;

            synchronized (this.queueChunkUploads)
            {
                if (!this.queueChunkUploads.isEmpty())
                {
                    this.queueChunkUploads.poll().run();
                    uploadedThisPass = true;
                    hasUploaded = true;
                }
            }

            if (finishTimeNano == 0L || !uploadedThisPass)
            {
                break;
            }

            remainingNanos = finishTimeNano - System.nanoTime();
        }
        while (remainingNanos >= 0L);

        return hasUploaded;
    }

    public boolean updateChunkLater(RenderChunk chunkRenderer)
    {
        chunkRenderer.getLockCompileTask().lock();

        try
        {
            final ChunkCompileTaskGenerator chunkCompileTaskGenerator = chunkRenderer.makeCompileTaskChunk();
            chunkCompileTaskGenerator.addFinishRunnable(new Runnable()
            {
                @Override
                public void run()
                {
                    ChunkRenderDispatcher.this.queueChunkUpdates.remove(chunkCompileTaskGenerator);
                }
            });
            boolean wasQueued = this.queueChunkUpdates.offer(chunkCompileTaskGenerator);

            if (!wasQueued)
            {
                chunkCompileTaskGenerator.finish();
            }

            return wasQueued;
        }
        finally
        {
            chunkRenderer.getLockCompileTask().unlock();
        }
    }

    public boolean updateChunkNow(RenderChunk chunkRenderer)
    {
        chunkRenderer.getLockCompileTask().lock();

        try
        {
            ChunkCompileTaskGenerator chunkCompileTaskGenerator = chunkRenderer.makeCompileTaskChunk();

            try
            {
                this.renderWorker.processTask(chunkCompileTaskGenerator);
            }
            catch (InterruptedException interruptedException)
            {
            }

            return true;
        }
        finally
        {
            chunkRenderer.getLockCompileTask().unlock();
        }
    }

    public void stopChunkUpdates()
    {
        this.clearChunkUpdates();

        while (this.runChunkUploads(0L))
        {
        }

        List<RegionRenderCacheBuilder> list = Lists.newArrayList();

        while (list.size() != 5)
        {
            try
            {
                list.add(this.allocateRenderBuilder());
            }
            catch (InterruptedException interruptedException)
            {
            }
        }

        this.queueFreeRenderBuilders.addAll(list);
    }

    public void freeRenderBuilder(RegionRenderCacheBuilder regionRenderCacheBuilder)
    {
        this.queueFreeRenderBuilders.add(regionRenderCacheBuilder);
    }

    public RegionRenderCacheBuilder allocateRenderBuilder() throws InterruptedException
    {
        return this.queueFreeRenderBuilders.take();
    }

    public ChunkCompileTaskGenerator getNextChunkUpdate() throws InterruptedException
    {
        return this.queueChunkUpdates.take();
    }

    public boolean updateTransparencyLater(RenderChunk chunkRenderer)
    {
        chunkRenderer.getLockCompileTask().lock();

        try
        {
            final ChunkCompileTaskGenerator chunkCompileTaskGenerator = chunkRenderer.makeCompileTaskTransparency();

            if (chunkCompileTaskGenerator != null)
            {
                chunkCompileTaskGenerator.addFinishRunnable(new Runnable()
                {
                    @Override
                    public void run()
                    {
                        ChunkRenderDispatcher.this.queueChunkUpdates.remove(chunkCompileTaskGenerator);
                    }
                });
                return this.queueChunkUpdates.offer(chunkCompileTaskGenerator);
            }
            else
            {
                return true;
            }
        }
        finally
        {
            chunkRenderer.getLockCompileTask().unlock();
        }
    }

    public ListenableFuture<Object> uploadChunk(
        final EnumWorldBlockLayer player, final WorldRenderer worldRenderer, final RenderChunk chunkRenderer, final CompiledChunk compiledChunkIn
    )
    {
        if (Minecraft.getMinecraft().isCallingFromMinecraftThread())
        {
            if (OpenGlHelper.useVbo())
            {
                this.uploadVertexBuffer(worldRenderer, chunkRenderer.getVertexBufferByLayer(player.ordinal()));
            }
            else
            {
                this.uploadDisplayList(worldRenderer, ((ListedRenderChunk)chunkRenderer).getDisplayList(player, compiledChunkIn), chunkRenderer);
            }

            worldRenderer.setTranslation(0.0, 0.0, 0.0);
            return Futures.immediateFuture(null);
        }
        else
        {
            ListenableFutureTask<Object> listenableFutureTask = ListenableFutureTask.create(new Runnable()
            {
                @Override
                public void run()
                {
                    ChunkRenderDispatcher.this.uploadChunk(player, worldRenderer, chunkRenderer, compiledChunkIn);
                }
            }, null);

            synchronized (this.queueChunkUploads)
            {
                this.queueChunkUploads.add(listenableFutureTask);
                return listenableFutureTask;
            }
        }
    }

    private void uploadDisplayList(WorldRenderer bufferBuilderIn, int list, RenderChunk chunkRenderer)
    {
        GL11.glNewList(list, GL11.GL_COMPILE);
        GlStateManager.pushMatrix();
        chunkRenderer.multModelviewMatrix();
        this.worldVertexUploader.draw(bufferBuilderIn);
        GlStateManager.popMatrix();
        GL11.glEndList();
    }

    private void uploadVertexBuffer(WorldRenderer worldRenderer, VertexBuffer vertexBufferIn)
    {
        this.vertexUploader.setVertexBuffer(vertexBufferIn);
        this.vertexUploader.draw(worldRenderer);
    }

    public void clearChunkUpdates()
    {
        while (!this.queueChunkUpdates.isEmpty())
        {
            ChunkCompileTaskGenerator chunkCompileTaskGenerator = this.queueChunkUpdates.poll();

            if (chunkCompileTaskGenerator != null)
            {
                chunkCompileTaskGenerator.finish();
            }
        }
    }
}
