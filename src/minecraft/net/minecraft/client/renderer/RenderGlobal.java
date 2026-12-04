package net.minecraft.client.renderer;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.client.renderer.chunk.IRenderChunkFactory;
import net.minecraft.client.renderer.chunk.ListChunkFactory;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.chunk.VboChunkFactory;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.culling.ClippingHelperImpl;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.client.shader.ShaderLinkHelper;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemRecord;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.util.Vector3d;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.Chunk;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class RenderGlobal implements IWorldAccess, IResourceManagerReloadListener
{
    private static final Logger logger = LogManager.getLogger();
    private static final ResourceLocation locationMoonPhasesPng = new ResourceLocation("textures/environment/moon_phases.png");
    private static final ResourceLocation locationSunPng = new ResourceLocation("textures/environment/sun.png");
    private static final ResourceLocation locationCloudsPng = new ResourceLocation("textures/environment/clouds.png");
    private static final ResourceLocation locationEndSkyPng = new ResourceLocation("textures/environment/end_sky.png");
    private static final ResourceLocation locationForcefieldPng = new ResourceLocation("textures/misc/forcefield.png");
    private final Minecraft mc;
    private final TextureManager renderEngine;
    private final RenderManager renderManager;
    private WorldClient theWorld;
    private Set<RenderChunk> chunksToUpdate = Sets.newLinkedHashSet();
    private List<RenderGlobal.ContainerLocalRenderInformation> renderInfos = Lists.newArrayListWithCapacity(69696);
    private final Set<TileEntity> setTileEntities = Sets.newHashSet();
    private ViewFrustum viewFrustum;
    private int starGLCallList = -1;
    private int glSkyList = -1;
    private int glSkyList2 = -1;
    private VertexFormat vertexBufferFormat;
    private VertexBuffer starVBO;
    private VertexBuffer skyVBO;
    private VertexBuffer sky2VBO;
    private int cloudTickCounter;
    private final Map<Integer, DestroyBlockProgress> damagedBlocks = Maps.newHashMap();
    private final Map<BlockPos, ISound> mapSoundPositions = Maps.newHashMap();
    private final TextureAtlasSprite[] destroyBlockIcons = new TextureAtlasSprite[10];
    private Framebuffer entityOutlineFramebuffer;
    private ShaderGroup entityOutlineShader;
    private double frustumUpdatePosX = Double.MIN_VALUE;
    private double frustumUpdatePosY = Double.MIN_VALUE;
    private double frustumUpdatePosZ = Double.MIN_VALUE;
    private int frustumUpdatePosChunkX = Integer.MIN_VALUE;
    private int frustumUpdatePosChunkY = Integer.MIN_VALUE;
    private int frustumUpdatePosChunkZ = Integer.MIN_VALUE;
    private double lastViewEntityX = Double.MIN_VALUE;
    private double lastViewEntityY = Double.MIN_VALUE;
    private double lastViewEntityZ = Double.MIN_VALUE;
    private double lastViewEntityPitch = Double.MIN_VALUE;
    private double lastViewEntityYaw = Double.MIN_VALUE;
    private final ChunkRenderDispatcher renderDispatcher = new ChunkRenderDispatcher();
    private ChunkRenderContainer renderContainer;
    private int renderDistanceChunks = -1;
    private int renderEntitiesStartupCounter = 2;
    private int countEntitiesTotal;
    private int countEntitiesRendered;
    private int countEntitiesHidden;
    private boolean debugFixTerrainFrustum = false;
    private ClippingHelper debugFixedClippingHelper;
    private final Vector4f[] debugTerrainMatrix = new Vector4f[8];
    private final Vector3d debugTerrainFrustumPosition = new Vector3d();
    private boolean vboEnabled = false;
    IRenderChunkFactory renderChunkFactory;
    private double prevRenderSortX;
    private double prevRenderSortY;
    private double prevRenderSortZ;
    private boolean displayListEntitiesDirty = true;

    public RenderGlobal(Minecraft mcIn)
    {
        this.mc = mcIn;
        this.renderManager = mcIn.getRenderManager();
        this.renderEngine = mcIn.getTextureManager();
        this.renderEngine.bindTexture(locationForcefieldPng);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GlStateManager.bindTexture(0);
        this.updateDestroyBlockIcons();
        this.vboEnabled = OpenGlHelper.useVbo();

        if (this.vboEnabled)
        {
            this.renderContainer = new VboRenderList();
            this.renderChunkFactory = new VboChunkFactory();
        }
        else
        {
            this.renderContainer = new RenderList();
            this.renderChunkFactory = new ListChunkFactory();
        }

        this.vertexBufferFormat = new VertexFormat();
        this.vertexBufferFormat.addElement(new VertexFormatElement(0, VertexFormatElement.EnumType.FLOAT, VertexFormatElement.EnumUsage.POSITION, 3));
        this.generateStars();
        this.generateSky();
        this.generateSky2();
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager)
    {
        this.updateDestroyBlockIcons();
    }

    private void updateDestroyBlockIcons()
    {
        TextureMap textureMapBlocks = this.mc.getTextureMapBlocks();

        for (int index = 0; index < this.destroyBlockIcons.length; index++)
        {
            this.destroyBlockIcons[index] = textureMapBlocks.getAtlasSprite("minecraft:blocks/destroy_stage_" + index);
        }
    }

    public void makeEntityOutlineShader()
    {
        if (OpenGlHelper.shadersSupported)
        {
            if (ShaderLinkHelper.getStaticShaderLinkHelper() == null)
            {
                ShaderLinkHelper.setNewStaticShaderLinkHelper();
            }

            ResourceLocation resourceLocation = new ResourceLocation("shaders/post/entity_outline.json");

            try
            {
                this.entityOutlineShader = new ShaderGroup(
                    this.mc.getTextureManager(), this.mc.getResourceManager(), this.mc.getFramebuffer(), resourceLocation
                );
                this.entityOutlineShader.createBindFramebuffers(this.mc.displayWidth, this.mc.displayHeight);
                this.entityOutlineFramebuffer = this.entityOutlineShader.getFramebufferRaw("final");
            }
            catch (IOException ioException)
            {
                logger.warn("Failed to load shader: " + resourceLocation, ioException);
                this.entityOutlineShader = null;
                this.entityOutlineFramebuffer = null;
            }
            catch (JsonSyntaxException jsonSyntaxException)
            {
                logger.warn("Failed to load shader: " + resourceLocation, jsonSyntaxException);
                this.entityOutlineShader = null;
                this.entityOutlineFramebuffer = null;
            }
        }
        else
        {
            this.entityOutlineShader = null;
            this.entityOutlineFramebuffer = null;
        }
    }

    public void renderEntityOutlineFramebuffer()
    {
        if (this.isRenderEntityOutlines())
        {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 0, 1);
            this.entityOutlineFramebuffer.framebufferRenderExt(this.mc.displayWidth, this.mc.displayHeight, false);
            GlStateManager.disableBlend();
        }
    }

    protected boolean isRenderEntityOutlines()
    {
        return this.entityOutlineFramebuffer != null
               && this.entityOutlineShader != null
               && this.mc.thePlayer != null
               && this.mc.thePlayer.isSpectator()
               && this.mc.gameSettings.keyBindSpectatorOutlines.isKeyDown();
    }

    private void generateSky2()
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();

        if (this.sky2VBO != null)
        {
            this.sky2VBO.deleteGlBuffers();
        }

        if (this.glSkyList2 >= 0)
        {
            GLAllocation.deleteDisplayLists(this.glSkyList2);
            this.glSkyList2 = -1;
        }

        if (this.vboEnabled)
        {
            this.sky2VBO = new VertexBuffer(this.vertexBufferFormat);
            this.renderSky(worldRenderer, -16.0F, true);
            worldRenderer.finishDrawing();
            worldRenderer.reset();
            this.sky2VBO.bufferData(worldRenderer.getByteBuffer());
        }
        else
        {
            this.glSkyList2 = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(this.glSkyList2, GL11.GL_COMPILE);
            this.renderSky(worldRenderer, -16.0F, true);
            instance.draw();
            GL11.glEndList();
        }
    }

    private void generateSky()
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();

        if (this.skyVBO != null)
        {
            this.skyVBO.deleteGlBuffers();
        }

        if (this.glSkyList >= 0)
        {
            GLAllocation.deleteDisplayLists(this.glSkyList);
            this.glSkyList = -1;
        }

        if (this.vboEnabled)
        {
            this.skyVBO = new VertexBuffer(this.vertexBufferFormat);
            this.renderSky(worldRenderer, 16.0F, false);
            worldRenderer.finishDrawing();
            worldRenderer.reset();
            this.skyVBO.bufferData(worldRenderer.getByteBuffer());
        }
        else
        {
            this.glSkyList = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(this.glSkyList, GL11.GL_COMPILE);
            this.renderSky(worldRenderer, 16.0F, false);
            instance.draw();
            GL11.glEndList();
        }
    }

    private void renderSky(WorldRenderer worldRendererIn, float posY, boolean reverseX)
    {
        int tileSize = 64;
        int halfTileCount = 6;
        worldRendererIn.begin(7, DefaultVertexFormats.POSITION);

        for (int index = -384; index <= 384; index += 64)
        {
            for (int tileZ = -384; tileZ <= 384; tileZ += 64)
            {
                float x = index;
                float endX = index + 64;

                if (reverseX)
                {
                    endX = index;
                    x = index + 64;
                }

                worldRendererIn.pos(x, posY, tileZ).endVertex();
                worldRendererIn.pos(endX, posY, tileZ).endVertex();
                worldRendererIn.pos(endX, posY, tileZ + 64).endVertex();
                worldRendererIn.pos(x, posY, tileZ + 64).endVertex();
            }
        }
    }

    private void generateStars()
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();

        if (this.starVBO != null)
        {
            this.starVBO.deleteGlBuffers();
        }

        if (this.starGLCallList >= 0)
        {
            GLAllocation.deleteDisplayLists(this.starGLCallList);
            this.starGLCallList = -1;
        }

        if (this.vboEnabled)
        {
            this.starVBO = new VertexBuffer(this.vertexBufferFormat);
            this.renderStars(worldRenderer);
            worldRenderer.finishDrawing();
            worldRenderer.reset();
            this.starVBO.bufferData(worldRenderer.getByteBuffer());
        }
        else
        {
            this.starGLCallList = GLAllocation.generateDisplayLists(1);
            GlStateManager.pushMatrix();
            GL11.glNewList(this.starGLCallList, GL11.GL_COMPILE);
            this.renderStars(worldRenderer);
            instance.draw();
            GL11.glEndList();
            GlStateManager.popMatrix();
        }
    }

    private void renderStars(WorldRenderer worldRendererIn)
    {
        Random random = new Random(10842L);
        worldRendererIn.begin(7, DefaultVertexFormats.POSITION);

        for (int index = 0; index < 1500; index++)
        {
            double dirX = random.nextFloat() * 2.0F - 1.0F;
            double dirY = random.nextFloat() * 2.0F - 1.0F;
            double dirZ = random.nextFloat() * 2.0F - 1.0F;
            double starSize = 0.15F + random.nextFloat() * 0.1F;
            double lengthSquared = dirX * dirX + dirY * dirY + dirZ * dirZ;

            if (lengthSquared < 1.0 && lengthSquared > 0.01)
            {
                lengthSquared = 1.0 / Math.sqrt(lengthSquared);
                dirX *= lengthSquared;
                dirY *= lengthSquared;
                dirZ *= lengthSquared;
                double starX = dirX * 100.0;
                double starY = dirY * 100.0;
                double starZ = dirZ * 100.0;
                double yaw = Math.atan2(dirX, dirZ);
                double yawSin = Math.sin(yaw);
                double yawCos = Math.cos(yaw);
                double pitch = Math.atan2(Math.sqrt(dirX * dirX + dirZ * dirZ), dirY);
                double pitchSin = Math.sin(pitch);
                double pitchCos = Math.cos(pitch);
                double roll = random.nextDouble() * Math.PI * 2.0;
                double rollSin = Math.sin(roll);
                double rollCos = Math.cos(roll);

                for (int corner = 0; corner < 4; corner++)
                {
                    double cornerDepth = 0.0;
                    double cornerU = ((corner & 2) - 1) * starSize;
                    double cornerV = ((corner + 1 & 2) - 1) * starSize;
                    double unusedOffset = 0.0;
                    double rolledU = cornerU * rollCos - cornerV * rollSin;
                    double rolledV = cornerV * rollCos + cornerU * rollSin;
                    double lateralOffset = rolledV;
                    double verticalOffset = rolledU * pitchSin + 0.0 * pitchCos;
                    double forwardOffset = 0.0 * pitchSin - rolledU * pitchCos;
                    double offsetX = forwardOffset * yawSin - lateralOffset * yawCos;
                    double offsetY = verticalOffset;
                    double offsetZ = lateralOffset * yawSin + forwardOffset * yawCos;
                    worldRendererIn.pos(starX + offsetX, starY + offsetY, starZ + offsetZ).endVertex();
                }
            }
        }
    }

    public void setWorldAndLoadRenderers(WorldClient worldClientIn)
    {
        if (this.theWorld != null)
        {
            this.theWorld.removeWorldAccess(this);
        }

        this.frustumUpdatePosX = Double.MIN_VALUE;
        this.frustumUpdatePosY = Double.MIN_VALUE;
        this.frustumUpdatePosZ = Double.MIN_VALUE;
        this.frustumUpdatePosChunkX = Integer.MIN_VALUE;
        this.frustumUpdatePosChunkY = Integer.MIN_VALUE;
        this.frustumUpdatePosChunkZ = Integer.MIN_VALUE;
        this.renderManager.set(worldClientIn);
        this.theWorld = worldClientIn;

        if (worldClientIn != null)
        {
            worldClientIn.addWorldAccess(this);
            this.loadRenderers();
        }
    }

    public void loadRenderers()
    {
        if (this.theWorld != null)
        {
            this.displayListEntitiesDirty = true;
            Blocks.leaves.setGraphicsLevel(this.mc.gameSettings.fancyGraphics);
            Blocks.leaves2.setGraphicsLevel(this.mc.gameSettings.fancyGraphics);
            this.renderDistanceChunks = this.mc.gameSettings.renderDistanceChunks;
            boolean vboEnabled = this.vboEnabled;
            this.vboEnabled = OpenGlHelper.useVbo();

            if (vboEnabled && !this.vboEnabled)
            {
                this.renderContainer = new RenderList();
                this.renderChunkFactory = new ListChunkFactory();
            }
            else if (!vboEnabled && this.vboEnabled)
            {
                this.renderContainer = new VboRenderList();
                this.renderChunkFactory = new VboChunkFactory();
            }

            if (vboEnabled != this.vboEnabled)
            {
                this.generateStars();
                this.generateSky();
                this.generateSky2();
            }

            if (this.viewFrustum != null)
            {
                this.viewFrustum.deleteGlResources();
            }

            this.stopChunkUpdates();

            synchronized (this.setTileEntities)
            {
                this.setTileEntities.clear();
            }

            this.viewFrustum = new ViewFrustum(this.theWorld, this.mc.gameSettings.renderDistanceChunks, this, this.renderChunkFactory);

            if (this.theWorld != null)
            {
                Entity renderViewEntity = this.mc.getRenderViewEntity();

                if (renderViewEntity != null)
                {
                    this.viewFrustum.updateChunkPositions(renderViewEntity.posX, renderViewEntity.posZ);
                }
            }

            this.renderEntitiesStartupCounter = 2;
        }
    }

    protected void stopChunkUpdates()
    {
        this.chunksToUpdate.clear();
        this.renderDispatcher.stopChunkUpdates();
    }

    public void createBindEntityOutlineFbs(int width, int height)
    {
        if (OpenGlHelper.shadersSupported)
        {
            if (this.entityOutlineShader != null)
            {
                this.entityOutlineShader.createBindFramebuffers(width, height);
            }
        }
    }

    public void renderEntities(Entity renderViewEntity, ICamera camera, float partialTicks)
    {
        if (this.renderEntitiesStartupCounter > 0)
        {
            this.renderEntitiesStartupCounter--;
        }
        else
        {
            double x = renderViewEntity.prevPosX + (renderViewEntity.posX - renderViewEntity.prevPosX) * partialTicks;
            double y = renderViewEntity.prevPosY + (renderViewEntity.posY - renderViewEntity.prevPosY) * partialTicks;
            double z = renderViewEntity.prevPosZ + (renderViewEntity.posZ - renderViewEntity.prevPosZ) * partialTicks;
            this.theWorld.theProfiler.startSection("prepare");
            TileEntityRendererDispatcher.instance
            .cacheActiveRenderInfo(
                this.theWorld, this.mc.getTextureManager(), this.mc.fontRendererObj, this.mc.getRenderViewEntity(), partialTicks
            );
            this.renderManager
            .cacheActiveRenderInfo(
                this.theWorld,
                this.mc.fontRendererObj,
                this.mc.getRenderViewEntity(),
                this.mc.pointedEntity,
                this.mc.gameSettings,
                partialTicks
            );
            this.countEntitiesTotal = 0;
            this.countEntitiesRendered = 0;
            this.countEntitiesHidden = 0;
            Entity currentViewEntity = this.mc.getRenderViewEntity();
            double staticPlayerX = currentViewEntity.lastTickPosX + (currentViewEntity.posX - currentViewEntity.lastTickPosX) * partialTicks;
            double staticPlayerY = currentViewEntity.lastTickPosY + (currentViewEntity.posY - currentViewEntity.lastTickPosY) * partialTicks;
            double staticPlayerZ = currentViewEntity.lastTickPosZ + (currentViewEntity.posZ - currentViewEntity.lastTickPosZ) * partialTicks;
            TileEntityRendererDispatcher.staticPlayerX = staticPlayerX;
            TileEntityRendererDispatcher.staticPlayerY = staticPlayerY;
            TileEntityRendererDispatcher.staticPlayerZ = staticPlayerZ;
            this.renderManager.setRenderPosition(staticPlayerX, staticPlayerY, staticPlayerZ);
            this.mc.entityRenderer.enableLightmap();
            this.theWorld.theProfiler.endStartSection("global");
            List<Entity> loadedEntityList = this.theWorld.getLoadedEntityList();
            this.countEntitiesTotal = loadedEntityList.size();

            for (int index = 0; index < this.theWorld.weatherEffects.size(); index++)
            {
                Entity weatherEffect = this.theWorld.weatherEffects.get(index);
                this.countEntitiesRendered++;

                if (weatherEffect.isInRangeToRender3d(x, y, z))
                {
                    this.renderManager.renderEntitySimple(weatherEffect, partialTicks);
                }
            }

            if (this.isRenderEntityOutlines())
            {
                GlStateManager.depthFunc(519);
                GlStateManager.disableFog();
                this.entityOutlineFramebuffer.framebufferClear();
                this.entityOutlineFramebuffer.bindFramebuffer(false);
                this.theWorld.theProfiler.endStartSection("entityOutlines");
                RenderHelper.disableStandardItemLighting();
                this.renderManager.setRenderOutlines(true);

                for (int entityIndex = 0; entityIndex < loadedEntityList.size(); entityIndex++)
                {
                    Entity outlineEntity = loadedEntityList.get(entityIndex);
                    boolean isViewEntitySleeping = this.mc.getRenderViewEntity() instanceof EntityLivingBase
                                   && ((EntityLivingBase)this.mc.getRenderViewEntity()).isPlayerSleeping();
                    boolean shouldRenderOutline = outlineEntity.isInRangeToRender3d(x, y, z)
                                    && (outlineEntity.ignoreFrustumCheck || camera.isBoundingBoxInFrustum(outlineEntity.getEntityBoundingBox()) || outlineEntity.riddenByEntity == this.mc.thePlayer)
                                    && outlineEntity instanceof EntityPlayer;

                    if ((outlineEntity != this.mc.getRenderViewEntity() || this.mc.gameSettings.thirdPersonView != 0 || isViewEntitySleeping) && shouldRenderOutline)
                    {
                        this.renderManager.renderEntitySimple(outlineEntity, partialTicks);
                    }
                }

                this.renderManager.setRenderOutlines(false);
                RenderHelper.enableStandardItemLighting();
                GlStateManager.depthMask(false);
                this.entityOutlineShader.loadShaderGroup(partialTicks);
                GlStateManager.enableLighting();
                GlStateManager.depthMask(true);
                this.mc.getFramebuffer().bindFramebuffer(false);
                GlStateManager.enableFog();
                GlStateManager.enableBlend();
                GlStateManager.enableColorMaterial();
                GlStateManager.depthFunc(515);
                GlStateManager.enableDepth();
                GlStateManager.enableAlpha();
            }

            this.theWorld.theProfiler.endStartSection("entities");

            for (RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation : this.renderInfos)
            {
                Chunk chunk = this.theWorld.getChunkFromBlockCoords(renderglobal$containerlocalrenderinformation.renderChunk.getPosition());
                ClassInheritanceMultiMap<Entity> classInheritanceMultiMap = chunk.getEntityLists()[renderglobal$containerlocalrenderinformation.renderChunk
                    .getPosition()
                    .getY()
                    / 16];

                if (!classInheritanceMultiMap.isEmpty())
                {
                    for (Entity chunkEntity : classInheritanceMultiMap)
                    {
                        boolean isEntityVisible = this.renderManager.shouldRender(chunkEntity, camera, x, y, z)
                                        || chunkEntity.riddenByEntity == this.mc.thePlayer;

                        if (isEntityVisible)
                        {
                            boolean isViewerSleeping = this.mc.getRenderViewEntity() instanceof EntityLivingBase
                                            ? ((EntityLivingBase)this.mc.getRenderViewEntity()).isPlayerSleeping()
                                            : false;

                            if (chunkEntity == this.mc.getRenderViewEntity() && this.mc.gameSettings.thirdPersonView == 0 && !isViewerSleeping
                                    || chunkEntity.posY >= 0.0 && chunkEntity.posY < 256.0 && !this.theWorld.isBlockLoaded(new BlockPos(chunkEntity)))
                            {
                                continue;
                            }

                            this.countEntitiesRendered++;
                            this.renderManager.renderEntitySimple(chunkEntity, partialTicks);
                        }

                        if (!isEntityVisible && chunkEntity instanceof EntityWitherSkull)
                        {
                            this.mc.getRenderManager().renderWitherSkull(chunkEntity, partialTicks);
                        }
                    }
                }
            }

            this.theWorld.theProfiler.endStartSection("blockentities");
            RenderHelper.enableStandardItemLighting();

            for (RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation1 : this.renderInfos)
            {
                List<TileEntity> tileEntities = renderglobal$containerlocalrenderinformation1.renderChunk.getCompiledChunk().getTileEntities();

                if (!tileEntities.isEmpty())
                {
                    for (TileEntity tileEntity : tileEntities)
                    {
                        TileEntityRendererDispatcher.instance.renderTileEntity(tileEntity, partialTicks, -1);
                    }
                }
            }

            synchronized (this.setTileEntities)
            {
                for (TileEntity globalTileEntity : this.setTileEntities)
                {
                    TileEntityRendererDispatcher.instance.renderTileEntity(globalTileEntity, partialTicks, -1);
                }
            }

            this.preRenderDamagedBlocks();

            for (DestroyBlockProgress destroyBlockProgress : this.damagedBlocks.values())
            {
                BlockPos position = destroyBlockProgress.getPosition();
                TileEntity damagedTileEntity = this.theWorld.getTileEntity(position);

                if (damagedTileEntity instanceof TileEntityChest)
                {
                    TileEntityChest tileEntityChest = (TileEntityChest)damagedTileEntity;

                    if (tileEntityChest.adjacentChestXNeg != null)
                    {
                        position = position.offset(EnumFacing.WEST);
                        damagedTileEntity = this.theWorld.getTileEntity(position);
                    }
                    else if (tileEntityChest.adjacentChestZNeg != null)
                    {
                        position = position.offset(EnumFacing.NORTH);
                        damagedTileEntity = this.theWorld.getTileEntity(position);
                    }
                }

                Block block = this.theWorld.getBlockState(position).getBlock();

                if (damagedTileEntity != null
                        && (block instanceof BlockChest || block instanceof BlockEnderChest || block instanceof BlockSign || block instanceof BlockSkull))
                {
                    TileEntityRendererDispatcher.instance.renderTileEntity(damagedTileEntity, partialTicks, destroyBlockProgress.getPartialBlockDamage());
                }
            }

            this.postRenderDamagedBlocks();
            this.mc.entityRenderer.disableLightmap();
            this.mc.mcProfiler.endSection();
        }
    }

    public String getDebugInfoRenders()
    {
        int length = this.viewFrustum.renderChunks.length;
        int nonEmptyChunkCount = 0;

        for (RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation : this.renderInfos)
        {
            CompiledChunk compiledChunk = renderglobal$containerlocalrenderinformation.renderChunk.compiledChunk;

            if (compiledChunk != CompiledChunk.DUMMY && !compiledChunk.isEmpty())
            {
                nonEmptyChunkCount++;
            }
        }

        return String.format(
                   "C: %d/%d %sD: %d, %s", nonEmptyChunkCount, length, this.mc.renderChunksMany ? "(s) " : "", this.renderDistanceChunks, this.renderDispatcher.getDebugInfo()
               );
    }

    public String getDebugInfoEntities()
    {
        return "E: "
               + this.countEntitiesRendered
               + "/"
               + this.countEntitiesTotal
               + ", B: "
               + this.countEntitiesHidden
               + ", I: "
               + (this.countEntitiesTotal - this.countEntitiesHidden - this.countEntitiesRendered);
    }

    public void setupTerrain(Entity viewEntity, double partialTicks, ICamera camera, int frameCount, boolean playerSpectator)
    {
        if (this.mc.gameSettings.renderDistanceChunks != this.renderDistanceChunks)
        {
            this.loadRenderers();
        }

        this.theWorld.theProfiler.startSection("camera");
        double deltaX = viewEntity.posX - this.frustumUpdatePosX;
        double deltaY = viewEntity.posY - this.frustumUpdatePosY;
        double deltaZ = viewEntity.posZ - this.frustumUpdatePosZ;

        if (this.frustumUpdatePosChunkX != viewEntity.chunkCoordX
                || this.frustumUpdatePosChunkY != viewEntity.chunkCoordY
                || this.frustumUpdatePosChunkZ != viewEntity.chunkCoordZ
                || deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ > 16.0)
        {
            this.frustumUpdatePosX = viewEntity.posX;
            this.frustumUpdatePosY = viewEntity.posY;
            this.frustumUpdatePosZ = viewEntity.posZ;
            this.frustumUpdatePosChunkX = viewEntity.chunkCoordX;
            this.frustumUpdatePosChunkY = viewEntity.chunkCoordY;
            this.frustumUpdatePosChunkZ = viewEntity.chunkCoordZ;
            this.viewFrustum.updateChunkPositions(viewEntity.posX, viewEntity.posZ);
        }

        this.theWorld.theProfiler.endStartSection("renderlistcamera");
        double viewEntityXIn = viewEntity.lastTickPosX + (viewEntity.posX - viewEntity.lastTickPosX) * partialTicks;
        double viewEntityYIn = viewEntity.lastTickPosY + (viewEntity.posY - viewEntity.lastTickPosY) * partialTicks;
        double viewEntityZIn = viewEntity.lastTickPosZ + (viewEntity.posZ - viewEntity.lastTickPosZ) * partialTicks;
        this.renderContainer.initialize(viewEntityXIn, viewEntityYIn, viewEntityZIn);
        this.theWorld.theProfiler.endStartSection("cull");

        if (this.debugFixedClippingHelper != null)
        {
            Frustum frustum = new Frustum(this.debugFixedClippingHelper);
            frustum.setPosition(this.debugTerrainFrustumPosition.x, this.debugTerrainFrustumPosition.y, this.debugTerrainFrustumPosition.z);
            camera = frustum;
        }

        this.mc.mcProfiler.endStartSection("culling");
        BlockPos blockPos = new BlockPos(viewEntityXIn, viewEntityYIn + viewEntity.getEyeHeight(), viewEntityZIn);
        RenderChunk renderChunk = this.viewFrustum.getRenderChunk(blockPos);
        BlockPos viewChunkPos = new BlockPos(
            MathHelper.floor_double(viewEntityXIn / 16.0) * 16, MathHelper.floor_double(viewEntityYIn / 16.0) * 16, MathHelper.floor_double(viewEntityZIn / 16.0) * 16
        );
        this.displayListEntitiesDirty = this.displayListEntitiesDirty
                              || !this.chunksToUpdate.isEmpty()
                              || viewEntity.posX != this.lastViewEntityX
                              || viewEntity.posY != this.lastViewEntityY
                              || viewEntity.posZ != this.lastViewEntityZ
                              || viewEntity.rotationPitch != this.lastViewEntityPitch
                              || viewEntity.rotationYaw != this.lastViewEntityYaw;
        this.lastViewEntityX = viewEntity.posX;
        this.lastViewEntityY = viewEntity.posY;
        this.lastViewEntityZ = viewEntity.posZ;
        this.lastViewEntityPitch = viewEntity.rotationPitch;
        this.lastViewEntityYaw = viewEntity.rotationYaw;
        boolean isFrustumFixed = this.debugFixedClippingHelper != null;

        if (!isFrustumFixed && this.displayListEntitiesDirty)
        {
            this.displayListEntitiesDirty = false;
            this.renderInfos = Lists.newArrayList();
            Queue<RenderGlobal.ContainerLocalRenderInformation> queue = Lists.newLinkedList();
            boolean renderChunksMany = this.mc.renderChunksMany;

            if (renderChunk != null)
            {
                boolean hasNoVisibleFacings = false;
                RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation3 = new RenderGlobal.ContainerLocalRenderInformation(
                    renderChunk, null, 0
                );
                Set<EnumFacing> visibleFacings = this.getVisibleFacings(blockPos);

                if (visibleFacings.size() == 1)
                {
                    Vector3f viewVector = this.getViewVector(viewEntity, partialTicks);
                    EnumFacing opposite = EnumFacing.getFacingFromVector(viewVector.x, viewVector.y, viewVector.z).getOpposite();
                    visibleFacings.remove(opposite);
                }

                if (visibleFacings.isEmpty())
                {
                    hasNoVisibleFacings = true;
                }

                if (hasNoVisibleFacings && !playerSpectator)
                {
                    this.renderInfos.add(renderglobal$containerlocalrenderinformation3);
                }
                else
                {
                    if (playerSpectator && this.theWorld.getBlockState(blockPos).getBlock().isOpaqueCube())
                    {
                        renderChunksMany = false;
                    }

                    renderChunk.setFrameIndex(frameCount);
                    queue.add(renderglobal$containerlocalrenderinformation3);
                }
            }
            else
            {
                int y = blockPos.getY() > 0 ? 248 : 8;

                for (int index = -this.renderDistanceChunks; index <= this.renderDistanceChunks; index++)
                {
                    for (int chunkOffsetZ = -this.renderDistanceChunks; chunkOffsetZ <= this.renderDistanceChunks; chunkOffsetZ++)
                    {
                        RenderChunk boundaryRenderChunk = this.viewFrustum.getRenderChunk(new BlockPos((index << 4) + 8, y, (chunkOffsetZ << 4) + 8));

                        if (boundaryRenderChunk != null && camera.isBoundingBoxInFrustum(boundaryRenderChunk.boundingBox))
                        {
                            boundaryRenderChunk.setFrameIndex(frameCount);
                            queue.add(new RenderGlobal.ContainerLocalRenderInformation(boundaryRenderChunk, null, 0));
                        }
                    }
                }
            }

            while (!queue.isEmpty())
            {
                RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation1 = queue.poll();
                RenderChunk currentRenderChunk = renderglobal$containerlocalrenderinformation1.renderChunk;
                EnumFacing facing = renderglobal$containerlocalrenderinformation1.facing;
                BlockPos position = currentRenderChunk.getPosition();
                this.renderInfos.add(renderglobal$containerlocalrenderinformation1);

                for (EnumFacing neighborFacing : EnumFacing.values())
                {
                    RenderChunk renderChunkOffset = this.getRenderChunkOffset(viewChunkPos, currentRenderChunk, neighborFacing);

                    if ((!renderChunksMany || !renderglobal$containerlocalrenderinformation1.setFacing.contains(neighborFacing.getOpposite()))
                            && (!renderChunksMany || facing == null || currentRenderChunk.getCompiledChunk().isVisible(facing.getOpposite(), neighborFacing))
                            && renderChunkOffset != null
                            && renderChunkOffset.setFrameIndex(frameCount)
                            && camera.isBoundingBoxInFrustum(renderChunkOffset.boundingBox))
                    {
                        RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation = new RenderGlobal.ContainerLocalRenderInformation(
                            renderChunkOffset, neighborFacing, renderglobal$containerlocalrenderinformation1.counter + 1
                        );
                        renderglobal$containerlocalrenderinformation.setFacing.addAll(renderglobal$containerlocalrenderinformation1.setFacing);
                        renderglobal$containerlocalrenderinformation.setFacing.add(neighborFacing);
                        queue.add(renderglobal$containerlocalrenderinformation);
                    }
                }
            }
        }

        if (this.debugFixTerrainFrustum)
        {
            this.fixTerrainFrustum(viewEntityXIn, viewEntityYIn, viewEntityZIn);
            this.debugFixTerrainFrustum = false;
        }

        this.renderDispatcher.clearChunkUpdates();
        Set<RenderChunk> chunksToUpdate = this.chunksToUpdate;
        this.chunksToUpdate = Sets.newLinkedHashSet();

        for (RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation2 : this.renderInfos)
        {
            RenderChunk visibleRenderChunk = renderglobal$containerlocalrenderinformation2.renderChunk;

            if (visibleRenderChunk.isNeedsUpdate() || chunksToUpdate.contains(visibleRenderChunk))
            {
                this.displayListEntitiesDirty = true;

                if (this.isPositionInRenderChunk(viewChunkPos, renderglobal$containerlocalrenderinformation2.renderChunk))
                {
                    this.mc.mcProfiler.startSection("build near");
                    this.renderDispatcher.updateChunkNow(visibleRenderChunk);
                    visibleRenderChunk.setNeedsUpdate(false);
                    this.mc.mcProfiler.endSection();
                }
                else
                {
                    this.chunksToUpdate.add(visibleRenderChunk);
                }
            }
        }

        this.chunksToUpdate.addAll(chunksToUpdate);
        this.mc.mcProfiler.endSection();
    }

    private boolean isPositionInRenderChunk(BlockPos pos, RenderChunk renderChunkIn)
    {
        BlockPos position = renderChunkIn.getPosition();

        if (MathHelper.abs_int(pos.getX() - position.getX()) > 16)
        {
            return false;
        }
        else
        {
            return MathHelper.abs_int(pos.getY() - position.getY()) > 16
                   ? false
                   : MathHelper.abs_int(pos.getZ() - position.getZ()) <= 16;
        }
    }

    private Set<EnumFacing> getVisibleFacings(BlockPos pos)
    {
        VisGraph visGraph = new VisGraph();
        BlockPos blockPos = new BlockPos(pos.getX() >> 4 << 4, pos.getY() >> 4 << 4, pos.getZ() >> 4 << 4);
        Chunk chunk = this.theWorld.getChunkFromBlockCoords(blockPos);

        for (BlockPos.MutableBlockPos blockpos$mutableblockpos : BlockPos.getAllInBoxMutable(blockPos, blockPos.add(15, 15, 15)))
        {
            if (chunk.getBlock(blockpos$mutableblockpos).isOpaqueCube())
            {
                visGraph.setOpaqueCube(blockpos$mutableblockpos);
            }
        }

        return visGraph.getVisibleFacings(pos);
    }

    private RenderChunk getRenderChunkOffset(BlockPos playerPos, RenderChunk renderChunkBase, EnumFacing facing)
    {
        BlockPos neighborChunkPos = renderChunkBase.getBlockPosOffset16(facing);

        if (MathHelper.abs_int(playerPos.getX() - neighborChunkPos.getX()) > this.renderDistanceChunks * 16)
        {
            return null;
        }
        else if (neighborChunkPos.getY() < 0 || neighborChunkPos.getY() >= 256)
        {
            return null;
        }
        else
        {
            return MathHelper.abs_int(playerPos.getZ() - neighborChunkPos.getZ()) > this.renderDistanceChunks * 16
                   ? null
                   : this.viewFrustum.getRenderChunk(neighborChunkPos);
        }
    }

    private void fixTerrainFrustum(double x, double y, double z)
    {
        this.debugFixedClippingHelper = new ClippingHelperImpl();
        ((ClippingHelperImpl)this.debugFixedClippingHelper).init();
        Matrix4f matrix4f = new Matrix4f().set(this.debugFixedClippingHelper.modelviewMatrix);
        matrix4f.transpose();
        Matrix4f matrix4f1 = new Matrix4f().set(this.debugFixedClippingHelper.projectionMatrix);
        matrix4f1.transpose();
        Matrix4f matrix4f2 = new Matrix4f();
        matrix4f1.mul(matrix4f, matrix4f2);
        matrix4f2.invert();
        this.debugTerrainFrustumPosition.x = x;
        this.debugTerrainFrustumPosition.y = y;
        this.debugTerrainFrustumPosition.z = z;
        this.debugTerrainMatrix[0] = new Vector4f(-1.0F, -1.0F, -1.0F, 1.0F);
        this.debugTerrainMatrix[1] = new Vector4f(1.0F, -1.0F, -1.0F, 1.0F);
        this.debugTerrainMatrix[2] = new Vector4f(1.0F, 1.0F, -1.0F, 1.0F);
        this.debugTerrainMatrix[3] = new Vector4f(-1.0F, 1.0F, -1.0F, 1.0F);
        this.debugTerrainMatrix[4] = new Vector4f(-1.0F, -1.0F, 1.0F, 1.0F);
        this.debugTerrainMatrix[5] = new Vector4f(1.0F, -1.0F, 1.0F, 1.0F);
        this.debugTerrainMatrix[6] = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.debugTerrainMatrix[7] = new Vector4f(-1.0F, 1.0F, 1.0F, 1.0F);

        for (int index = 0; index < 8; index++)
        {
            matrix4f2.transform(this.debugTerrainMatrix[index]);
            this.debugTerrainMatrix[index].x = this.debugTerrainMatrix[index].x / this.debugTerrainMatrix[index].w;
            this.debugTerrainMatrix[index].y = this.debugTerrainMatrix[index].y / this.debugTerrainMatrix[index].w;
            this.debugTerrainMatrix[index].z = this.debugTerrainMatrix[index].z / this.debugTerrainMatrix[index].w;
            this.debugTerrainMatrix[index].w = 1.0F;
        }
    }

    protected Vector3f getViewVector(Entity entityIn, double partialTicks)
    {
        float pitch = (float)(entityIn.prevRotationPitch + (entityIn.rotationPitch - entityIn.prevRotationPitch) * partialTicks);
        float yaw = (float)(entityIn.prevRotationYaw + (entityIn.rotationYaw - entityIn.prevRotationYaw) * partialTicks);

        if (Minecraft.getMinecraft().gameSettings.thirdPersonView == 2)
        {
            pitch += 180.0F;
        }

        float yawCos = MathHelper.cos(-yaw * (float)(Math.PI / 180.0) - (float) Math.PI);
        float yawSin = MathHelper.sin(-yaw * (float)(Math.PI / 180.0) - (float) Math.PI);
        float pitchCos = -MathHelper.cos(-pitch * (float)(Math.PI / 180.0));
        float pitchSin = MathHelper.sin(-pitch * (float)(Math.PI / 180.0));
        return new Vector3f(yawSin * pitchCos, pitchSin, yawCos * pitchCos);
    }

    public int renderBlockLayer(EnumWorldBlockLayer blockLayerIn, double partialTicks, int pass, Entity entityIn)
    {
        RenderHelper.disableStandardItemLighting();

        if (blockLayerIn == EnumWorldBlockLayer.TRANSLUCENT)
        {
            this.mc.mcProfiler.startSection("translucent_sort");
            double deltaX = entityIn.posX - this.prevRenderSortX;
            double deltaY = entityIn.posY - this.prevRenderSortY;
            double deltaZ = entityIn.posZ - this.prevRenderSortZ;

            if (deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ > 1.0)
            {
                this.prevRenderSortX = entityIn.posX;
                this.prevRenderSortY = entityIn.posY;
                this.prevRenderSortZ = entityIn.posZ;
                int resortedChunkCount = 0;

                for (RenderGlobal.ContainerLocalRenderInformation renderglobal$containerlocalrenderinformation : this.renderInfos)
                {
                    if (renderglobal$containerlocalrenderinformation.renderChunk.compiledChunk.isLayerStarted(blockLayerIn) && resortedChunkCount++ < 15)
                    {
                        this.renderDispatcher.updateTransparencyLater(renderglobal$containerlocalrenderinformation.renderChunk);
                    }
                }
            }

            this.mc.mcProfiler.endSection();
        }

        this.mc.mcProfiler.startSection("filterempty");
        int addedChunkCount = 0;
        boolean isTranslucent = blockLayerIn == EnumWorldBlockLayer.TRANSLUCENT;
        int startIndex = isTranslucent ? this.renderInfos.size() - 1 : 0;
        int endIndex = isTranslucent ? -1 : this.renderInfos.size();
        int indexStep = isTranslucent ? -1 : 1;

        for (int index = startIndex; index != endIndex; index += indexStep)
        {
            RenderChunk renderChunk = this.renderInfos.get(index).renderChunk;

            if (!renderChunk.getCompiledChunk().isLayerEmpty(blockLayerIn))
            {
                addedChunkCount++;
                this.renderContainer.addRenderChunk(renderChunk, blockLayerIn);
            }
        }

        this.mc.mcProfiler.endStartSection("render_" + blockLayerIn);
        this.renderBlockLayer(blockLayerIn);
        this.mc.mcProfiler.endSection();
        return addedChunkCount;
    }

    private void renderBlockLayer(EnumWorldBlockLayer blockLayerIn)
    {
        this.mc.entityRenderer.enableLightmap();

        if (OpenGlHelper.useVbo())
        {
            GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
            OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
            OpenGlHelper.setClientActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
            OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
        }

        this.renderContainer.renderChunkLayer(blockLayerIn);

        if (OpenGlHelper.useVbo())
        {
            for (VertexFormatElement vertexFormatElement : DefaultVertexFormats.BLOCK.getElements())
            {
                VertexFormatElement.EnumUsage vertexformatelement$enumusage = vertexFormatElement.getUsage();
                int index = vertexFormatElement.getIndex();

                switch (vertexformatelement$enumusage)
                {
                    case POSITION:
                        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
                        break;

                    case UV:
                        OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit + index);
                        GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
                        OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
                        break;

                    case COLOR:
                        GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
                        GlStateManager.resetColor();
                }
            }
        }

        this.mc.entityRenderer.disableLightmap();
    }

    private void cleanupDamagedBlocks(Iterator<DestroyBlockProgress> iteratorIn)
    {
        while (iteratorIn.hasNext())
        {
            DestroyBlockProgress destroyBlockProgress = iteratorIn.next();
            int creationCloudUpdateTick = destroyBlockProgress.getCreationCloudUpdateTick();

            if (this.cloudTickCounter - creationCloudUpdateTick > 400)
            {
                iteratorIn.remove();
            }
        }
    }

    public void updateClouds()
    {
        this.cloudTickCounter++;

        if (this.cloudTickCounter % 20 == 0)
        {
            this.cleanupDamagedBlocks(this.damagedBlocks.values().iterator());
        }
    }

    private void renderSkyEnd()
    {
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.depthMask(false);
        this.renderEngine.bindTexture(locationEndSkyPng);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();

        for (int index = 0; index < 6; index++)
        {
            GlStateManager.pushMatrix();

            if (index == 1)
            {
                GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            }

            if (index == 2)
            {
                GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            }

            if (index == 3)
            {
                GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
            }

            if (index == 4)
            {
                GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
            }

            if (index == 5)
            {
                GlStateManager.rotate(-90.0F, 0.0F, 0.0F, 1.0F);
            }

            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            worldRenderer.pos(-100.0, -100.0, -100.0).tex(0.0, 0.0).color(40, 40, 40, 255).endVertex();
            worldRenderer.pos(-100.0, -100.0, 100.0).tex(0.0, 16.0).color(40, 40, 40, 255).endVertex();
            worldRenderer.pos(100.0, -100.0, 100.0).tex(16.0, 16.0).color(40, 40, 40, 255).endVertex();
            worldRenderer.pos(100.0, -100.0, -100.0).tex(16.0, 0.0).color(40, 40, 40, 255).endVertex();
            instance.draw();
            GlStateManager.popMatrix();
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
    }

    public void renderSky(float partialTicks, int pass)
    {
        if (this.mc.theWorld.provider.getDimensionId() == 1)
        {
            this.renderSkyEnd();
        }
        else if (this.mc.theWorld.provider.isSurfaceWorld())
        {
            GlStateManager.disableTexture2D();
            Vec3 vec3 = this.theWorld.getSkyColor(this.mc.getRenderViewEntity(), partialTicks);
            float xCoord = (float)vec3.xCoord;
            float yCoord = (float)vec3.yCoord;
            float zCoord = (float)vec3.zCoord;

            if (pass != 2)
            {
                float anaglyphRed = (xCoord * 30.0F + yCoord * 59.0F + zCoord * 11.0F) / 100.0F;
                float anaglyphGreen = (xCoord * 30.0F + yCoord * 70.0F) / 100.0F;
                float anaglyphBlue = (xCoord * 30.0F + zCoord * 70.0F) / 100.0F;
                xCoord = anaglyphRed;
                yCoord = anaglyphGreen;
                zCoord = anaglyphBlue;
            }

            GlStateManager.color(xCoord, yCoord, zCoord);
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            GlStateManager.depthMask(false);
            GlStateManager.enableFog();
            GlStateManager.color(xCoord, yCoord, zCoord);

            if (this.vboEnabled)
            {
                this.skyVBO.bindBuffer();
                GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
                GL11.glVertexPointer(3, GL11.GL_FLOAT, 12, 0L);
                this.skyVBO.drawArrays(7);
                this.skyVBO.unbindBuffer();
                GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
            }
            else
            {
                GlStateManager.callList(this.glSkyList);
            }

            GlStateManager.disableFog();
            GlStateManager.disableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            RenderHelper.disableStandardItemLighting();
            float[] floats = this.theWorld.provider.calcSunriseSunsetColors(this.theWorld.getCelestialAngle(partialTicks), partialTicks);

            if (floats != null)
            {
                GlStateManager.disableTexture2D();
                GlStateManager.shadeModel(7425);
                GlStateManager.pushMatrix();
                GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(MathHelper.sin(this.theWorld.getCelestialAngleRadians(partialTicks)) < 0.0F ? 180.0F : 0.0F, 0.0F, 0.0F, 1.0F);
                GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
                float red = floats[0];
                float green = floats[1];
                float blue = floats[2];

                if (pass != 2)
                {
                    float sunsetAnaglyphRed = (red * 30.0F + green * 59.0F + blue * 11.0F) / 100.0F;
                    float sunsetAnaglyphGreen = (red * 30.0F + green * 70.0F) / 100.0F;
                    float sunsetAnaglyphBlue = (red * 30.0F + blue * 70.0F) / 100.0F;
                    red = sunsetAnaglyphRed;
                    green = sunsetAnaglyphGreen;
                    blue = sunsetAnaglyphBlue;
                }

                worldRenderer.begin(6, DefaultVertexFormats.POSITION_COLOR);
                worldRenderer.pos(0.0, 100.0, 0.0).color(red, green, blue, floats[3]).endVertex();
                int segmentCount = 16;

                for (int index = 0; index <= 16; index++)
                {
                    float angle = index * (float) Math.PI * 2.0F / 16.0F;
                    float angleSin = MathHelper.sin(angle);
                    float angleCos = MathHelper.cos(angle);
                    worldRenderer.pos(angleSin * 120.0F, angleCos * 120.0F, -angleCos * 40.0F * floats[3])
                    .color(floats[0], floats[1], floats[2], 0.0F)
                    .endVertex();
                }

                instance.draw();
                GlStateManager.popMatrix();
                GlStateManager.shadeModel(7424);
            }

            GlStateManager.enableTexture2D();
            GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
            GlStateManager.pushMatrix();
            float colorAlpha = 1.0F - this.theWorld.getRainStrength(partialTicks);
            GlStateManager.color(1.0F, 1.0F, 1.0F, colorAlpha);
            GlStateManager.rotate(-90.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(this.theWorld.getCelestialAngle(partialTicks) * 360.0F, 1.0F, 0.0F, 0.0F);
            float x = 30.0F;
            this.renderEngine.bindTexture(locationSunPng);
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.pos(-x, 100.0, -x).tex(0.0, 0.0).endVertex();
            worldRenderer.pos(x, 100.0, -x).tex(1.0, 0.0).endVertex();
            worldRenderer.pos(x, 100.0, x).tex(1.0, 1.0).endVertex();
            worldRenderer.pos(-x, 100.0, x).tex(0.0, 1.0).endVertex();
            instance.draw();
            x = 20.0F;
            this.renderEngine.bindTexture(locationMoonPhasesPng);
            int moonPhase = this.theWorld.getMoonPhase();
            int phaseColumn = moonPhase % 4;
            int phaseRow = moonPhase / 4 % 2;
            float y = (phaseColumn + 0) / 4.0F;
            float moonMinV = (phaseRow + 0) / 2.0F;
            float moonMaxU = (phaseColumn + 1) / 4.0F;
            float moonMaxV = (phaseRow + 1) / 2.0F;
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.pos(-x, -100.0, x).tex(moonMaxU, moonMaxV).endVertex();
            worldRenderer.pos(x, -100.0, x).tex(y, moonMaxV).endVertex();
            worldRenderer.pos(x, -100.0, -x).tex(y, moonMinV).endVertex();
            worldRenderer.pos(-x, -100.0, -x).tex(moonMaxU, moonMinV).endVertex();
            instance.draw();
            GlStateManager.disableTexture2D();
            float colorRed = this.theWorld.getStarBrightness(partialTicks) * colorAlpha;

            if (colorRed > 0.0F)
            {
                GlStateManager.color(colorRed, colorRed, colorRed, colorRed);

                if (this.vboEnabled)
                {
                    this.starVBO.bindBuffer();
                    GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
                    GL11.glVertexPointer(3, GL11.GL_FLOAT, 12, 0L);
                    this.starVBO.drawArrays(7);
                    this.starVBO.unbindBuffer();
                    GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
                }
                else
                {
                    GlStateManager.callList(this.starGLCallList);
                }
            }

            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableAlpha();
            GlStateManager.enableFog();
            GlStateManager.popMatrix();
            GlStateManager.disableTexture2D();
            GlStateManager.color(0.0F, 0.0F, 0.0F);
            double heightAboveHorizon = this.mc.thePlayer.getPositionEyes(partialTicks).yCoord - this.theWorld.getHorizon();

            if (heightAboveHorizon < 0.0)
            {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0.0F, 12.0F, 0.0F);

                if (this.vboEnabled)
                {
                    this.sky2VBO.bindBuffer();
                    GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
                    GL11.glVertexPointer(3, GL11.GL_FLOAT, 12, 0L);
                    this.sky2VBO.drawArrays(7);
                    this.sky2VBO.unbindBuffer();
                    GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
                }
                else
                {
                    GlStateManager.callList(this.glSkyList2);
                }

                GlStateManager.popMatrix();
                float boxHalfSize = 1.0F;
                float boxTopY = -((float)(heightAboveHorizon + 65.0));
                float boxBottomY = -1.0F;
                y = boxTopY;
                worldRenderer.begin(7, DefaultVertexFormats.POSITION_COLOR);
                worldRenderer.pos(-1.0, y, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, y, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, -1.0, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, -1.0, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, -1.0, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, -1.0, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, y, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, y, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, -1.0, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, -1.0, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, y, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, y, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, y, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, y, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, -1.0, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, -1.0, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, -1.0, -1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(-1.0, -1.0, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, -1.0, 1.0).color(0, 0, 0, 255).endVertex();
                worldRenderer.pos(1.0, -1.0, -1.0).color(0, 0, 0, 255).endVertex();
                instance.draw();
            }

            if (this.theWorld.provider.isSkyColored())
            {
                GlStateManager.color(xCoord * 0.2F + 0.04F, yCoord * 0.2F + 0.04F, zCoord * 0.6F + 0.1F);
            }
            else
            {
                GlStateManager.color(xCoord, yCoord, zCoord);
            }

            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F, -((float)(heightAboveHorizon - 16.0)), 0.0F);
            GlStateManager.callList(this.glSkyList2);
            GlStateManager.popMatrix();
            GlStateManager.enableTexture2D();
            GlStateManager.depthMask(true);
        }
    }

    public void renderClouds(float partialTicks, int pass)
    {
        if (this.mc.theWorld.provider.isSurfaceWorld())
        {
            if (this.mc.gameSettings.shouldRenderClouds() == 2)
            {
                this.renderCloudsFancy(partialTicks, pass);
            }
            else
            {
                GlStateManager.disableCull();
                float viewEntityY = (float)(
                              this.mc.getRenderViewEntity().lastTickPosY
                              + (this.mc.getRenderViewEntity().posY - this.mc.getRenderViewEntity().lastTickPosY) * partialTicks
                          );
                int tileSize = 32;
                int halfTileCount = 8;
                Tessellator instance = Tessellator.getInstance();
                WorldRenderer worldRenderer = instance.getWorldRenderer();
                this.renderEngine.bindTexture(locationCloudsPng);
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                Vec3 vec3 = this.theWorld.getCloudColour(partialTicks);
                float xCoord = (float)vec3.xCoord;
                float yCoord = (float)vec3.yCoord;
                float zCoord = (float)vec3.zCoord;

                if (pass != 2)
                {
                    float anaglyphRed = (xCoord * 30.0F + yCoord * 59.0F + zCoord * 11.0F) / 100.0F;
                    float anaglyphGreen = (xCoord * 30.0F + yCoord * 70.0F) / 100.0F;
                    float anaglyphBlue = (xCoord * 30.0F + zCoord * 70.0F) / 100.0F;
                    xCoord = anaglyphRed;
                    yCoord = anaglyphGreen;
                    zCoord = anaglyphBlue;
                }

                float textureScale = 4.8828125E-4F;
                double cloudTicks = this.cloudTickCounter + partialTicks;
                double cloudX = this.mc.getRenderViewEntity().prevPosX
                            + (this.mc.getRenderViewEntity().posX - this.mc.getRenderViewEntity().prevPosX) * partialTicks
                            + cloudTicks * 0.03F;
                double cloudZ = this.mc.getRenderViewEntity().prevPosZ
                            + (this.mc.getRenderViewEntity().posZ - this.mc.getRenderViewEntity().prevPosZ) * partialTicks;
                int wrapCountX = MathHelper.floor_double(cloudX / 2048.0);
                int wrapCountZ = MathHelper.floor_double(cloudZ / 2048.0);
                cloudX -= wrapCountX * 2048;
                cloudZ -= wrapCountZ * 2048;
                float y = this.theWorld.provider.getCloudHeight() - viewEntityY + 0.33F;
                float textureOffsetU = (float)(cloudX * 4.8828125E-4);
                float textureOffsetV = (float)(cloudZ * 4.8828125E-4);
                worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);

                for (int index = -256; index < 256; index += 32)
                {
                    for (int tileZ = -256; tileZ < 256; tileZ += 32)
                    {
                        worldRenderer.pos(index + 0, y, tileZ + 32)
                        .tex((index + 0) * 4.8828125E-4F + textureOffsetU, (tileZ + 32) * 4.8828125E-4F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .endVertex();
                        worldRenderer.pos(index + 32, y, tileZ + 32)
                        .tex((index + 32) * 4.8828125E-4F + textureOffsetU, (tileZ + 32) * 4.8828125E-4F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .endVertex();
                        worldRenderer.pos(index + 32, y, tileZ + 0)
                        .tex((index + 32) * 4.8828125E-4F + textureOffsetU, (tileZ + 0) * 4.8828125E-4F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .endVertex();
                        worldRenderer.pos(index + 0, y, tileZ + 0)
                        .tex((index + 0) * 4.8828125E-4F + textureOffsetU, (tileZ + 0) * 4.8828125E-4F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .endVertex();
                    }
                }

                instance.draw();
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                GlStateManager.disableBlend();
                GlStateManager.enableCull();
            }
        }
    }

    public boolean hasCloudFog(double x, double y, double z, float partialTicks)
    {
        return false;
    }

    private void renderCloudsFancy(float partialTicks, int pass)
    {
        GlStateManager.disableCull();
        float viewEntityY = (float)(
                      this.mc.getRenderViewEntity().lastTickPosY
                      + (this.mc.getRenderViewEntity().posY - this.mc.getRenderViewEntity().lastTickPosY) * partialTicks
                  );
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        float cloudScale = 12.0F;
        float cloudThickness = 4.0F;
        double cloudTicks = this.cloudTickCounter + partialTicks;
        double cloudX = (
                        this.mc.getRenderViewEntity().prevPosX
                        + (this.mc.getRenderViewEntity().posX - this.mc.getRenderViewEntity().prevPosX) * partialTicks
                        + cloudTicks * 0.03F
                    )
                    / 12.0;
        double cloudZ = (
                        this.mc.getRenderViewEntity().prevPosZ
                        + (this.mc.getRenderViewEntity().posZ - this.mc.getRenderViewEntity().prevPosZ) * partialTicks
                    )
                    / 12.0
                    + 0.33F;
        float cloudY = this.theWorld.provider.getCloudHeight() - viewEntityY + 0.33F;
        int wrapCountX = MathHelper.floor_double(cloudX / 2048.0);
        int wrapCountZ = MathHelper.floor_double(cloudZ / 2048.0);
        cloudX -= wrapCountX * 2048;
        cloudZ -= wrapCountZ * 2048;
        this.renderEngine.bindTexture(locationCloudsPng);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Vec3 vec3 = this.theWorld.getCloudColour(partialTicks);
        float xCoord = (float)vec3.xCoord;
        float yCoord = (float)vec3.yCoord;
        float zCoord = (float)vec3.zCoord;

        if (pass != 2)
        {
            float anaglyphRed = (xCoord * 30.0F + yCoord * 59.0F + zCoord * 11.0F) / 100.0F;
            float anaglyphGreen = (xCoord * 30.0F + yCoord * 70.0F) / 100.0F;
            float anaglyphBlue = (xCoord * 30.0F + zCoord * 70.0F) / 100.0F;
            xCoord = anaglyphRed;
            yCoord = anaglyphGreen;
            zCoord = anaglyphBlue;
        }

        float red = xCoord * 0.9F;
        float green = yCoord * 0.9F;
        float blue = zCoord * 0.9F;
        float bottomRed = xCoord * 0.7F;
        float bottomGreen = yCoord * 0.7F;
        float bottomBlue = zCoord * 0.7F;
        float northSouthRed = xCoord * 0.8F;
        float northSouthGreen = yCoord * 0.8F;
        float northSouthBlue = zCoord * 0.8F;
        float textureScale = 0.00390625F;
        float textureOffsetU = MathHelper.floor_double(cloudX) * 0.00390625F;
        float textureOffsetV = MathHelper.floor_double(cloudZ) * 0.00390625F;
        float cloudFractionX = (float)(cloudX - MathHelper.floor_double(cloudX));
        float cloudFractionZ = (float)(cloudZ - MathHelper.floor_double(cloudZ));
        int tileSize = 8;
        int halfTileCount = 4;
        float edgeInset = 9.765625E-4F;
        GlStateManager.scale(12.0F, 1.0F, 12.0F);

        for (int index = 0; index < 2; index++)
        {
            if (index == 0)
            {
                GlStateManager.colorMask(false, false, false, false);
            }
            else
            {
                switch (pass)
                {
                    case 0:
                        GlStateManager.colorMask(false, true, true, true);
                        break;

                    case 1:
                        GlStateManager.colorMask(true, false, false, true);
                        break;

                    case 2:
                        GlStateManager.colorMask(true, true, true, true);
                }
            }

            for (int tileX = -3; tileX <= 4; tileX++)
            {
                for (int tileZ = -3; tileZ <= 4; tileZ++)
                {
                    worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
                    float tileStartX = tileX * 8;
                    float tileStartZ = tileZ * 8;
                    float tilePosX = tileStartX - cloudFractionX;
                    float tilePosZ = tileStartZ - cloudFractionZ;

                    if (cloudY > -5.0F)
                    {
                        worldRenderer.pos(tilePosX + 0.0F, cloudY + 0.0F, tilePosZ + 8.0F)
                        .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                        .color(bottomRed, bottomGreen, bottomBlue, 0.8F)
                        .normal(0.0F, -1.0F, 0.0F)
                        .endVertex();
                        worldRenderer.pos(tilePosX + 8.0F, cloudY + 0.0F, tilePosZ + 8.0F)
                        .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                        .color(bottomRed, bottomGreen, bottomBlue, 0.8F)
                        .normal(0.0F, -1.0F, 0.0F)
                        .endVertex();
                        worldRenderer.pos(tilePosX + 8.0F, cloudY + 0.0F, tilePosZ + 0.0F)
                        .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                        .color(bottomRed, bottomGreen, bottomBlue, 0.8F)
                        .normal(0.0F, -1.0F, 0.0F)
                        .endVertex();
                        worldRenderer.pos(tilePosX + 0.0F, cloudY + 0.0F, tilePosZ + 0.0F)
                        .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                        .color(bottomRed, bottomGreen, bottomBlue, 0.8F)
                        .normal(0.0F, -1.0F, 0.0F)
                        .endVertex();
                    }

                    if (cloudY <= 5.0F)
                    {
                        worldRenderer.pos(tilePosX + 0.0F, cloudY + 4.0F - 9.765625E-4F, tilePosZ + 8.0F)
                        .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .normal(0.0F, 1.0F, 0.0F)
                        .endVertex();
                        worldRenderer.pos(tilePosX + 8.0F, cloudY + 4.0F - 9.765625E-4F, tilePosZ + 8.0F)
                        .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .normal(0.0F, 1.0F, 0.0F)
                        .endVertex();
                        worldRenderer.pos(tilePosX + 8.0F, cloudY + 4.0F - 9.765625E-4F, tilePosZ + 0.0F)
                        .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .normal(0.0F, 1.0F, 0.0F)
                        .endVertex();
                        worldRenderer.pos(tilePosX + 0.0F, cloudY + 4.0F - 9.765625E-4F, tilePosZ + 0.0F)
                        .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                        .color(xCoord, yCoord, zCoord, 0.8F)
                        .normal(0.0F, 1.0F, 0.0F)
                        .endVertex();
                    }

                    if (tileX > -1)
                    {
                        for (int westSlice = 0; westSlice < 8; westSlice++)
                        {
                            worldRenderer.pos(tilePosX + westSlice + 0.0F, cloudY + 0.0F, tilePosZ + 8.0F)
                            .tex((tileStartX + westSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(-1.0F, 0.0F, 0.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + westSlice + 0.0F, cloudY + 4.0F, tilePosZ + 8.0F)
                            .tex((tileStartX + westSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(-1.0F, 0.0F, 0.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + westSlice + 0.0F, cloudY + 4.0F, tilePosZ + 0.0F)
                            .tex((tileStartX + westSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(-1.0F, 0.0F, 0.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + westSlice + 0.0F, cloudY + 0.0F, tilePosZ + 0.0F)
                            .tex((tileStartX + westSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(-1.0F, 0.0F, 0.0F)
                            .endVertex();
                        }
                    }

                    if (tileX <= 1)
                    {
                        for (int eastSlice = 0; eastSlice < 8; eastSlice++)
                        {
                            worldRenderer.pos(tilePosX + eastSlice + 1.0F - 9.765625E-4F, cloudY + 0.0F, tilePosZ + 8.0F)
                            .tex((tileStartX + eastSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(1.0F, 0.0F, 0.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + eastSlice + 1.0F - 9.765625E-4F, cloudY + 4.0F, tilePosZ + 8.0F)
                            .tex((tileStartX + eastSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 8.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(1.0F, 0.0F, 0.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + eastSlice + 1.0F - 9.765625E-4F, cloudY + 4.0F, tilePosZ + 0.0F)
                            .tex((tileStartX + eastSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(1.0F, 0.0F, 0.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + eastSlice + 1.0F - 9.765625E-4F, cloudY + 0.0F, tilePosZ + 0.0F)
                            .tex((tileStartX + eastSlice + 0.5F) * 0.00390625F + textureOffsetU, (tileStartZ + 0.0F) * 0.00390625F + textureOffsetV)
                            .color(red, green, blue, 0.8F)
                            .normal(1.0F, 0.0F, 0.0F)
                            .endVertex();
                        }
                    }

                    if (tileZ > -1)
                    {
                        for (int northSlice = 0; northSlice < 8; northSlice++)
                        {
                            worldRenderer.pos(tilePosX + 0.0F, cloudY + 4.0F, tilePosZ + northSlice + 0.0F)
                            .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + northSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, -1.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + 8.0F, cloudY + 4.0F, tilePosZ + northSlice + 0.0F)
                            .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + northSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, -1.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + 8.0F, cloudY + 0.0F, tilePosZ + northSlice + 0.0F)
                            .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + northSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, -1.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + 0.0F, cloudY + 0.0F, tilePosZ + northSlice + 0.0F)
                            .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + northSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, -1.0F)
                            .endVertex();
                        }
                    }

                    if (tileZ <= 1)
                    {
                        for (int southSlice = 0; southSlice < 8; southSlice++)
                        {
                            worldRenderer.pos(tilePosX + 0.0F, cloudY + 4.0F, tilePosZ + southSlice + 1.0F - 9.765625E-4F)
                            .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + southSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, 1.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + 8.0F, cloudY + 4.0F, tilePosZ + southSlice + 1.0F - 9.765625E-4F)
                            .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + southSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, 1.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + 8.0F, cloudY + 0.0F, tilePosZ + southSlice + 1.0F - 9.765625E-4F)
                            .tex((tileStartX + 8.0F) * 0.00390625F + textureOffsetU, (tileStartZ + southSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, 1.0F)
                            .endVertex();
                            worldRenderer.pos(tilePosX + 0.0F, cloudY + 0.0F, tilePosZ + southSlice + 1.0F - 9.765625E-4F)
                            .tex((tileStartX + 0.0F) * 0.00390625F + textureOffsetU, (tileStartZ + southSlice + 0.5F) * 0.00390625F + textureOffsetV)
                            .color(northSouthRed, northSouthGreen, northSouthBlue, 0.8F)
                            .normal(0.0F, 0.0F, 1.0F)
                            .endVertex();
                        }
                    }

                    instance.draw();
                }
            }
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
    }

    public void updateChunks(long finishTimeNano)
    {
        this.displayListEntitiesDirty = this.displayListEntitiesDirty | this.renderDispatcher.runChunkUploads(finishTimeNano);

        if (!this.chunksToUpdate.isEmpty())
        {
            Iterator<RenderChunk> iterator = this.chunksToUpdate.iterator();

            while (iterator.hasNext())
            {
                RenderChunk renderChunk = iterator.next();

                if (!this.renderDispatcher.updateChunkLater(renderChunk))
                {
                    break;
                }

                renderChunk.setNeedsUpdate(false);
                iterator.remove();
                long remainingNanos = finishTimeNano - System.nanoTime();

                if (remainingNanos < 0L)
                {
                    break;
                }
            }
        }
    }

    public void renderWorldBorder(Entity entityIn, float partialTicks)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        WorldBorder worldBorder = this.theWorld.getWorldBorder();
        double renderDistance = this.mc.gameSettings.renderDistanceChunks * 16;

        if (!(entityIn.posX < worldBorder.maxX() - renderDistance)
                || !(entityIn.posX > worldBorder.minX() + renderDistance)
                || !(entityIn.posZ < worldBorder.maxZ() - renderDistance)
                || !(entityIn.posZ > worldBorder.minZ() + renderDistance))
        {
            double borderAlpha = 1.0 - worldBorder.getClosestDistance(entityIn) / renderDistance;
            borderAlpha = Math.pow(borderAlpha, 4.0);
            double viewX = entityIn.lastTickPosX + (entityIn.posX - entityIn.lastTickPosX) * partialTicks;
            double viewY = entityIn.lastTickPosY + (entityIn.posY - entityIn.lastTickPosY) * partialTicks;
            double viewZ = entityIn.lastTickPosZ + (entityIn.posZ - entityIn.lastTickPosZ) * partialTicks;
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
            this.renderEngine.bindTexture(locationForcefieldPng);
            GlStateManager.depthMask(false);
            GlStateManager.pushMatrix();
            int id = worldBorder.getStatus().getID();
            float colorRed = (id >> 16 & 0xFF) / 255.0F;
            float colorGreen = (id >> 8 & 0xFF) / 255.0F;
            float colorBlue = (id & 0xFF) / 255.0F;
            GlStateManager.color(colorRed, colorGreen, colorBlue, (float)borderAlpha);
            GlStateManager.doPolygonOffset(-3.0F, -3.0F);
            GlStateManager.enablePolygonOffset();
            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.enableAlpha();
            GlStateManager.disableCull();
            float scrollOffset = (float)(Minecraft.getSystemTime() % 3000L) / 3000.0F;
            float baseU = 0.0F;
            float baseV = 0.0F;
            float wallTextureHeight = 128.0F;
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.setTranslation(-viewX, -viewY, -viewZ);
            double wallStart = Math.max(MathHelper.floor_double(viewZ - renderDistance), worldBorder.minZ());
            double wallEnd = Math.min(MathHelper.ceiling_double_int(viewZ + renderDistance), worldBorder.maxZ());

            if (viewX > worldBorder.maxX() - renderDistance)
            {
                float eastWallU = 0.0F;

                for (double z = wallStart; z < wallEnd; eastWallU += 0.5F)
                {
                    double eastSegmentLength = Math.min(1.0, wallEnd - z);
                    float eastSegmentU = (float)eastSegmentLength * 0.5F;
                    worldRenderer.pos(worldBorder.maxX(), 256.0, z).tex(scrollOffset + eastWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(worldBorder.maxX(), 256.0, z + eastSegmentLength).tex(scrollOffset + eastSegmentU + eastWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(worldBorder.maxX(), 0.0, z + eastSegmentLength).tex(scrollOffset + eastSegmentU + eastWallU, scrollOffset + 128.0F).endVertex();
                    worldRenderer.pos(worldBorder.maxX(), 0.0, z).tex(scrollOffset + eastWallU, scrollOffset + 128.0F).endVertex();
                    z++;
                }
            }

            if (viewX < worldBorder.minX() + renderDistance)
            {
                float westWallU = 0.0F;

                for (double westWallZ = wallStart; westWallZ < wallEnd; westWallU += 0.5F)
                {
                    double westSegmentLength = Math.min(1.0, wallEnd - westWallZ);
                    float westSegmentU = (float)westSegmentLength * 0.5F;
                    worldRenderer.pos(worldBorder.minX(), 256.0, westWallZ).tex(scrollOffset + westWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(worldBorder.minX(), 256.0, westWallZ + westSegmentLength).tex(scrollOffset + westSegmentU + westWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(worldBorder.minX(), 0.0, westWallZ + westSegmentLength).tex(scrollOffset + westSegmentU + westWallU, scrollOffset + 128.0F).endVertex();
                    worldRenderer.pos(worldBorder.minX(), 0.0, westWallZ).tex(scrollOffset + westWallU, scrollOffset + 128.0F).endVertex();
                    westWallZ++;
                }
            }

            wallStart = Math.max(MathHelper.floor_double(viewX - renderDistance), worldBorder.minX());
            wallEnd = Math.min(MathHelper.ceiling_double_int(viewX + renderDistance), worldBorder.maxX());

            if (viewZ > worldBorder.maxZ() - renderDistance)
            {
                float southWallU = 0.0F;

                for (double x = wallStart; x < wallEnd; southWallU += 0.5F)
                {
                    double southSegmentLength = Math.min(1.0, wallEnd - x);
                    float southSegmentU = (float)southSegmentLength * 0.5F;
                    worldRenderer.pos(x, 256.0, worldBorder.maxZ()).tex(scrollOffset + southWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(x + southSegmentLength, 256.0, worldBorder.maxZ()).tex(scrollOffset + southSegmentU + southWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(x + southSegmentLength, 0.0, worldBorder.maxZ()).tex(scrollOffset + southSegmentU + southWallU, scrollOffset + 128.0F).endVertex();
                    worldRenderer.pos(x, 0.0, worldBorder.maxZ()).tex(scrollOffset + southWallU, scrollOffset + 128.0F).endVertex();
                    x++;
                }
            }

            if (viewZ < worldBorder.minZ() + renderDistance)
            {
                float northWallU = 0.0F;

                for (double northWallX = wallStart; northWallX < wallEnd; northWallU += 0.5F)
                {
                    double northSegmentLength = Math.min(1.0, wallEnd - northWallX);
                    float northSegmentU = (float)northSegmentLength * 0.5F;
                    worldRenderer.pos(northWallX, 256.0, worldBorder.minZ()).tex(scrollOffset + northWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(northWallX + northSegmentLength, 256.0, worldBorder.minZ()).tex(scrollOffset + northSegmentU + northWallU, scrollOffset + 0.0F).endVertex();
                    worldRenderer.pos(northWallX + northSegmentLength, 0.0, worldBorder.minZ()).tex(scrollOffset + northSegmentU + northWallU, scrollOffset + 128.0F).endVertex();
                    worldRenderer.pos(northWallX, 0.0, worldBorder.minZ()).tex(scrollOffset + northWallU, scrollOffset + 128.0F).endVertex();
                    northWallX++;
                }
            }

            instance.draw();
            worldRenderer.setTranslation(0.0, 0.0, 0.0);
            GlStateManager.enableCull();
            GlStateManager.disableAlpha();
            GlStateManager.doPolygonOffset(0.0F, 0.0F);
            GlStateManager.disablePolygonOffset();
            GlStateManager.enableAlpha();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
            GlStateManager.depthMask(true);
        }
    }

    private void preRenderDamagedBlocks()
    {
        GlStateManager.tryBlendFuncSeparate(774, 768, 1, 0);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 0.5F);
        GlStateManager.doPolygonOffset(-3.0F, -3.0F);
        GlStateManager.enablePolygonOffset();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableAlpha();
        GlStateManager.pushMatrix();
    }

    private void postRenderDamagedBlocks()
    {
        GlStateManager.disableAlpha();
        GlStateManager.doPolygonOffset(0.0F, 0.0F);
        GlStateManager.disablePolygonOffset();
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.popMatrix();
    }

    public void drawBlockDamageTexture(Tessellator tessellatorIn, WorldRenderer worldRendererIn, Entity entityIn, float partialTicks)
    {
        double viewX = entityIn.lastTickPosX + (entityIn.posX - entityIn.lastTickPosX) * partialTicks;
        double viewY = entityIn.lastTickPosY + (entityIn.posY - entityIn.lastTickPosY) * partialTicks;
        double viewZ = entityIn.lastTickPosZ + (entityIn.posZ - entityIn.lastTickPosZ) * partialTicks;

        if (!this.damagedBlocks.isEmpty())
        {
            this.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
            this.preRenderDamagedBlocks();
            worldRendererIn.begin(7, DefaultVertexFormats.BLOCK);
            worldRendererIn.setTranslation(-viewX, -viewY, -viewZ);
            worldRendererIn.noColor();
            Iterator<DestroyBlockProgress> iterator = this.damagedBlocks.values().iterator();

            while (iterator.hasNext())
            {
                DestroyBlockProgress destroyBlockProgress = iterator.next();
                BlockPos position = destroyBlockProgress.getPosition();
                double deltaX = position.getX() - viewX;
                double deltaY = position.getY() - viewY;
                double deltaZ = position.getZ() - viewZ;
                Block block = this.theWorld.getBlockState(position).getBlock();

                if (!(block instanceof BlockChest) && !(block instanceof BlockEnderChest) && !(block instanceof BlockSign) && !(block instanceof BlockSkull))
                {
                    if (deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ > 1024.0)
                    {
                        iterator.remove();
                    }
                    else
                    {
                        IBlockState blockState = this.theWorld.getBlockState(position);

                        if (blockState.getBlock().getMaterial() != Material.air)
                        {
                            int partialBlockDamage = destroyBlockProgress.getPartialBlockDamage();
                            TextureAtlasSprite textureAtlasSprite = this.destroyBlockIcons[partialBlockDamage];
                            BlockRendererDispatcher blockRendererDispatcher = this.mc.getBlockRendererDispatcher();
                            blockRendererDispatcher.renderBlockDamage(blockState, position, textureAtlasSprite, this.theWorld);
                        }
                    }
                }
            }

            tessellatorIn.draw();
            worldRendererIn.setTranslation(0.0, 0.0, 0.0);
            this.postRenderDamagedBlocks();
        }
    }

    public void drawSelectionBox(EntityPlayer player, MovingObjectPosition movingObjectPositionIn, int execute, float partialTicks)
    {
        if (execute == 0 && movingObjectPositionIn.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
        {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color(0.0F, 0.0F, 0.0F, 0.4F);
            GL11.glLineWidth(2.0F);
            GlStateManager.disableTexture2D();
            GlStateManager.depthMask(false);
            float expandAmount = 0.002F;
            BlockPos blockPos = movingObjectPositionIn.getBlockPos();
            Block block = this.theWorld.getBlockState(blockPos).getBlock();

            if (block.getMaterial() != Material.air && this.theWorld.getWorldBorder().contains(blockPos))
            {
                block.setBlockBoundsBasedOnState(this.theWorld, blockPos);
                double playerX = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
                double playerY = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
                double playerZ = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
                drawSelectionBoundingBox(block.getSelectedBoundingBox(this.theWorld, blockPos).expand(0.002F, 0.002F, 0.002F).offset(-playerX, -playerY, -playerZ));
            }

            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
        }
    }

    public static void drawSelectionBoundingBox(AxisAlignedBB boundingBox)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(3, DefaultVertexFormats.POSITION);
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.maxZ).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ).endVertex();
        instance.draw();
        worldRenderer.begin(3, DefaultVertexFormats.POSITION);
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ).endVertex();
        instance.draw();
        worldRenderer.begin(1, DefaultVertexFormats.POSITION);
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.maxZ).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ).endVertex();
        instance.draw();
    }

    public static void drawOutlinedBoundingBox(AxisAlignedBB boundingBox, int red, int green, int blue, int alpha)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(3, DefaultVertexFormats.POSITION_COLOR);
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        instance.draw();
        worldRenderer.begin(3, DefaultVertexFormats.POSITION_COLOR);
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        instance.draw();
        worldRenderer.begin(1, DefaultVertexFormats.POSITION_COLOR);
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ)
        .color(red, green, blue, alpha)
        .endVertex();
        instance.draw();
    }

    private void markBlocksForUpdate(int x1, int y1, int z1, int x2, int y2, int z2)
    {
        this.viewFrustum.markBlocksForUpdate(x1, y1, z1, x2, y2, z2);
    }

    @Override
    public void markBlockForUpdate(BlockPos pos)
    {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        this.markBlocksForUpdate(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1);
    }

    @Override
    public void notifyLightSet(BlockPos pos)
    {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        this.markBlocksForUpdate(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1);
    }

    @Override
    public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2)
    {
        this.markBlocksForUpdate(x1 - 1, y1 - 1, z1 - 1, x2 + 1, y2 + 1, z2 + 1);
    }

    @Override
    public void playRecord(String recordName, BlockPos blockPosIn)
    {
        ISound sound = this.mapSoundPositions.get(blockPosIn);

        if (sound != null)
        {
            this.mc.getSoundHandler().stopSound(sound);
            this.mapSoundPositions.remove(blockPosIn);
        }

        if (recordName != null)
        {
            ItemRecord itemRecord = ItemRecord.getRecord(recordName);

            if (itemRecord != null)
            {
                this.mc.ingameGUI.setRecordPlayingMessage(itemRecord.getRecordNameLocal());
            }

            sound = PositionedSoundRecord.create(
                         new ResourceLocation(recordName), blockPosIn.getX(), blockPosIn.getY(), blockPosIn.getZ()
                     );
            this.mapSoundPositions.put(blockPosIn, sound);
            this.mc.getSoundHandler().playSound(sound);
        }
    }

    @Override
    public void playSound(String soundName, double x, double y, double z, float volume, float pitch)
    {
    }

    @Override
    public void playSoundToNearExcept(
        EntityPlayer except, String soundName, double x, double y, double z, float volume, float pitch
    )
    {
    }

    @Override
    public void spawnParticle(
        int particleID,
        boolean ignoreRange,
        final double xCoord,
        final double yCoord,
        final double zCoord,
        double xOffset,
        double yOffset,
        double zOffset,
        int... parameters
    )
    {
        try
        {
            this.spawnEntityFX(particleID, ignoreRange, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset, parameters);
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Exception while adding particle");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Particle being added");
            crashReportCategory.addCrashSection("ID", particleID);

            if (parameters != null)
            {
                crashReportCategory.addCrashSection("Parameters", parameters);
            }

            crashReportCategory.addCrashSectionCallable("Position", new Callable<String>()
            {
                public String call() throws Exception
                {
                    return CrashReportCategory.getCoordinateInfo(xCoord, yCoord, zCoord);
                }
            });
            throw new ReportedException(crashReport);
        }
    }

    private void spawnParticle(
        EnumParticleTypes particleIn,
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
            particleIn.getParticleID(), particleIn.getShouldIgnoreRange(), xCoord, yCoord, zCoord, xOffset, yOffset, zOffset, parameters
        );
    }

    private EntityFX spawnEntityFX(
        int particleID,
        boolean ignoreRange,
        double xCoord,
        double yCoord,
        double zCoord,
        double xOffset,
        double yOffset,
        double zOffset,
        int... parameters
    )
    {
        if (this.mc != null && this.mc.getRenderViewEntity() != null && this.mc.effectRenderer != null)
        {
            int particleSetting = this.mc.gameSettings.particleSetting;

            if (particleSetting == 1 && this.theWorld.rand.nextInt(3) == 0)
            {
                particleSetting = 2;
            }

            double deltaX = this.mc.getRenderViewEntity().posX - xCoord;
            double deltaY = this.mc.getRenderViewEntity().posY - yCoord;
            double deltaZ = this.mc.getRenderViewEntity().posZ - zCoord;

            if (ignoreRange)
            {
                return this.mc
                       .effectRenderer
                       .spawnEffectParticle(particleID, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset, parameters);
            }
            else
            {
                double maxDistance = 16.0;

                if (deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ > 256.0)
                {
                    return null;
                }
                else
                {
                    return particleSetting > 1
                           ? null
                           : this.mc
                           .effectRenderer
                           .spawnEffectParticle(particleID, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset, parameters);
                }
            }
        }
        else
        {
            return null;
        }
    }

    @Override
    public void onEntityAdded(Entity entityIn)
    {
    }

    @Override
    public void onEntityRemoved(Entity entityIn)
    {
    }

    public void deleteAllDisplayLists()
    {
    }

    @Override
    public void broadcastSound(int soundID, BlockPos pos, int data)
    {
        switch (soundID)
        {
            case 1013:
            case 1018:
                if (this.mc.getRenderViewEntity() != null)
                {
                    double deltaX = pos.getX() - this.mc.getRenderViewEntity().posX;
                    double deltaY = pos.getY() - this.mc.getRenderViewEntity().posY;
                    double deltaZ = pos.getZ() - this.mc.getRenderViewEntity().posZ;
                    double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
                    double posX = this.mc.getRenderViewEntity().posX;
                    double posY = this.mc.getRenderViewEntity().posY;
                    double posZ = this.mc.getRenderViewEntity().posZ;

                    if (distance > 0.0)
                    {
                        posX += deltaX / distance * 2.0;
                        posY += deltaY / distance * 2.0;
                        posZ += deltaZ / distance * 2.0;
                    }

                    if (soundID == 1013)
                    {
                        this.theWorld.playSound(posX, posY, posZ, "mob.wither.spawn", 1.0F, 1.0F, false);
                    }
                    else
                    {
                        this.theWorld.playSound(posX, posY, posZ, "mob.enderdragon.end", 5.0F, 1.0F, false);
                    }
                }
        }
    }

    @Override
    public void playAuxSFX(EntityPlayer player, int sfxType, BlockPos blockPosIn, int data)
    {
        Random rand = this.theWorld.rand;

        switch (sfxType)
        {
            case 1000:
                this.theWorld.playSoundAtPos(blockPosIn, "random.click", 1.0F, 1.0F, false);
                break;

            case 1001:
                this.theWorld.playSoundAtPos(blockPosIn, "random.click", 1.0F, 1.2F, false);
                break;

            case 1002:
                this.theWorld.playSoundAtPos(blockPosIn, "random.bow", 1.0F, 1.2F, false);
                break;

            case 1003:
                this.theWorld.playSoundAtPos(blockPosIn, "random.door_open", 1.0F, this.theWorld.rand.nextFloat() * 0.1F + 0.9F, false);
                break;

            case 1004:
                this.theWorld.playSoundAtPos(blockPosIn, "random.fizz", 0.5F, 2.6F + (rand.nextFloat() - rand.nextFloat()) * 0.8F, false);
                break;

            case 1005:
                if (Item.getItemById(data) instanceof ItemRecord)
                {
                    this.theWorld.playRecord(blockPosIn, "records." + ((ItemRecord)Item.getItemById(data)).recordName);
                }
                else
                {
                    this.theWorld.playRecord(blockPosIn, null);
                }

                break;

            case 1006:
                this.theWorld.playSoundAtPos(blockPosIn, "random.door_close", 1.0F, this.theWorld.rand.nextFloat() * 0.1F + 0.9F, false);
                break;

            case 1007:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.ghast.charge", 10.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1008:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.ghast.fireball", 10.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1009:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.ghast.fireball", 2.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1010:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.zombie.wood", 2.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1011:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.zombie.metal", 2.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1012:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.zombie.woodbreak", 2.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1014:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.wither.shoot", 2.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1015:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.bat.takeoff", 0.05F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1016:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.zombie.infect", 2.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1017:
                this.theWorld.playSoundAtPos(blockPosIn, "mob.zombie.unfect", 2.0F, (rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F, false);
                break;

            case 1020:
                this.theWorld.playSoundAtPos(blockPosIn, "random.anvil_break", 1.0F, this.theWorld.rand.nextFloat() * 0.1F + 0.9F, false);
                break;

            case 1021:
                this.theWorld.playSoundAtPos(blockPosIn, "random.anvil_use", 1.0F, this.theWorld.rand.nextFloat() * 0.1F + 0.9F, false);
                break;

            case 1022:
                this.theWorld.playSoundAtPos(blockPosIn, "random.anvil_land", 0.3F, this.theWorld.rand.nextFloat() * 0.1F + 0.9F, false);
                break;

            case 2000:
                int directionX = data % 3 - 1;
                int directionZ = data / 3 % 3 - 1;
                double centerX = blockPosIn.getX() + directionX * 0.6 + 0.5;
                double centerY = blockPosIn.getY() + 0.5;
                double centerZ = blockPosIn.getZ() + directionZ * 0.6 + 0.5;

                for (int index = 0; index < 10; index++)
                {
                    double particleSpeed = rand.nextDouble() * 0.2 + 0.01;
                    double xCoord = centerX + directionX * 0.01 + (rand.nextDouble() - 0.5) * directionZ * 0.5;
                    double yCoord = centerY + (rand.nextDouble() - 0.5) * 0.5;
                    double zCoord = centerZ + directionZ * 0.01 + (rand.nextDouble() - 0.5) * directionX * 0.5;
                    double xOffset = directionX * particleSpeed + rand.nextGaussian() * 0.01;
                    double yOffset = -0.03 + rand.nextGaussian() * 0.01;
                    double zOffset = directionZ * particleSpeed + rand.nextGaussian() * 0.01;
                    this.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset);
                }

                break;

            case 2001:
                Block block = Block.getBlockById(data & 4095);

                if (block.getMaterial() != Material.air)
                {
                    this.mc
                    .getSoundHandler()
                    .playSound(
                        new PositionedSoundRecord(
                            new ResourceLocation(block.stepSound.getBreakSound()),
                            (block.stepSound.getVolume() + 1.0F) / 2.0F,
                            block.stepSound.getFrequency() * 0.8F,
                            blockPosIn.getX() + 0.5F,
                            blockPosIn.getY() + 0.5F,
                            blockPosIn.getZ() + 0.5F
                        )
                    );
                }

                this.mc.effectRenderer.addBlockDestroyEffects(blockPosIn, block.getStateFromMeta(data >> 12 & 0xFF));
                break;

            case 2002:
                double x = blockPosIn.getX();
                double y = blockPosIn.getY();
                double z = blockPosIn.getZ();

                for (int crackParticleIndex = 0; crackParticleIndex < 8; crackParticleIndex++)
                {
                    this.spawnParticle(
                        EnumParticleTypes.ITEM_CRACK,
                        x,
                        y,
                        z,
                        rand.nextGaussian() * 0.15,
                        rand.nextDouble() * 0.2,
                        rand.nextGaussian() * 0.15,
                        Item.getIdFromItem(Items.potionitem),
                        data
                    );
                }

                int color = Items.potionitem.getColorFromDamage(data);
                float potionRed = (color >> 16 & 0xFF) / 255.0F;
                float potionGreen = (color >> 8 & 0xFF) / 255.0F;
                float potionBlue = (color >> 0 & 0xFF) / 255.0F;
                EnumParticleTypes particleTypes = EnumParticleTypes.SPELL;

                if (Items.potionitem.isEffectInstant(data))
                {
                    particleTypes = EnumParticleTypes.SPELL_INSTANT;
                }

                for (int spellParticleIndex = 0; spellParticleIndex < 100; spellParticleIndex++)
                {
                    double spreadSpeed = rand.nextDouble() * 4.0;
                    double spreadAngle = rand.nextDouble() * Math.PI * 2.0;
                    double spellVelocityX = Math.cos(spreadAngle) * spreadSpeed;
                    double spellVelocityY = 0.01 + rand.nextDouble() * 0.5;
                    double spellVelocityZ = Math.sin(spreadAngle) * spreadSpeed;
                    EntityFX entityFX = this.spawnEntityFX(
                                            particleTypes.getParticleID(), particleTypes.getShouldIgnoreRange(), x + spellVelocityX * 0.1, y + 0.3, z + spellVelocityZ * 0.1, spellVelocityX, spellVelocityY, spellVelocityZ
                                        );

                    if (entityFX != null)
                    {
                        float colorScale = 0.75F + rand.nextFloat() * 0.25F;
                        entityFX.setRBGColorF(potionRed * colorScale, potionGreen * colorScale, potionBlue * colorScale);
                        entityFX.multiplyVelocity((float)spreadSpeed);
                    }
                }

                this.theWorld.playSoundAtPos(blockPosIn, "game.potion.smash", 1.0F, this.theWorld.rand.nextFloat() * 0.1F + 0.9F, false);
                break;

            case 2003:
                double eyeX = blockPosIn.getX() + 0.5;
                double eyeY = blockPosIn.getY();
                double eyeZ = blockPosIn.getZ() + 0.5;

                for (int eyeCrackIndex = 0; eyeCrackIndex < 8; eyeCrackIndex++)
                {
                    this.spawnParticle(
                        EnumParticleTypes.ITEM_CRACK,
                        eyeX,
                        eyeY,
                        eyeZ,
                        rand.nextGaussian() * 0.15,
                        rand.nextDouble() * 0.2,
                        rand.nextGaussian() * 0.15,
                        Item.getIdFromItem(Items.ender_eye)
                    );
                }

                for (double portalAngle = 0.0; portalAngle < Math.PI * 2; portalAngle += Math.PI / 20)
                {
                    this.spawnParticle(
                        EnumParticleTypes.PORTAL, eyeX + Math.cos(portalAngle) * 5.0, eyeY - 0.4, eyeZ + Math.sin(portalAngle) * 5.0, Math.cos(portalAngle) * -5.0, 0.0, Math.sin(portalAngle) * -5.0
                    );
                    this.spawnParticle(
                        EnumParticleTypes.PORTAL, eyeX + Math.cos(portalAngle) * 5.0, eyeY - 0.4, eyeZ + Math.sin(portalAngle) * 5.0, Math.cos(portalAngle) * -7.0, 0.0, Math.sin(portalAngle) * -7.0
                    );
                }

                break;

            case 2004:
                for (int flameIndex = 0; flameIndex < 20; flameIndex++)
                {
                    double flameX = blockPosIn.getX() + 0.5 + (this.theWorld.rand.nextFloat() - 0.5) * 2.0;
                    double flameY = blockPosIn.getY() + 0.5 + (this.theWorld.rand.nextFloat() - 0.5) * 2.0;
                    double flameZ = blockPosIn.getZ() + 0.5 + (this.theWorld.rand.nextFloat() - 0.5) * 2.0;
                    this.theWorld.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, flameX, flameY, flameZ, 0.0, 0.0, 0.0);
                    this.theWorld.spawnParticle(EnumParticleTypes.FLAME, flameX, flameY, flameZ, 0.0, 0.0, 0.0);
                }

                break;

            case 2005:
                ItemDye.spawnBonemealParticles(this.theWorld, blockPosIn, data);
        }
    }

    @Override
    public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress)
    {
        if (progress >= 0 && progress < 10)
        {
            DestroyBlockProgress destroyBlockProgress = this.damagedBlocks.get(breakerId);

            if (destroyBlockProgress == null
                    || destroyBlockProgress.getPosition().getX() != pos.getX()
                    || destroyBlockProgress.getPosition().getY() != pos.getY()
                    || destroyBlockProgress.getPosition().getZ() != pos.getZ())
            {
                destroyBlockProgress = new DestroyBlockProgress(breakerId, pos);
                this.damagedBlocks.put(breakerId, destroyBlockProgress);
            }

            destroyBlockProgress.setPartialBlockDamage(progress);
            destroyBlockProgress.setCloudUpdateTick(this.cloudTickCounter);
        }
        else
        {
            this.damagedBlocks.remove(breakerId);
        }
    }

    public void setDisplayListEntitiesDirty()
    {
        this.displayListEntitiesDirty = true;
    }

    public void updateTileEntities(Collection<TileEntity> tileEntitiesToRemove, Collection<TileEntity> tileEntitiesToAdd)
    {
        synchronized (this.setTileEntities)
        {
            this.setTileEntities.removeAll(tileEntitiesToRemove);
            this.setTileEntities.addAll(tileEntitiesToAdd);
        }
    }

    class ContainerLocalRenderInformation
    {
        final RenderChunk renderChunk;
        final EnumFacing facing;
        final Set<EnumFacing> setFacing = EnumSet.noneOf(EnumFacing.class);
        final int counter;

        private ContainerLocalRenderInformation(RenderChunk renderChunkIn, EnumFacing facingIn, int counterIn)
        {
            this.renderChunk = renderChunkIn;
            this.facing = facingIn;
            this.counter = counterIn;
        }
    }
}
