package net.minecraft.client.renderer.chunk;

import com.google.common.util.concurrent.MoreExecutors;
import com.google.common.collect.Lists;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RegionRenderCacheBuilder;
import net.minecraft.crash.CrashReport;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumWorldBlockLayer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ChunkRenderWorker implements Runnable
{
    private static final Logger LOGGER = LogManager.getLogger();
    private final ChunkRenderDispatcher chunkRenderDispatcher;
    private final RegionRenderCacheBuilder regionRenderCacheBuilder;

    public ChunkRenderWorker(ChunkRenderDispatcher chunkRenderDispatcherIn)
    {
        this(chunkRenderDispatcherIn, null);
    }

    public ChunkRenderWorker(ChunkRenderDispatcher chunkRenderDispatcherIn, RegionRenderCacheBuilder regionRenderCacheBuilderIn)
    {
        this.chunkRenderDispatcher = chunkRenderDispatcherIn;
        this.regionRenderCacheBuilder = regionRenderCacheBuilderIn;
    }

    @Override
    public void run()
    {
        while (true)
        {
            try
            {
                this.processTask(this.chunkRenderDispatcher.getNextChunkUpdate());
            }
            catch (InterruptedException interruptedException)
            {
                LOGGER.debug("Stopping due to interrupt");
                return;
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Batching chunks");
                Minecraft.getMinecraft().crashed(Minecraft.getMinecraft().addGraphicsAndWorldToCrashReport(crashReport));
                return;
            }
        }
    }

    protected void processTask(final ChunkCompileTaskGenerator generator) throws InterruptedException
    {
        generator.getLock().lock();

        try
        {
            if (generator.getStatus() != ChunkCompileTaskGenerator.Status.PENDING)
            {
                if (!generator.isFinished())
                {
                    LOGGER.warn("Chunk render task was " + generator.getStatus() + " when I expected it to be pending; ignoring task");
                }

                return;
            }

            generator.setStatus(ChunkCompileTaskGenerator.Status.COMPILING);
        }
        finally
        {
            generator.getLock().unlock();
        }

        Entity renderViewEntity = Minecraft.getMinecraft().getRenderViewEntity();

        if (renderViewEntity == null)
        {
            generator.finish();
        }
        else
        {
            generator.setRegionRenderCacheBuilder(this.getRegionRenderCacheBuilder());
            float posX = (float)renderViewEntity.posX;
            float y = (float)renderViewEntity.posY + renderViewEntity.getEyeHeight();
            float posZ = (float)renderViewEntity.posZ;
            ChunkCompileTaskGenerator.Type chunkcompiletaskgenerator$type = generator.getType();

            if (chunkcompiletaskgenerator$type == ChunkCompileTaskGenerator.Type.REBUILD_CHUNK)
            {
                generator.getRenderChunk().rebuildChunk(posX, y, posZ, generator);
            }
            else if (chunkcompiletaskgenerator$type == ChunkCompileTaskGenerator.Type.RESORT_TRANSPARENCY)
            {
                generator.getRenderChunk().resortTransparency(posX, y, posZ, generator);
            }

            generator.getLock().lock();

            try
            {
                if (generator.getStatus() != ChunkCompileTaskGenerator.Status.COMPILING)
                {
                    if (!generator.isFinished())
                    {
                        LOGGER.warn("Chunk render task was " + generator.getStatus() + " when I expected it to be compiling; aborting task");
                    }

                    this.freeRenderBuilder(generator);
                    return;
                }

                generator.setStatus(ChunkCompileTaskGenerator.Status.UPLOADING);
            }
            finally
            {
                generator.getLock().unlock();
            }

            final CompiledChunk compiledChunk = generator.getCompiledChunk();
            ArrayList arrayList = Lists.newArrayList();

            if (chunkcompiletaskgenerator$type == ChunkCompileTaskGenerator.Type.REBUILD_CHUNK)
            {
                for (EnumWorldBlockLayer worldBlockLayer : EnumWorldBlockLayer.values())
                {
                    if (compiledChunk.isLayerStarted(worldBlockLayer))
                    {
                        arrayList.add(
                            this.chunkRenderDispatcher
                            .uploadChunk(
                                worldBlockLayer, generator.getRegionRenderCacheBuilder().getWorldRendererByLayer(worldBlockLayer), generator.getRenderChunk(), compiledChunk
                            )
                        );
                    }
                }
            }
            else if (chunkcompiletaskgenerator$type == ChunkCompileTaskGenerator.Type.RESORT_TRANSPARENCY)
            {
                arrayList.add(
                    this.chunkRenderDispatcher
                    .uploadChunk(
                        EnumWorldBlockLayer.TRANSLUCENT,
                        generator.getRegionRenderCacheBuilder().getWorldRendererByLayer(EnumWorldBlockLayer.TRANSLUCENT),
                        generator.getRenderChunk(),
                        compiledChunk
                    )
                );
            }

            final ListenableFuture<List<Object>> listenableFuture = Futures.allAsList(arrayList);
            generator.addFinishRunnable(new Runnable()
            {
                @Override
                public void run()
                {
                    listenableFuture.cancel(false);
                }
            });
            Futures.addCallback(
                listenableFuture,
                new FutureCallback<List<Object>>()
                {
                    public void onSuccess(List<Object> p_onSuccess_1_)
                    {
                        ChunkRenderWorker.this.freeRenderBuilder(generator);
                        generator.getLock().lock();
                        label44:
                        {
                            try
                            {
                                if (generator.getStatus() == ChunkCompileTaskGenerator.Status.UPLOADING)
                                {
                                    generator.setStatus(ChunkCompileTaskGenerator.Status.DONE);
                                    break label44;
                                }

                                if (!generator.isFinished())
                                {
                                    ChunkRenderWorker.LOGGER
                                    .warn("Chunk render task was " + generator.getStatus() + " when I expected it to be uploading; aborting task");
                                }
                            }
                            finally
                            {
                                generator.getLock().unlock();
                            }

                            return;
                        }
                        generator.getRenderChunk().setCompiledChunk(compiledChunk);
                    }
                    @Override
                    public void onFailure(Throwable p_onFailure_1_)
                    {
                        ChunkRenderWorker.this.freeRenderBuilder(generator);

                        if (!(p_onFailure_1_ instanceof CancellationException) && !(p_onFailure_1_ instanceof InterruptedException))
                        {
                            Minecraft.getMinecraft().crashed(CrashReport.makeCrashReport(p_onFailure_1_, "Rendering chunk"));
                        }
                    }
                }, MoreExecutors.directExecutor()
            );
        }
    }

    private RegionRenderCacheBuilder getRegionRenderCacheBuilder() throws InterruptedException
    {
        return this.regionRenderCacheBuilder != null ? this.regionRenderCacheBuilder : this.chunkRenderDispatcher.allocateRenderBuilder();
    }

    private void freeRenderBuilder(ChunkCompileTaskGenerator taskGenerator)
    {
        if (this.regionRenderCacheBuilder == null)
        {
            this.chunkRenderDispatcher.freeRenderBuilder(taskGenerator.getRegionRenderCacheBuilder());
        }
    }
}
