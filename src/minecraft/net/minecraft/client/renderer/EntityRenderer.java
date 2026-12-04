package net.minecraft.client.renderer;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.MapItemRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.renderer.culling.ClippingHelperImpl;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.client.shader.ShaderLinkHelper;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MouseFilter;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.biome.BiomeGenBase;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.client.platform.Mouse;
import net.minecraft.client.platform.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL;

public class EntityRenderer implements IResourceManagerReloadListener
{
    private static final Logger logger = LogManager.getLogger();
    private static final ResourceLocation locationRainPng = new ResourceLocation("textures/environment/rain.png");
    private static final ResourceLocation locationSnowPng = new ResourceLocation("textures/environment/snow.png");
    /** The blur behind 26.3 menus: two box blurs of radius 5, across then down, like its default blurriness. */
    private static final ResourceLocation MENU_BLUR = new ResourceLocation("shaders/post/menu_blur.json");
    public static boolean anaglyphEnable;
    public static int anaglyphField;
    private Minecraft mc;
    private final IResourceManager resourceManager;
    private Random random = new Random();
    private float farPlaneDistance;
    public final ItemRenderer itemRenderer;
    private final MapItemRenderer theMapItemRenderer;
    private int rendererUpdateCount;
    private Entity pointedEntity;
    private MouseFilter mouseFilterXAxis = new MouseFilter();
    private MouseFilter mouseFilterYAxis = new MouseFilter();
    private float thirdPersonDistance = 4.0F;
    private float thirdPersonDistanceTemp = 4.0F;
    private float smoothCamYaw;
    private float smoothCamPitch;
    private float smoothCamFilterX;
    private float smoothCamFilterY;
    private float smoothCamPartialTicks;
    private float fovModifierHand;
    private float fovModifierHandPrev;
    private float bossColorModifier;
    private float bossColorModifierPrev;
    private boolean cloudFog;
    private boolean renderHand = true;
    private boolean drawBlockOutline = true;
    private long prevFrameTime = Minecraft.getSystemTime();
    private long renderEndNanoTime;
    private final DynamicTexture lightmapTexture;
    private final int[] lightmapColors;
    private final ResourceLocation locationLightMap;
    private boolean lightmapUpdateNeeded;
    private float torchFlickerX;
    private float torchFlickerDX;
    private int rainSoundCounter;
    private float[] rainXCoords = new float[1024];
    private float[] rainYCoords = new float[1024];
    private FloatBuffer fogColorBuffer = GLAllocation.createDirectFloatBuffer(16);
    private float fogColorRed;
    private float fogColorGreen;
    private float fogColorBlue;
    private float fogColor2;
    private float fogColor1;
    private int debugViewDirection = 0;
    private boolean debugView = false;
    private double cameraZoom = 1.0;
    private double cameraYaw;
    private double cameraPitch;
    private ShaderGroup theShaderGroup;
    private boolean useShader = false;
    private ShaderGroup menuBlur;
    private int frameCount = 0;

    public EntityRenderer(Minecraft mcIn, IResourceManager resourceManagerIn)
    {
        this.mc = mcIn;
        this.resourceManager = resourceManagerIn;
        this.itemRenderer = mcIn.getItemRenderer();
        this.theMapItemRenderer = new MapItemRenderer(mcIn.getTextureManager());
        this.lightmapTexture = new DynamicTexture(16, 16);
        this.locationLightMap = mcIn.getTextureManager().getDynamicTextureLocation("lightMap", this.lightmapTexture);
        this.lightmapColors = this.lightmapTexture.getTextureData();
        this.theShaderGroup = null;

        for (int index = 0; index < 32; index++)
        {
            for (int gridX = 0; gridX < 32; gridX++)
            {
                float offsetX = gridX - 16;
                float offsetZ = index - 16;
                float centerDistance = MathHelper.sqrt_float(offsetX * offsetX + offsetZ * offsetZ);
                this.rainXCoords[index << 5 | gridX] = -offsetZ / centerDistance;
                this.rainYCoords[index << 5 | gridX] = offsetX / centerDistance;
            }
        }
    }

    public boolean isShaderActive()
    {
        return OpenGlHelper.shadersSupported && this.theShaderGroup != null;
    }

    public void stopUseShader()
    {
        if (this.theShaderGroup != null)
        {
            this.theShaderGroup.deleteShaderGroup();
        }

        this.theShaderGroup = null;
    }

    public void switchUseShader()
    {
        this.useShader = !this.useShader;
    }

    public void loadEntityShader(Entity entityIn)
    {
        if (OpenGlHelper.shadersSupported)
        {
            if (this.theShaderGroup != null)
            {
                this.theShaderGroup.deleteShaderGroup();
            }

            this.theShaderGroup = null;

            if (entityIn instanceof EntityCreeper)
            {
                this.loadShader(new ResourceLocation("shaders/post/creeper.json"));
            }
            else if (entityIn instanceof EntitySpider)
            {
                this.loadShader(new ResourceLocation("shaders/post/spider.json"));
            }
            else if (entityIn instanceof EntityEnderman)
            {
                this.loadShader(new ResourceLocation("shaders/post/invert.json"));
            }
        }
    }

    private void loadShader(ResourceLocation resourceLocationIn)
    {
        this.theShaderGroup = this.createShaderGroup(resourceLocationIn);
        this.useShader = this.theShaderGroup != null;
    }

    /**
     * Load a post-processing shader that works on the game's framebuffer, sized to the window.
     *
     * Parameters:
     *     Mandatory:
     *         - location (ResourceLocation): The shader's json, e.g. shaders/post/menu_blur.json.
     * Returns:
     *     ShaderGroup: The shader, or null when a resource pack breaks it; the failure is logged and the game goes
     *     on without the effect.
     */
    private ShaderGroup createShaderGroup(ResourceLocation location)
    {
        if (ShaderLinkHelper.getStaticShaderLinkHelper() == null)
        {
            ShaderLinkHelper.setNewStaticShaderLinkHelper();
        }

        try
        {
            ShaderGroup shaderGroup = new ShaderGroup(this.mc.getTextureManager(), this.resourceManager, this.mc.getFramebuffer(), location);
            shaderGroup.createBindFramebuffers(this.mc.displayWidth, this.mc.displayHeight);
            return shaderGroup;
        }
        catch (IOException | JsonSyntaxException loadError)
        {
            logger.warn("Failed to load shader: " + location, loadError);
            return null;
        }
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager)
    {
        if (this.theShaderGroup != null)
        {
            this.theShaderGroup.deleteShaderGroup();
        }

        if (this.menuBlur != null)
        {
            this.menuBlur.deleteShaderGroup();
        }

        this.theShaderGroup = null;
        this.menuBlur = OpenGlHelper.shadersSupported ? this.createShaderGroup(MENU_BLUR) : null;
        this.loadEntityShader(this.mc.getRenderViewEntity());
    }

    /**
     * Blur everything drawn so far this frame, as 26.3 does behind its menus, then set the GUI up again so the menu
     * draws on top. Without shaders or framebuffers it leaves the picture sharp.
     */
    public void blurMenuBackground()
    {
        if (this.menuBlur == null || !OpenGlHelper.isFramebufferEnabled())
        {
            return;
        }

        GlStateManager.matrixMode(5890);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        this.menuBlur.loadShaderGroup(0.0F);
        GlStateManager.popMatrix();
        this.mc.getFramebuffer().bindFramebuffer(true);
        this.setupOverlayRendering();
        // The blur passes turn these off; menus expect them on.
        GlStateManager.enableAlpha();
        GlStateManager.enableDepth();
    }

    public void updateRenderer()
    {
        if (OpenGlHelper.shadersSupported && ShaderLinkHelper.getStaticShaderLinkHelper() == null)
        {
            ShaderLinkHelper.setNewStaticShaderLinkHelper();
        }

        this.updateFovModifierHand();
        this.updateTorchFlicker();
        this.fogColor2 = this.fogColor1;
        this.thirdPersonDistanceTemp = this.thirdPersonDistance;

        if (this.mc.gameSettings.smoothCamera)
        {
            float adjustedSensitivity = this.mc.gameSettings.mouseSensitivity * 0.6F + 0.2F;
            float sensitivityFactor = adjustedSensitivity * adjustedSensitivity * adjustedSensitivity * 8.0F;
            this.smoothCamFilterX = this.mouseFilterXAxis.smooth(this.smoothCamYaw, 0.05F * sensitivityFactor);
            this.smoothCamFilterY = this.mouseFilterYAxis.smooth(this.smoothCamPitch, 0.05F * sensitivityFactor);
            this.smoothCamPartialTicks = 0.0F;
            this.smoothCamYaw = 0.0F;
            this.smoothCamPitch = 0.0F;
        }
        else
        {
            this.smoothCamFilterX = 0.0F;
            this.smoothCamFilterY = 0.0F;
            this.mouseFilterXAxis.reset();
            this.mouseFilterYAxis.reset();
        }

        if (this.mc.getRenderViewEntity() == null)
        {
            this.mc.setRenderViewEntity(this.mc.thePlayer);
        }

        float lightBrightness = this.mc.theWorld.getLightBrightness(new BlockPos(this.mc.getRenderViewEntity()));
        float renderDistanceFactor = this.mc.gameSettings.renderDistanceChunks / 32.0F;
        float targetFogBrightness = lightBrightness * (1.0F - renderDistanceFactor) + renderDistanceFactor;
        this.fogColor1 = this.fogColor1 + (targetFogBrightness - this.fogColor1) * 0.1F;
        this.rendererUpdateCount++;
        this.itemRenderer.updateEquippedItem();
        this.addRainParticles();
        this.bossColorModifierPrev = this.bossColorModifier;

        if (BossStatus.hasColorModifier)
        {
            this.bossColorModifier += 0.05F;

            if (this.bossColorModifier > 1.0F)
            {
                this.bossColorModifier = 1.0F;
            }

            BossStatus.hasColorModifier = false;
        }
        else if (this.bossColorModifier > 0.0F)
        {
            this.bossColorModifier -= 0.0125F;
        }
    }

    public ShaderGroup getShaderGroup()
    {
        return this.theShaderGroup;
    }

    public void updateShaderGroupSize(int width, int height)
    {
        if (OpenGlHelper.shadersSupported)
        {
            if (this.theShaderGroup != null)
            {
                this.theShaderGroup.createBindFramebuffers(width, height);
            }

            if (this.menuBlur != null)
            {
                this.menuBlur.createBindFramebuffers(width, height);
            }

            this.mc.renderGlobal.createBindEntityOutlineFbs(width, height);
        }
    }

    public void getMouseOver(float partialTicks)
    {
        Entity renderViewEntity = this.mc.getRenderViewEntity();

        if (renderViewEntity != null)
        {
            if (this.mc.theWorld != null)
            {
                this.mc.mcProfiler.startSection("pick");
                this.mc.pointedEntity = null;
                double blockReachDistance = this.mc.playerController.getBlockReachDistance();
                this.mc.objectMouseOver = renderViewEntity.rayTrace(blockReachDistance, partialTicks);
                double blockHitDistance = blockReachDistance;
                Vec3 vec3 = renderViewEntity.getPositionEyes(partialTicks);
                boolean isReachLimited = false;
                int entityReachLimit = 3;

                if (this.mc.playerController.extendedReach())
                {
                    blockReachDistance = 6.0;
                    blockHitDistance = 6.0;
                }
                else
                {
                    if (blockHitDistance > 3.0)
                    {
                        isReachLimited = true;
                    }

                    blockReachDistance = blockHitDistance;
                }

                if (this.mc.objectMouseOver != null)
                {
                    blockHitDistance = this.mc.objectMouseOver.hitVec.distanceTo(vec3);
                }

                Vec3 vec31 = renderViewEntity.getLook(partialTicks);
                Vec3 vec32 = vec3.addVector(vec31.xCoord * blockReachDistance, vec31.yCoord * blockReachDistance, vec31.zCoord * blockReachDistance);
                this.pointedEntity = null;
                Vec3 vec33 = null;
                float x = 1.0F;
                List<Entity> entitiesInAABBexcluding = this.mc
                                    .theWorld
                                    .getEntitiesInAABBexcluding(
                                        renderViewEntity,
                                        renderViewEntity.getEntityBoundingBox().addCoord(vec31.xCoord * blockReachDistance, vec31.yCoord * blockReachDistance, vec31.zCoord * blockReachDistance).expand(x, x, x),
                                        Predicates.and(EntitySelectors.NOT_SPECTATING, new Predicate<Entity>()
                                        {
                                            public boolean apply(Entity p_apply_1_)
                                            {
                                                return p_apply_1_.canBeCollidedWith();
                                            }
                                        })
                                    );
                double closestEntityDistance = blockHitDistance;

                for (int index = 0; index < entitiesInAABBexcluding.size(); index++)
                {
                    Entity candidateEntity = entitiesInAABBexcluding.get(index);
                    float collisionBorderSize = candidateEntity.getCollisionBorderSize();
                    AxisAlignedBB axisAlignedBB = candidateEntity.getEntityBoundingBox().expand(collisionBorderSize, collisionBorderSize, collisionBorderSize);
                    MovingObjectPosition movingObjectPosition = axisAlignedBB.calculateIntercept(vec3, vec32);

                    if (axisAlignedBB.isVecInside(vec3))
                    {
                        if (closestEntityDistance >= 0.0)
                        {
                            this.pointedEntity = candidateEntity;
                            vec33 = movingObjectPosition == null ? vec3 : movingObjectPosition.hitVec;
                            closestEntityDistance = 0.0;
                        }
                    }
                    else if (movingObjectPosition != null)
                    {
                        double interceptDistance = vec3.distanceTo(movingObjectPosition.hitVec);

                        if (interceptDistance < closestEntityDistance || closestEntityDistance == 0.0)
                        {
                            if (candidateEntity == renderViewEntity.ridingEntity)
                            {
                                if (closestEntityDistance == 0.0)
                                {
                                    this.pointedEntity = candidateEntity;
                                    vec33 = movingObjectPosition.hitVec;
                                }
                            }
                            else
                            {
                                this.pointedEntity = candidateEntity;
                                vec33 = movingObjectPosition.hitVec;
                                closestEntityDistance = interceptDistance;
                            }
                        }
                    }
                }

                if (this.pointedEntity != null && isReachLimited && vec3.distanceTo(vec33) > 3.0)
                {
                    this.pointedEntity = null;
                    this.mc.objectMouseOver = new MovingObjectPosition(MovingObjectPosition.MovingObjectType.MISS, vec33, null, new BlockPos(vec33));
                }

                if (this.pointedEntity != null && (closestEntityDistance < blockHitDistance || this.mc.objectMouseOver == null))
                {
                    this.mc.objectMouseOver = new MovingObjectPosition(this.pointedEntity, vec33);

                    if (this.pointedEntity instanceof EntityLivingBase || this.pointedEntity instanceof EntityItemFrame)
                    {
                        this.mc.pointedEntity = this.pointedEntity;
                    }
                }

                this.mc.mcProfiler.endSection();
            }
        }
    }

    private void updateFovModifierHand()
    {
        float targetFovModifier = 1.0F;

        if (this.mc.getRenderViewEntity() instanceof AbstractClientPlayer)
        {
            AbstractClientPlayer abstractClientPlayer = (AbstractClientPlayer)this.mc.getRenderViewEntity();
            targetFovModifier = abstractClientPlayer.getFovModifier();
        }

        this.fovModifierHandPrev = this.fovModifierHand;
        this.fovModifierHand = this.fovModifierHand + (targetFovModifier - this.fovModifierHand) * 0.5F;

        if (this.fovModifierHand > 1.5F)
        {
            this.fovModifierHand = 1.5F;
        }

        if (this.fovModifierHand < 0.1F)
        {
            this.fovModifierHand = 0.1F;
        }
    }

    private float getFOVModifier(float partialTicks, boolean useFOVSetting)
    {
        if (this.debugView)
        {
            return 90.0F;
        }

        Entity renderViewEntity = this.mc.getRenderViewEntity();
        float fov = 70.0F;

        if (useFOVSetting)
        {
            fov = this.mc.gameSettings.fovSetting;
            fov *= this.fovModifierHandPrev + (this.fovModifierHand - this.fovModifierHandPrev) * partialTicks;
        }

        if (renderViewEntity instanceof EntityLivingBase && ((EntityLivingBase)renderViewEntity).getHealth() <= 0.0F)
        {
            float deathTicks = ((EntityLivingBase)renderViewEntity).deathTime + partialTicks;
            fov /= (1.0F - 500.0F / (deathTicks + 500.0F)) * 2.0F + 1.0F;
        }

        Block blockAtEntityViewpoint = ActiveRenderInfo.getBlockAtEntityViewpoint(this.mc.theWorld, renderViewEntity, partialTicks);

        if (blockAtEntityViewpoint.getMaterial() == Material.water)
        {
            fov = fov * 60.0F / 70.0F;
        }

        return fov;
    }

    private void hurtCameraEffect(float partialTicks)
    {
        if (this.mc.getRenderViewEntity() instanceof EntityLivingBase)
        {
            EntityLivingBase entityLivingBase = (EntityLivingBase)this.mc.getRenderViewEntity();
            float hurtIntensity = entityLivingBase.hurtTime - partialTicks;

            if (entityLivingBase.getHealth() <= 0.0F)
            {
                float deathTicks = entityLivingBase.deathTime + partialTicks;
                GlStateManager.rotate(40.0F - 8000.0F / (deathTicks + 200.0F), 0.0F, 0.0F, 1.0F);
            }

            if (hurtIntensity < 0.0F)
            {
                return;
            }

            hurtIntensity /= entityLivingBase.maxHurtTime;
            hurtIntensity = MathHelper.sin(hurtIntensity * hurtIntensity * hurtIntensity * hurtIntensity * (float) Math.PI);
            float attackedAtYaw = entityLivingBase.attackedAtYaw;
            GlStateManager.rotate(-attackedAtYaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(-hurtIntensity * 14.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.rotate(attackedAtYaw, 0.0F, 1.0F, 0.0F);
        }
    }

    private void setupViewBobbing(float partialTicks)
    {
        if (this.mc.getRenderViewEntity() instanceof EntityPlayer)
        {
            EntityPlayer entityPlayer = (EntityPlayer)this.mc.getRenderViewEntity();
            float walkedDelta = entityPlayer.distanceWalkedModified - entityPlayer.prevDistanceWalkedModified;
            float walkedDistance = -(entityPlayer.distanceWalkedModified + walkedDelta * partialTicks);
            float bobbingAmount = entityPlayer.prevCameraYaw + (entityPlayer.cameraYaw - entityPlayer.prevCameraYaw) * partialTicks;
            float angle = entityPlayer.prevCameraPitch + (entityPlayer.cameraPitch - entityPlayer.prevCameraPitch) * partialTicks;
            GlStateManager.translate(
                MathHelper.sin(walkedDistance * (float) Math.PI) * bobbingAmount * 0.5F, -Math.abs(MathHelper.cos(walkedDistance * (float) Math.PI) * bobbingAmount), 0.0F
            );
            GlStateManager.rotate(MathHelper.sin(walkedDistance * (float) Math.PI) * bobbingAmount * 3.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.rotate(Math.abs(MathHelper.cos(walkedDistance * (float) Math.PI - 0.2F) * bobbingAmount) * 5.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(angle, 1.0F, 0.0F, 0.0F);
        }
    }

    private void orientCamera(float partialTicks)
    {
        Entity renderViewEntity = this.mc.getRenderViewEntity();
        float eyeHeight = renderViewEntity.getEyeHeight();
        double x = renderViewEntity.prevPosX + (renderViewEntity.posX - renderViewEntity.prevPosX) * partialTicks;
        double y = renderViewEntity.prevPosY + (renderViewEntity.posY - renderViewEntity.prevPosY) * partialTicks + eyeHeight;
        double z = renderViewEntity.prevPosZ + (renderViewEntity.posZ - renderViewEntity.prevPosZ) * partialTicks;

        if (renderViewEntity instanceof EntityLivingBase && ((EntityLivingBase)renderViewEntity).isPlayerSleeping())
        {
            eyeHeight = (float)(eyeHeight + 1.0);
            GlStateManager.translate(0.0F, 0.3F, 0.0F);

            if (!this.mc.gameSettings.debugCamEnable)
            {
                BlockPos blockPos = new BlockPos(renderViewEntity);
                IBlockState blockState = this.mc.theWorld.getBlockState(blockPos);
                Block block = blockState.getBlock();

                if (block == Blocks.bed)
                {
                    int horizontalIndex = blockState.getValue(BlockBed.FACING).getHorizontalIndex();
                    GlStateManager.rotate(horizontalIndex * 90, 0.0F, 1.0F, 0.0F);
                }

                GlStateManager.rotate(renderViewEntity.prevRotationYaw + (renderViewEntity.rotationYaw - renderViewEntity.prevRotationYaw) * partialTicks + 180.0F, 0.0F, -1.0F, 0.0F);
                GlStateManager.rotate(renderViewEntity.prevRotationPitch + (renderViewEntity.rotationPitch - renderViewEntity.prevRotationPitch) * partialTicks, -1.0F, 0.0F, 0.0F);
            }
        }
        else if (this.mc.gameSettings.thirdPersonView > 0)
        {
            double cameraDistance = this.thirdPersonDistanceTemp + (this.thirdPersonDistance - this.thirdPersonDistanceTemp) * partialTicks;

            if (this.mc.gameSettings.debugCamEnable)
            {
                GlStateManager.translate(0.0F, 0.0F, (float)(-cameraDistance));
            }
            else
            {
                float rotationYaw = renderViewEntity.rotationYaw;
                float rotationPitch = renderViewEntity.rotationPitch;

                if (this.mc.gameSettings.thirdPersonView == 2)
                {
                    rotationPitch += 180.0F;
                }

                double cameraOffsetX = -MathHelper.sin(rotationYaw / 180.0F * (float) Math.PI) * MathHelper.cos(rotationPitch / 180.0F * (float) Math.PI) * cameraDistance;
                double cameraOffsetZ = MathHelper.cos(rotationYaw / 180.0F * (float) Math.PI) * MathHelper.cos(rotationPitch / 180.0F * (float) Math.PI) * cameraDistance;
                double cameraOffsetY = -MathHelper.sin(rotationPitch / 180.0F * (float) Math.PI) * cameraDistance;

                for (int index = 0; index < 8; index++)
                {
                    float cornerOffsetX = (index & 1) * 2 - 1;
                    float cornerOffsetY = (index >> 1 & 1) * 2 - 1;
                    float cornerOffsetZ = (index >> 2 & 1) * 2 - 1;
                    cornerOffsetX *= 0.1F;
                    cornerOffsetY *= 0.1F;
                    cornerOffsetZ *= 0.1F;
                    MovingObjectPosition movingObjectPosition = this.mc
                        .theWorld
                        .rayTraceBlocks(new Vec3(x + cornerOffsetX, y + cornerOffsetY, z + cornerOffsetZ), new Vec3(x - cameraOffsetX + cornerOffsetX + cornerOffsetZ, y - cameraOffsetY + cornerOffsetY, z - cameraOffsetZ + cornerOffsetZ));

                    if (movingObjectPosition != null)
                    {
                        double hitDistance = movingObjectPosition.hitVec.distanceTo(new Vec3(x, y, z));

                        if (hitDistance < cameraDistance)
                        {
                            cameraDistance = hitDistance;
                        }
                    }
                }

                if (this.mc.gameSettings.thirdPersonView == 2)
                {
                    GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
                }

                GlStateManager.rotate(renderViewEntity.rotationPitch - rotationPitch, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(renderViewEntity.rotationYaw - rotationYaw, 0.0F, 1.0F, 0.0F);
                GlStateManager.translate(0.0F, 0.0F, (float)(-cameraDistance));
                GlStateManager.rotate(rotationYaw - renderViewEntity.rotationYaw, 0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(rotationPitch - renderViewEntity.rotationPitch, 1.0F, 0.0F, 0.0F);
            }
        }
        else
        {
            GlStateManager.translate(0.0F, 0.0F, -0.1F);
        }

        if (!this.mc.gameSettings.debugCamEnable)
        {
            GlStateManager.rotate(renderViewEntity.prevRotationPitch + (renderViewEntity.rotationPitch - renderViewEntity.prevRotationPitch) * partialTicks, 1.0F, 0.0F, 0.0F);

            if (renderViewEntity instanceof EntityAnimal)
            {
                EntityAnimal entityAnimal = (EntityAnimal)renderViewEntity;
                GlStateManager.rotate(
                    entityAnimal.prevRotationYawHead + (entityAnimal.rotationYawHead - entityAnimal.prevRotationYawHead) * partialTicks + 180.0F, 0.0F, 1.0F, 0.0F
                );
            }
            else
            {
                GlStateManager.rotate(renderViewEntity.prevRotationYaw + (renderViewEntity.rotationYaw - renderViewEntity.prevRotationYaw) * partialTicks + 180.0F, 0.0F, 1.0F, 0.0F);
            }
        }

        GlStateManager.translate(0.0F, -eyeHeight, 0.0F);
        x = renderViewEntity.prevPosX + (renderViewEntity.posX - renderViewEntity.prevPosX) * partialTicks;
        y = renderViewEntity.prevPosY + (renderViewEntity.posY - renderViewEntity.prevPosY) * partialTicks + eyeHeight;
        z = renderViewEntity.prevPosZ + (renderViewEntity.posZ - renderViewEntity.prevPosZ) * partialTicks;
        this.cloudFog = this.mc.renderGlobal.hasCloudFog(x, y, z, partialTicks);
    }

    private void setupCameraTransform(float partialTicks, int pass)
    {
        this.farPlaneDistance = this.mc.gameSettings.renderDistanceChunks * 16;
        GlStateManager.matrixMode(5889);
        GlStateManager.loadIdentity();
        float anaglyphEyeOffset = 0.07F;

        if (this.mc.gameSettings.anaglyph)
        {
            GlStateManager.translate(-(pass * 2 - 1) * anaglyphEyeOffset, 0.0F, 0.0F);
        }

        if (this.cameraZoom != 1.0)
        {
            GlStateManager.translate((float)this.cameraYaw, (float)(-this.cameraPitch), 0.0F);
            GlStateManager.scale(this.cameraZoom, this.cameraZoom, 1.0);
        }

        GlStateManager.perspective(
            this.getFOVModifier(partialTicks, true),
            (float)this.mc.displayWidth / this.mc.displayHeight,
            0.05F,
            this.farPlaneDistance * MathHelper.SQRT_2
        );
        GlStateManager.matrixMode(5888);
        GlStateManager.loadIdentity();

        if (this.mc.gameSettings.anaglyph)
        {
            GlStateManager.translate((pass * 2 - 1) * 0.1F, 0.0F, 0.0F);
        }

        this.hurtCameraEffect(partialTicks);

        if (this.mc.gameSettings.viewBobbing)
        {
            this.setupViewBobbing(partialTicks);
        }

        float portalTime = this.mc.thePlayer.prevTimeInPortal
                   + (this.mc.thePlayer.timeInPortal - this.mc.thePlayer.prevTimeInPortal) * partialTicks;

        if (portalTime > 0.0F)
        {
            int wobbleSpeed = 20;

            if (this.mc.thePlayer.isPotionActive(Potion.confusion))
            {
                wobbleSpeed = 7;
            }

            float wobbleScale = 5.0F / (portalTime * portalTime + 5.0F) - portalTime * 0.04F;
            wobbleScale *= wobbleScale;
            GlStateManager.rotate((this.rendererUpdateCount + partialTicks) * wobbleSpeed, 0.0F, 1.0F, 1.0F);
            GlStateManager.scale(1.0F / wobbleScale, 1.0F, 1.0F);
            GlStateManager.rotate(-(this.rendererUpdateCount + partialTicks) * wobbleSpeed, 0.0F, 1.0F, 1.0F);
        }

        this.orientCamera(partialTicks);

        if (this.debugView)
        {
            switch (this.debugViewDirection)
            {
                case 0:
                    GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
                    break;

                case 1:
                    GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
                    break;

                case 2:
                    GlStateManager.rotate(-90.0F, 0.0F, 1.0F, 0.0F);
                    break;

                case 3:
                    GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                    break;

                case 4:
                    GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            }
        }
    }

    private void renderHand(float partialTicks, int xOffset)
    {
        if (!this.debugView)
        {
            GlStateManager.matrixMode(5889);
            GlStateManager.loadIdentity();
            float anaglyphEyeOffset = 0.07F;

            if (this.mc.gameSettings.anaglyph)
            {
                GlStateManager.translate(-(xOffset * 2 - 1) * anaglyphEyeOffset, 0.0F, 0.0F);
            }

            GlStateManager.perspective(
                this.getFOVModifier(partialTicks, false), (float)this.mc.displayWidth / this.mc.displayHeight, 0.05F, this.farPlaneDistance * 2.0F
            );
            GlStateManager.matrixMode(5888);
            GlStateManager.loadIdentity();

            if (this.mc.gameSettings.anaglyph)
            {
                GlStateManager.translate((xOffset * 2 - 1) * 0.1F, 0.0F, 0.0F);
            }

            GlStateManager.pushMatrix();
            this.hurtCameraEffect(partialTicks);

            if (this.mc.gameSettings.viewBobbing)
            {
                this.setupViewBobbing(partialTicks);
            }

            boolean isSleeping = this.mc.getRenderViewEntity() instanceof EntityLivingBase
                           && ((EntityLivingBase)this.mc.getRenderViewEntity()).isPlayerSleeping();

            if (this.mc.gameSettings.thirdPersonView == 0
                    && !isSleeping
                    && !this.mc.gameSettings.hideGUI
                    && !this.mc.playerController.isSpectator())
            {
                this.enableLightmap();
                this.itemRenderer.renderItemInFirstPerson(partialTicks);
                this.disableLightmap();
            }

            GlStateManager.popMatrix();

            if (this.mc.gameSettings.thirdPersonView == 0 && !isSleeping)
            {
                this.itemRenderer.renderOverlays(partialTicks);
                this.hurtCameraEffect(partialTicks);
            }

            if (this.mc.gameSettings.viewBobbing)
            {
                this.setupViewBobbing(partialTicks);
            }
        }
    }

    public void disableLightmap()
    {
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

    public void enableLightmap()
    {
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.matrixMode(5890);
        GlStateManager.loadIdentity();
        float x = 0.00390625F;
        GlStateManager.scale(x, x, x);
        GlStateManager.translate(8.0F, 8.0F, 8.0F);
        GlStateManager.matrixMode(5888);
        this.mc.getTextureManager().bindTexture(this.locationLightMap);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

    private void updateTorchFlicker()
    {
        this.torchFlickerDX = (float)(this.torchFlickerDX + (Math.random() - Math.random()) * Math.random() * Math.random());
        this.torchFlickerDX = (float)(this.torchFlickerDX * 0.9);
        this.torchFlickerX = this.torchFlickerX + (this.torchFlickerDX - this.torchFlickerX) * 1.0F;
        this.lightmapUpdateNeeded = true;
    }

    private void updateLightmap(float partialTicks)
    {
        if (this.lightmapUpdateNeeded)
        {
            this.mc.mcProfiler.startSection("lightTex");
            World theWorld = this.mc.theWorld;

            if (theWorld != null)
            {
                float sunBrightness = theWorld.getSunBrightness(1.0F);
                float skyBrightnessFactor = sunBrightness * 0.95F + 0.05F;

                for (int index = 0; index < 256; index++)
                {
                    float skyLightBrightness = theWorld.provider.getLightBrightnessTable()[index / 16] * skyBrightnessFactor;
                    float blockLightBrightness = theWorld.provider.getLightBrightnessTable()[index % 16] * (this.torchFlickerX * 0.1F + 1.5F);

                    if (theWorld.getLastLightningBolt() > 0)
                    {
                        skyLightBrightness = theWorld.provider.getLightBrightnessTable()[index / 16];
                    }

                    float skyRed = skyLightBrightness * (sunBrightness * 0.65F + 0.35F);
                    float skyGreen = skyLightBrightness * (sunBrightness * 0.65F + 0.35F);
                    float skyBlue = skyLightBrightness;
                    float blockRed = blockLightBrightness;
                    float blockGreen = blockLightBrightness * ((blockLightBrightness * 0.6F + 0.4F) * 0.6F + 0.4F);
                    float blockBlue = blockLightBrightness * (blockLightBrightness * blockLightBrightness * 0.6F + 0.4F);
                    float lightRed = skyRed + blockRed;
                    float lightGreen = skyGreen + blockGreen;
                    float lightBlue = skyBlue + blockBlue;
                    lightRed = lightRed * 0.96F + 0.03F;
                    lightGreen = lightGreen * 0.96F + 0.03F;
                    lightBlue = lightBlue * 0.96F + 0.03F;

                    if (this.bossColorModifier > 0.0F)
                    {
                        float interpolatedBossModifier = this.bossColorModifierPrev + (this.bossColorModifier - this.bossColorModifierPrev) * partialTicks;
                        lightRed = lightRed * (1.0F - interpolatedBossModifier) + lightRed * 0.7F * interpolatedBossModifier;
                        lightGreen = lightGreen * (1.0F - interpolatedBossModifier) + lightGreen * 0.6F * interpolatedBossModifier;
                        lightBlue = lightBlue * (1.0F - interpolatedBossModifier) + lightBlue * 0.6F * interpolatedBossModifier;
                    }

                    if (theWorld.provider.getDimensionId() == 1)
                    {
                        lightRed = 0.22F + blockRed * 0.75F;
                        lightGreen = 0.28F + blockGreen * 0.75F;
                        lightBlue = 0.25F + blockBlue * 0.75F;
                    }

                    if (this.mc.thePlayer.isPotionActive(Potion.nightVision))
                    {
                        float nightVisionBrightness = this.getNightVisionBrightness(this.mc.thePlayer, partialTicks);
                        float nightVisionBoost = 1.0F / lightRed;

                        if (nightVisionBoost > 1.0F / lightGreen)
                        {
                            nightVisionBoost = 1.0F / lightGreen;
                        }

                        if (nightVisionBoost > 1.0F / lightBlue)
                        {
                            nightVisionBoost = 1.0F / lightBlue;
                        }

                        lightRed = lightRed * (1.0F - nightVisionBrightness) + lightRed * nightVisionBoost * nightVisionBrightness;
                        lightGreen = lightGreen * (1.0F - nightVisionBrightness) + lightGreen * nightVisionBoost * nightVisionBrightness;
                        lightBlue = lightBlue * (1.0F - nightVisionBrightness) + lightBlue * nightVisionBoost * nightVisionBrightness;
                    }

                    if (lightRed > 1.0F)
                    {
                        lightRed = 1.0F;
                    }

                    if (lightGreen > 1.0F)
                    {
                        lightGreen = 1.0F;
                    }

                    if (lightBlue > 1.0F)
                    {
                        lightBlue = 1.0F;
                    }

                    float gammaSetting = this.mc.gameSettings.gammaSetting;
                    float gammaRed = 1.0F - lightRed;
                    float gammaGreen = 1.0F - lightGreen;
                    float gammaBlue = 1.0F - lightBlue;
                    gammaRed = 1.0F - gammaRed * gammaRed * gammaRed * gammaRed;
                    gammaGreen = 1.0F - gammaGreen * gammaGreen * gammaGreen * gammaGreen;
                    gammaBlue = 1.0F - gammaBlue * gammaBlue * gammaBlue * gammaBlue;
                    lightRed = lightRed * (1.0F - gammaSetting) + gammaRed * gammaSetting;
                    lightGreen = lightGreen * (1.0F - gammaSetting) + gammaGreen * gammaSetting;
                    lightBlue = lightBlue * (1.0F - gammaSetting) + gammaBlue * gammaSetting;
                    lightRed = lightRed * 0.96F + 0.03F;
                    lightGreen = lightGreen * 0.96F + 0.03F;
                    lightBlue = lightBlue * 0.96F + 0.03F;

                    if (lightRed > 1.0F)
                    {
                        lightRed = 1.0F;
                    }

                    if (lightGreen > 1.0F)
                    {
                        lightGreen = 1.0F;
                    }

                    if (lightBlue > 1.0F)
                    {
                        lightBlue = 1.0F;
                    }

                    if (lightRed < 0.0F)
                    {
                        lightRed = 0.0F;
                    }

                    if (lightGreen < 0.0F)
                    {
                        lightGreen = 0.0F;
                    }

                    if (lightBlue < 0.0F)
                    {
                        lightBlue = 0.0F;
                    }

                    int alphaByte = 255;
                    int redByte = (int)(lightRed * 255.0F);
                    int greenByte = (int)(lightGreen * 255.0F);
                    int blueByte = (int)(lightBlue * 255.0F);
                    this.lightmapColors[index] = alphaByte << 24 | redByte << 16 | greenByte << 8 | blueByte;
                }

                this.lightmapTexture.updateDynamicTexture();
                this.lightmapUpdateNeeded = false;
                this.mc.mcProfiler.endSection();
            }
        }
    }

    private float getNightVisionBrightness(EntityLivingBase entitylivingbaseIn, float partialTicks)
    {
        int duration = entitylivingbaseIn.getActivePotionEffect(Potion.nightVision).getDuration();
        return duration > 200 ? 1.0F : 0.7F + MathHelper.sin((duration - partialTicks) * (float) Math.PI * 0.2F) * 0.3F;
    }

    public void updateCameraAndRender(float partialTicks, long nanoTime)
    {
        boolean isActive = Display.isActive();

        if (!isActive && this.mc.gameSettings.pauseOnLostFocus && (!this.mc.gameSettings.touchscreen || !Mouse.isButtonDown(1)))
        {
            if (Minecraft.getSystemTime() - this.prevFrameTime > 500L)
            {
                this.mc.displayInGameMenu();
            }
        }
        else
        {
            this.prevFrameTime = Minecraft.getSystemTime();
        }

        this.mc.mcProfiler.startSection("mouse");

        if (this.mc.inGameHasFocus && isActive)
        {
            this.mc.mouseHelper.mouseXYChange();
            float adjustedSensitivity = this.mc.gameSettings.mouseSensitivity * 0.6F + 0.2F;
            float sensitivityFactor = adjustedSensitivity * adjustedSensitivity * adjustedSensitivity * 8.0F;
            float yaw = this.mc.mouseHelper.deltaX * sensitivityFactor;
            float pitch = this.mc.mouseHelper.deltaY * sensitivityFactor;
            int pitchDirection = 1;

            if (this.mc.gameSettings.invertMouse)
            {
                pitchDirection = -1;
            }

            if (this.mc.gameSettings.smoothCamera)
            {
                this.smoothCamYaw += yaw;
                this.smoothCamPitch += pitch;
                float partialTicksDelta = partialTicks - this.smoothCamPartialTicks;
                this.smoothCamPartialTicks = partialTicks;
                yaw = this.smoothCamFilterX * partialTicksDelta;
                pitch = this.smoothCamFilterY * partialTicksDelta;
                this.mc.thePlayer.setAngles(yaw, pitch * pitchDirection);
            }
            else
            {
                this.smoothCamYaw = 0.0F;
                this.smoothCamPitch = 0.0F;
                this.mc.thePlayer.setAngles(yaw, pitch * pitchDirection);
            }
        }

        this.mc.mcProfiler.endSection();

        if (!this.mc.skipRenderWorld)
        {
            anaglyphEnable = this.mc.gameSettings.anaglyph;
            final ScaledResolution scaledResolution = new ScaledResolution(this.mc);
            int scaledWidth = scaledResolution.getScaledWidth();
            int scaledHeight = scaledResolution.getScaledHeight();
            final int mouseX = Mouse.getX() * scaledWidth / this.mc.displayWidth;
            final int mouseY = scaledHeight - Mouse.getY() * scaledHeight / this.mc.displayHeight - 1;
            int limitFramerate = this.mc.gameSettings.limitFramerate;

            if (this.mc.theWorld != null)
            {
                this.mc.mcProfiler.startSection("level");
                int targetFps = Math.min(Minecraft.getDebugFPS(), limitFramerate);
                targetFps = Math.max(targetFps, 60);
                long elapsedNanos = System.nanoTime() - nanoTime;
                long remainingNanos = Math.max(1000000000 / targetFps / 4 - elapsedNanos, 0L);
                this.renderWorld(partialTicks, System.nanoTime() + remainingNanos);

                if (OpenGlHelper.shadersSupported)
                {
                    this.mc.renderGlobal.renderEntityOutlineFramebuffer();

                    if (this.theShaderGroup != null && this.useShader)
                    {
                        GlStateManager.matrixMode(5890);
                        GlStateManager.pushMatrix();
                        GlStateManager.loadIdentity();
                        this.theShaderGroup.loadShaderGroup(partialTicks);
                        GlStateManager.popMatrix();
                    }

                    this.mc.getFramebuffer().bindFramebuffer(true);
                }

                this.renderEndNanoTime = System.nanoTime();
                this.mc.mcProfiler.endStartSection("gui");

                if (!this.mc.gameSettings.hideGUI || this.mc.currentScreen != null)
                {
                    GlStateManager.alphaFunc(516, 0.1F);
                    this.mc.ingameGUI.renderGameOverlay(partialTicks);
                }

                this.mc.mcProfiler.endSection();
            }
            else
            {
                GlStateManager.viewport(0, 0, this.mc.displayWidth, this.mc.displayHeight);
                GlStateManager.matrixMode(5889);
                GlStateManager.loadIdentity();
                GlStateManager.matrixMode(5888);
                GlStateManager.loadIdentity();
                this.setupOverlayRendering();
                this.renderEndNanoTime = System.nanoTime();
            }

            if (this.mc.currentScreen != null)
            {
                GlStateManager.clear(256);

                try
                {
                    this.mc.currentScreen.drawScreen(mouseX, mouseY, partialTicks);
                }
                catch (Throwable throwable)
                {
                    CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Rendering screen");
                    CrashReportCategory crashReportCategory = crashReport.makeCategory("Screen render details");
                    crashReportCategory.addCrashSectionCallable("Screen name", new Callable<String>()
                    {
                        public String call() throws Exception
                        {
                            return EntityRenderer.this.mc.currentScreen.getClass().getCanonicalName();
                        }
                    });
                    crashReportCategory.addCrashSectionCallable("Mouse location", new Callable<String>()
                    {
                        public String call() throws Exception
                        {
                            return String.format("Scaled: (%d, %d). Absolute: (%d, %d)", mouseX, mouseY, Mouse.getX(), Mouse.getY());
                        }
                    });
                    crashReportCategory.addCrashSectionCallable(
                        "Screen size",
                        new Callable<String>()
                        {
                            public String call() throws Exception
                            {
                                return String.format(
                                           "Scaled: (%d, %d). Absolute: (%d, %d). Scale factor of %d",
                                           scaledResolution.getScaledWidth(),
                                           scaledResolution.getScaledHeight(),
                                           EntityRenderer.this.mc.displayWidth,
                                           EntityRenderer.this.mc.displayHeight,
                                           scaledResolution.getScaleFactor()
                                       );
                            }
                        }
                    );
                    throw new ReportedException(crashReport);
                }
            }
        }
    }

    private boolean isDrawBlockOutline()
    {
        if (!this.drawBlockOutline)
        {
            return false;
        }

        Entity renderViewEntity = this.mc.getRenderViewEntity();
        boolean canDrawOutline = renderViewEntity instanceof EntityPlayer && !this.mc.gameSettings.hideGUI;

        if (canDrawOutline && !((EntityPlayer)renderViewEntity).capabilities.allowEdit)
        {
            ItemStack currentEquippedItem = ((EntityPlayer)renderViewEntity).getCurrentEquippedItem();

            if (this.mc.objectMouseOver != null && this.mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
            {
                BlockPos blockPos = this.mc.objectMouseOver.getBlockPos();
                Block block = this.mc.theWorld.getBlockState(blockPos).getBlock();

                if (this.mc.playerController.getCurrentGameType() == WorldSettings.GameType.SPECTATOR)
                {
                    canDrawOutline = block.hasTileEntity() && this.mc.theWorld.getTileEntity(blockPos) instanceof IInventory;
                }
                else
                {
                    canDrawOutline = currentEquippedItem != null && (currentEquippedItem.canDestroy(block) || currentEquippedItem.canPlaceOn(block));
                }
            }
        }

        return canDrawOutline;
    }

    private void renderWorldDirections(float partialTicks)
    {
        if (this.mc.gameSettings.showDebugInfo
                && !this.mc.gameSettings.hideGUI
                && !this.mc.thePlayer.hasReducedDebug()
                && !this.mc.gameSettings.reducedDebugInfo)
        {
            Entity renderViewEntity = this.mc.getRenderViewEntity();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glLineWidth(1.0F);
            GlStateManager.disableTexture2D();
            GlStateManager.depthMask(false);
            GlStateManager.pushMatrix();
            GlStateManager.matrixMode(5888);
            GlStateManager.loadIdentity();
            this.orientCamera(partialTicks);
            GlStateManager.translate(0.0F, renderViewEntity.getEyeHeight(), 0.0F);
            RenderGlobal.drawOutlinedBoundingBox(new AxisAlignedBB(0.0, 0.0, 0.0, 0.005, 1.0E-4, 1.0E-4), 255, 0, 0, 255);
            RenderGlobal.drawOutlinedBoundingBox(new AxisAlignedBB(0.0, 0.0, 0.0, 1.0E-4, 1.0E-4, 0.005), 0, 0, 255, 255);
            RenderGlobal.drawOutlinedBoundingBox(new AxisAlignedBB(0.0, 0.0, 0.0, 1.0E-4, 0.0033, 1.0E-4), 0, 255, 0, 255);
            GlStateManager.popMatrix();
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
        }
    }

    public void renderWorld(float partialTicks, long finishTimeNano)
    {
        this.updateLightmap(partialTicks);

        if (this.mc.getRenderViewEntity() == null)
        {
            this.mc.setRenderViewEntity(this.mc.thePlayer);
        }

        this.getMouseOver(partialTicks);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(516, 0.5F);
        this.mc.mcProfiler.startSection("center");

        if (this.mc.gameSettings.anaglyph)
        {
            anaglyphField = 0;
            GlStateManager.colorMask(false, true, true, false);
            this.renderWorldPass(0, partialTicks, finishTimeNano);
            anaglyphField = 1;
            GlStateManager.colorMask(true, false, false, false);
            this.renderWorldPass(1, partialTicks, finishTimeNano);
            GlStateManager.colorMask(true, true, true, false);
        }
        else
        {
            this.renderWorldPass(2, partialTicks, finishTimeNano);
        }

        this.mc.mcProfiler.endSection();
    }

    private void renderWorldPass(int pass, float partialTicks, long finishTimeNano)
    {
        RenderGlobal renderGlobal = this.mc.renderGlobal;
        EffectRenderer effectRenderer = this.mc.effectRenderer;
        boolean isDrawBlockOutline = this.isDrawBlockOutline();
        GlStateManager.enableCull();
        this.mc.mcProfiler.endStartSection("clear");
        GlStateManager.viewport(0, 0, this.mc.displayWidth, this.mc.displayHeight);
        this.updateFogColor(partialTicks);
        GlStateManager.clear(16640);
        this.mc.mcProfiler.endStartSection("camera");
        this.setupCameraTransform(partialTicks, pass);
        ActiveRenderInfo.updateRenderInfo(this.mc.thePlayer, this.mc.gameSettings.thirdPersonView == 2);
        this.mc.mcProfiler.endStartSection("frustum");
        ClippingHelperImpl.getInstance();
        this.mc.mcProfiler.endStartSection("culling");
        ICamera camera = new Frustum();
        Entity renderViewEntity = this.mc.getRenderViewEntity();
        double xIn = renderViewEntity.lastTickPosX + (renderViewEntity.posX - renderViewEntity.lastTickPosX) * partialTicks;
        double yIn = renderViewEntity.lastTickPosY + (renderViewEntity.posY - renderViewEntity.lastTickPosY) * partialTicks;
        double zIn = renderViewEntity.lastTickPosZ + (renderViewEntity.posZ - renderViewEntity.lastTickPosZ) * partialTicks;
        camera.setPosition(xIn, yIn, zIn);

        if (this.mc.gameSettings.renderDistanceChunks >= 4)
        {
            this.setupFog(-1, partialTicks);
            this.mc.mcProfiler.endStartSection("sky");
            GlStateManager.matrixMode(5889);
            GlStateManager.loadIdentity();
            GlStateManager.perspective(
                this.getFOVModifier(partialTicks, true), (float)this.mc.displayWidth / this.mc.displayHeight, 0.05F, this.farPlaneDistance * 2.0F
            );
            GlStateManager.matrixMode(5888);
            renderGlobal.renderSky(partialTicks, pass);
            GlStateManager.matrixMode(5889);
            GlStateManager.loadIdentity();
            GlStateManager.perspective(
                this.getFOVModifier(partialTicks, true),
                (float)this.mc.displayWidth / this.mc.displayHeight,
                0.05F,
                this.farPlaneDistance * MathHelper.SQRT_2
            );
            GlStateManager.matrixMode(5888);
        }

        this.setupFog(0, partialTicks);
        GlStateManager.shadeModel(7425);

        if (renderViewEntity.posY + renderViewEntity.getEyeHeight() < 128.0)
        {
            this.renderCloudsCheck(renderGlobal, partialTicks, pass);
        }

        this.mc.mcProfiler.endStartSection("prepareterrain");
        this.setupFog(0, partialTicks);
        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        RenderHelper.disableStandardItemLighting();
        this.mc.mcProfiler.endStartSection("terrain_setup");
        renderGlobal.setupTerrain(renderViewEntity, partialTicks, camera, this.frameCount++, this.mc.thePlayer.isSpectator());

        if (pass == 0 || pass == 2)
        {
            this.mc.mcProfiler.endStartSection("updatechunks");
            this.mc.renderGlobal.updateChunks(finishTimeNano);
        }

        this.mc.mcProfiler.endStartSection("terrain");
        GlStateManager.matrixMode(5888);
        GlStateManager.pushMatrix();
        GlStateManager.disableAlpha();
        renderGlobal.renderBlockLayer(EnumWorldBlockLayer.SOLID, partialTicks, pass, renderViewEntity);
        GlStateManager.enableAlpha();
        renderGlobal.renderBlockLayer(EnumWorldBlockLayer.CUTOUT_MIPPED, partialTicks, pass, renderViewEntity);
        this.mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).setBlurMipmap(false, false);
        renderGlobal.renderBlockLayer(EnumWorldBlockLayer.CUTOUT, partialTicks, pass, renderViewEntity);
        this.mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).restoreLastBlurMipmap();
        GlStateManager.shadeModel(7424);
        GlStateManager.alphaFunc(516, 0.1F);

        if (!this.debugView)
        {
            GlStateManager.matrixMode(5888);
            GlStateManager.popMatrix();
            GlStateManager.pushMatrix();
            RenderHelper.enableStandardItemLighting();
            this.mc.mcProfiler.endStartSection("entities");
            renderGlobal.renderEntities(renderViewEntity, camera, partialTicks);
            RenderHelper.disableStandardItemLighting();
            this.disableLightmap();
            GlStateManager.matrixMode(5888);
            GlStateManager.popMatrix();
            GlStateManager.pushMatrix();

            if (this.mc.objectMouseOver != null && renderViewEntity.isInsideOfMaterial(Material.water) && isDrawBlockOutline)
            {
                EntityPlayer entityPlayer = (EntityPlayer)renderViewEntity;
                GlStateManager.disableAlpha();
                this.mc.mcProfiler.endStartSection("outline");
                renderGlobal.drawSelectionBox(entityPlayer, this.mc.objectMouseOver, 0, partialTicks);
                GlStateManager.enableAlpha();
            }
        }

        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();

        if (isDrawBlockOutline && this.mc.objectMouseOver != null && !renderViewEntity.isInsideOfMaterial(Material.water))
        {
            EntityPlayer viewingPlayer = (EntityPlayer)renderViewEntity;
            GlStateManager.disableAlpha();
            this.mc.mcProfiler.endStartSection("outline");
            renderGlobal.drawSelectionBox(viewingPlayer, this.mc.objectMouseOver, 0, partialTicks);
            GlStateManager.enableAlpha();
        }

        this.mc.mcProfiler.endStartSection("destroyProgress");
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        this.mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).setBlurMipmap(false, false);
        renderGlobal.drawBlockDamageTexture(Tessellator.getInstance(), Tessellator.getInstance().getWorldRenderer(), renderViewEntity, partialTicks);
        this.mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).restoreLastBlurMipmap();
        GlStateManager.disableBlend();

        if (!this.debugView)
        {
            this.enableLightmap();
            this.mc.mcProfiler.endStartSection("litParticles");
            effectRenderer.renderLitParticles(renderViewEntity, partialTicks);
            RenderHelper.disableStandardItemLighting();
            this.setupFog(0, partialTicks);
            this.mc.mcProfiler.endStartSection("particles");
            effectRenderer.renderParticles(renderViewEntity, partialTicks);
            this.disableLightmap();
        }

        GlStateManager.depthMask(false);
        GlStateManager.enableCull();
        this.mc.mcProfiler.endStartSection("weather");
        this.renderRainSnow(partialTicks);
        GlStateManager.depthMask(true);
        renderGlobal.renderWorldBorder(renderViewEntity, partialTicks);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.alphaFunc(516, 0.1F);
        this.setupFog(0, partialTicks);
        GlStateManager.enableBlend();
        GlStateManager.depthMask(false);
        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        GlStateManager.shadeModel(7425);
        this.mc.mcProfiler.endStartSection("translucent");
        renderGlobal.renderBlockLayer(EnumWorldBlockLayer.TRANSLUCENT, partialTicks, pass, renderViewEntity);
        GlStateManager.shadeModel(7424);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.disableFog();

        if (renderViewEntity.posY + renderViewEntity.getEyeHeight() >= 128.0)
        {
            this.mc.mcProfiler.endStartSection("aboveClouds");
            this.renderCloudsCheck(renderGlobal, partialTicks, pass);
        }

        this.mc.mcProfiler.endStartSection("hand");

        if (this.renderHand)
        {
            GlStateManager.clear(256);
            this.renderHand(partialTicks, pass);
            this.renderWorldDirections(partialTicks);
        }
    }

    private void renderCloudsCheck(RenderGlobal renderGlobalIn, float partialTicks, int pass)
    {
        if (this.mc.gameSettings.shouldRenderClouds() != 0)
        {
            this.mc.mcProfiler.endStartSection("clouds");
            GlStateManager.matrixMode(5889);
            GlStateManager.loadIdentity();
            GlStateManager.perspective(
                this.getFOVModifier(partialTicks, true), (float)this.mc.displayWidth / this.mc.displayHeight, 0.05F, this.farPlaneDistance * 4.0F
            );
            GlStateManager.matrixMode(5888);
            GlStateManager.pushMatrix();
            this.setupFog(0, partialTicks);
            renderGlobalIn.renderClouds(partialTicks, pass);
            GlStateManager.disableFog();
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5889);
            GlStateManager.loadIdentity();
            GlStateManager.perspective(
                this.getFOVModifier(partialTicks, true),
                (float)this.mc.displayWidth / this.mc.displayHeight,
                0.05F,
                this.farPlaneDistance * MathHelper.SQRT_2
            );
            GlStateManager.matrixMode(5888);
        }
    }

    private void addRainParticles()
    {
        float rainStrength = this.mc.theWorld.getRainStrength(1.0F);

        if (!this.mc.gameSettings.fancyGraphics)
        {
            rainStrength /= 2.0F;
        }

        if (rainStrength != 0.0F)
        {
            this.random.setSeed(this.rendererUpdateCount * 312987231L);
            Entity renderViewEntity = this.mc.getRenderViewEntity();
            World theWorld = this.mc.theWorld;
            BlockPos blockPos = new BlockPos(renderViewEntity);
            int spawnRadius = 10;
            double x = 0.0;
            double y = 0.0;
            double z = 0.0;
            int waterDropCount = 0;
            int particleCount = (int)(100.0F * rainStrength * rainStrength);

            if (this.mc.gameSettings.particleSetting == 1)
            {
                particleCount >>= 1;
            }
            else if (this.mc.gameSettings.particleSetting == 2)
            {
                particleCount = 0;
            }

            for (int index = 0; index < particleCount; index++)
            {
                BlockPos precipitationHeight = theWorld.getPrecipitationHeight(
                                         blockPos.add(
                                             this.random.nextInt(spawnRadius) - this.random.nextInt(spawnRadius), 0, this.random.nextInt(spawnRadius) - this.random.nextInt(spawnRadius)
                                         )
                                     );
                BiomeGenBase biomeGen = theWorld.getBiomeGenForCoords(precipitationHeight);
                BlockPos groundPos = precipitationHeight.down();
                Block block = theWorld.getBlockState(groundPos).getBlock();

                if (precipitationHeight.getY() <= blockPos.getY() + spawnRadius
                        && precipitationHeight.getY() >= blockPos.getY() - spawnRadius
                        && biomeGen.canRain()
                        && biomeGen.getFloatTemperature(precipitationHeight) >= 0.15F)
                {
                    double offsetX = this.random.nextDouble();
                    double offsetZ = this.random.nextDouble();

                    if (block.getMaterial() == Material.lava)
                    {
                        this.mc
                        .theWorld
                        .spawnParticle(
                            EnumParticleTypes.SMOKE_NORMAL,
                            precipitationHeight.getX() + offsetX,
                            precipitationHeight.getY() + 0.1F - block.getBlockBoundsMinY(),
                            precipitationHeight.getZ() + offsetZ,
                            0.0,
                            0.0,
                            0.0
                        );
                    }
                    else if (block.getMaterial() != Material.air)
                    {
                        block.setBlockBoundsBasedOnState(theWorld, groundPos);

                        if (this.random.nextInt(++waterDropCount) == 0)
                        {
                            x = groundPos.getX() + offsetX;
                            y = groundPos.getY() + 0.1F + block.getBlockBoundsMaxY() - 1.0;
                            z = groundPos.getZ() + offsetZ;
                        }

                        this.mc
                        .theWorld
                        .spawnParticle(
                            EnumParticleTypes.WATER_DROP,
                            groundPos.getX() + offsetX,
                            groundPos.getY() + 0.1F + block.getBlockBoundsMaxY(),
                            groundPos.getZ() + offsetZ,
                            0.0,
                            0.0,
                            0.0
                        );
                    }
                }
            }

            if (waterDropCount > 0 && this.random.nextInt(3) < this.rainSoundCounter++)
            {
                this.rainSoundCounter = 0;

                if (y > blockPos.getY() + 1 && theWorld.getPrecipitationHeight(blockPos).getY() > MathHelper.floor_float(blockPos.getY()))
                {
                    this.mc.theWorld.playSound(x, y, z, "ambient.weather.rain", 0.1F, 0.5F, false);
                }
                else
                {
                    this.mc.theWorld.playSound(x, y, z, "ambient.weather.rain", 0.2F, 1.0F, false);
                }
            }
        }
    }

    protected void renderRainSnow(float partialTicks)
    {
        float rainStrength = this.mc.theWorld.getRainStrength(partialTicks);

        if (!(rainStrength <= 0.0F))
        {
            this.enableLightmap();
            Entity renderViewEntity = this.mc.getRenderViewEntity();
            World theWorld = this.mc.theWorld;
            int entityBlockX = MathHelper.floor_double(renderViewEntity.posX);
            int entityBlockY = MathHelper.floor_double(renderViewEntity.posY);
            int entityBlockZ = MathHelper.floor_double(renderViewEntity.posZ);
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            GlStateManager.disableCull();
            GL11.glNormal3f(0.0F, 1.0F, 0.0F);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.alphaFunc(516, 0.1F);
            double renderX = renderViewEntity.lastTickPosX + (renderViewEntity.posX - renderViewEntity.lastTickPosX) * partialTicks;
            double renderY = renderViewEntity.lastTickPosY + (renderViewEntity.posY - renderViewEntity.lastTickPosY) * partialTicks;
            double renderZ = renderViewEntity.lastTickPosZ + (renderViewEntity.posZ - renderViewEntity.lastTickPosZ) * partialTicks;
            int renderBlockY = MathHelper.floor_double(renderY);
            int weatherRadius = 5;

            if (this.mc.gameSettings.fancyGraphics)
            {
                weatherRadius = 10;
            }

            int activeWeatherType = -1;
            float tickTime = this.rendererUpdateCount + partialTicks;
            worldRenderer.setTranslation(-renderX, -renderY, -renderZ);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

            for (int index = entityBlockZ - weatherRadius; index <= entityBlockZ + weatherRadius; index++)
            {
                for (int columnX = entityBlockX - weatherRadius; columnX <= entityBlockX + weatherRadius; columnX++)
                {
                    int rainCoordIndex = (index - entityBlockZ + 16) * 32 + columnX - entityBlockX + 16;
                    double quadOffsetX = this.rainXCoords[rainCoordIndex] * 0.5;
                    double quadOffsetZ = this.rainYCoords[rainCoordIndex] * 0.5;
                    blockpos$mutableblockpos.set(columnX, 0, index);
                    BiomeGenBase biomeGen = theWorld.getBiomeGenForCoords(blockpos$mutableblockpos);

                    if (biomeGen.canRain() || biomeGen.getEnableSnow())
                    {
                        int y = theWorld.getPrecipitationHeight(blockpos$mutableblockpos).getY();
                        int yIn = entityBlockY - weatherRadius;
                        int columnTopY = entityBlockY + weatherRadius;

                        if (yIn < y)
                        {
                            yIn = y;
                        }

                        if (columnTopY < y)
                        {
                            columnTopY = y;
                        }

                        int lightSampleY = y;

                        if (lightSampleY < renderBlockY)
                        {
                            lightSampleY = renderBlockY;
                        }

                        if (yIn != columnTopY)
                        {
                            this.random.setSeed(columnX * columnX * 3121 + columnX * 45238971 ^ index * index * 418711 + index * 13761);
                            blockpos$mutableblockpos.set(columnX, yIn, index);
                            float floatTemperature = biomeGen.getFloatTemperature(blockpos$mutableblockpos);

                            if (theWorld.getWorldChunkManager().getTemperatureAtHeight(floatTemperature, y) >= 0.15F)
                            {
                                if (activeWeatherType != 0)
                                {
                                    if (activeWeatherType >= 0)
                                    {
                                        instance.draw();
                                    }

                                    activeWeatherType = 0;
                                    this.mc.getTextureManager().bindTexture(locationRainPng);
                                    worldRenderer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
                                }

                                double rainTextureOffset = ((double)(this.rendererUpdateCount + columnX * columnX * 3121 + columnX * 45238971 + index * index * 418711 + index * 13761 & 31) + partialTicks)
                                            / 32.0
                                            * (3.0 + this.random.nextDouble());
                                double rainDeltaX = columnX + 0.5F - renderViewEntity.posX;
                                double rainDeltaZ = index + 0.5F - renderViewEntity.posZ;
                                float rainDistance = MathHelper.sqrt_double(rainDeltaX * rainDeltaX + rainDeltaZ * rainDeltaZ) / weatherRadius;
                                float alpha = ((1.0F - rainDistance * rainDistance) * 0.5F + 0.5F) * rainStrength;
                                blockpos$mutableblockpos.set(columnX, lightSampleY, index);
                                int combinedLight = theWorld.getCombinedLight(blockpos$mutableblockpos, 0);
                                int rainSkyLight = combinedLight >> 16 & 65535;
                                int rainBlockLight = combinedLight & 65535;
                                worldRenderer.pos(columnX - quadOffsetX + 0.5, yIn, index - quadOffsetZ + 0.5)
                                .tex(0.0, yIn * 0.25 + rainTextureOffset)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .lightmap(rainSkyLight, rainBlockLight)
                                .endVertex();
                                worldRenderer.pos(columnX + quadOffsetX + 0.5, yIn, index + quadOffsetZ + 0.5)
                                .tex(1.0, yIn * 0.25 + rainTextureOffset)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .lightmap(rainSkyLight, rainBlockLight)
                                .endVertex();
                                worldRenderer.pos(columnX + quadOffsetX + 0.5, columnTopY, index + quadOffsetZ + 0.5)
                                .tex(1.0, columnTopY * 0.25 + rainTextureOffset)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .lightmap(rainSkyLight, rainBlockLight)
                                .endVertex();
                                worldRenderer.pos(columnX - quadOffsetX + 0.5, columnTopY, index - quadOffsetZ + 0.5)
                                .tex(0.0, columnTopY * 0.25 + rainTextureOffset)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .lightmap(rainSkyLight, rainBlockLight)
                                .endVertex();
                            }
                            else
                            {
                                if (activeWeatherType != 1)
                                {
                                    if (activeWeatherType >= 0)
                                    {
                                        instance.draw();
                                    }

                                    activeWeatherType = 1;
                                    this.mc.getTextureManager().bindTexture(locationSnowPng);
                                    worldRenderer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
                                }

                                double snowFallOffset = ((this.rendererUpdateCount & 511) + partialTicks) / 512.0F;
                                double snowDriftU = this.random.nextDouble() + tickTime * 0.01 * (float)this.random.nextGaussian();
                                double snowDriftV = this.random.nextDouble() + tickTime * (float)this.random.nextGaussian() * 0.001;
                                double snowDeltaX = columnX + 0.5F - renderViewEntity.posX;
                                double snowDeltaZ = index + 0.5F - renderViewEntity.posZ;
                                float snowDistance = MathHelper.sqrt_double(snowDeltaX * snowDeltaX + snowDeltaZ * snowDeltaZ) / weatherRadius;
                                float snowAlpha = ((1.0F - snowDistance * snowDistance) * 0.3F + 0.5F) * rainStrength;
                                blockpos$mutableblockpos.set(columnX, lightSampleY, index);
                                int snowLight = (theWorld.getCombinedLight(blockpos$mutableblockpos, 0) * 3 + 15728880) / 4;
                                int snowSkyLight = snowLight >> 16 & 65535;
                                int snowBlockLight = snowLight & 65535;
                                worldRenderer.pos(columnX - quadOffsetX + 0.5, yIn, index - quadOffsetZ + 0.5)
                                .tex(0.0 + snowDriftU, yIn * 0.25 + snowFallOffset + snowDriftV)
                                .color(1.0F, 1.0F, 1.0F, snowAlpha)
                                .lightmap(snowSkyLight, snowBlockLight)
                                .endVertex();
                                worldRenderer.pos(columnX + quadOffsetX + 0.5, yIn, index + quadOffsetZ + 0.5)
                                .tex(1.0 + snowDriftU, yIn * 0.25 + snowFallOffset + snowDriftV)
                                .color(1.0F, 1.0F, 1.0F, snowAlpha)
                                .lightmap(snowSkyLight, snowBlockLight)
                                .endVertex();
                                worldRenderer.pos(columnX + quadOffsetX + 0.5, columnTopY, index + quadOffsetZ + 0.5)
                                .tex(1.0 + snowDriftU, columnTopY * 0.25 + snowFallOffset + snowDriftV)
                                .color(1.0F, 1.0F, 1.0F, snowAlpha)
                                .lightmap(snowSkyLight, snowBlockLight)
                                .endVertex();
                                worldRenderer.pos(columnX - quadOffsetX + 0.5, columnTopY, index - quadOffsetZ + 0.5)
                                .tex(0.0 + snowDriftU, columnTopY * 0.25 + snowFallOffset + snowDriftV)
                                .color(1.0F, 1.0F, 1.0F, snowAlpha)
                                .lightmap(snowSkyLight, snowBlockLight)
                                .endVertex();
                            }
                        }
                    }
                }
            }

            if (activeWeatherType >= 0)
            {
                instance.draw();
            }

            worldRenderer.setTranslation(0.0, 0.0, 0.0);
            GlStateManager.enableCull();
            GlStateManager.disableBlend();
            GlStateManager.alphaFunc(516, 0.1F);
            this.disableLightmap();
        }
    }

    public void setupOverlayRendering()
    {
        ScaledResolution scaledResolution = new ScaledResolution(this.mc);
        GlStateManager.clear(256);
        GlStateManager.matrixMode(5889);
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, scaledResolution.getScaledWidth_double(), scaledResolution.getScaledHeight_double(), 0.0, 1000.0, 3000.0);
        GlStateManager.matrixMode(5888);
        GlStateManager.loadIdentity();
        GlStateManager.translate(0.0F, 0.0F, -2000.0F);
    }

    private void updateFogColor(float partialTicks)
    {
        World theWorld = this.mc.theWorld;
        Entity renderViewEntity = this.mc.getRenderViewEntity();
        float skyBlendFactor = 0.25F + 0.75F * this.mc.gameSettings.renderDistanceChunks / 32.0F;
        skyBlendFactor = 1.0F - (float)Math.pow(skyBlendFactor, 0.25);
        Vec3 vec3 = theWorld.getSkyColor(this.mc.getRenderViewEntity(), partialTicks);
        float xCoord = (float)vec3.xCoord;
        float yCoord = (float)vec3.yCoord;
        float zCoord = (float)vec3.zCoord;
        Vec3 vec31 = theWorld.getFogColor(partialTicks);
        this.fogColorRed = (float)vec31.xCoord;
        this.fogColorGreen = (float)vec31.yCoord;
        this.fogColorBlue = (float)vec31.zCoord;

        if (this.mc.gameSettings.renderDistanceChunks >= 4)
        {
            double x = -1.0;
            Vec3 vec32 = MathHelper.sin(theWorld.getCelestialAngleRadians(partialTicks)) > 0.0F ? new Vec3(x, 0.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            float sunFacingFactor = (float)renderViewEntity.getLook(partialTicks).dotProduct(vec32);

            if (sunFacingFactor < 0.0F)
            {
                sunFacingFactor = 0.0F;
            }

            if (sunFacingFactor > 0.0F)
            {
                float[] floats = theWorld.provider.calcSunriseSunsetColors(theWorld.getCelestialAngle(partialTicks), partialTicks);

                if (floats != null)
                {
                    sunFacingFactor *= floats[3];
                    this.fogColorRed = this.fogColorRed * (1.0F - sunFacingFactor) + floats[0] * sunFacingFactor;
                    this.fogColorGreen = this.fogColorGreen * (1.0F - sunFacingFactor) + floats[1] * sunFacingFactor;
                    this.fogColorBlue = this.fogColorBlue * (1.0F - sunFacingFactor) + floats[2] * sunFacingFactor;
                }
            }
        }

        this.fogColorRed = this.fogColorRed + (xCoord - this.fogColorRed) * skyBlendFactor;
        this.fogColorGreen = this.fogColorGreen + (yCoord - this.fogColorGreen) * skyBlendFactor;
        this.fogColorBlue = this.fogColorBlue + (zCoord - this.fogColorBlue) * skyBlendFactor;
        float rainStrength = theWorld.getRainStrength(partialTicks);

        if (rainStrength > 0.0F)
        {
            float rainDarkenRedGreen = 1.0F - rainStrength * 0.5F;
            float rainDarkenBlue = 1.0F - rainStrength * 0.4F;
            this.fogColorRed *= rainDarkenRedGreen;
            this.fogColorGreen *= rainDarkenRedGreen;
            this.fogColorBlue *= rainDarkenBlue;
        }

        float thunderStrength = theWorld.getThunderStrength(partialTicks);

        if (thunderStrength > 0.0F)
        {
            float thunderDarken = 1.0F - thunderStrength * 0.5F;
            this.fogColorRed *= thunderDarken;
            this.fogColorGreen *= thunderDarken;
            this.fogColorBlue *= thunderDarken;
        }

        Block blockAtEntityViewpoint = ActiveRenderInfo.getBlockAtEntityViewpoint(this.mc.theWorld, renderViewEntity, partialTicks);

        if (this.cloudFog)
        {
            Vec3 vec33 = theWorld.getCloudColour(partialTicks);
            this.fogColorRed = (float)vec33.xCoord;
            this.fogColorGreen = (float)vec33.yCoord;
            this.fogColorBlue = (float)vec33.zCoord;
        }
        else if (blockAtEntityViewpoint.getMaterial() == Material.water)
        {
            float underwaterBrightness = EnchantmentHelper.getRespiration(renderViewEntity) * 0.2F;

            if (renderViewEntity instanceof EntityLivingBase && ((EntityLivingBase)renderViewEntity).isPotionActive(Potion.waterBreathing))
            {
                underwaterBrightness = underwaterBrightness * 0.3F + 0.6F;
            }

            this.fogColorRed = 0.02F + underwaterBrightness;
            this.fogColorGreen = 0.02F + underwaterBrightness;
            this.fogColorBlue = 0.2F + underwaterBrightness;
        }
        else if (blockAtEntityViewpoint.getMaterial() == Material.lava)
        {
            this.fogColorRed = 0.6F;
            this.fogColorGreen = 0.1F;
            this.fogColorBlue = 0.0F;
        }

        float fogBrightness = this.fogColor2 + (this.fogColor1 - this.fogColor2) * partialTicks;
        this.fogColorRed *= fogBrightness;
        this.fogColorGreen *= fogBrightness;
        this.fogColorBlue *= fogBrightness;
        double voidFogFactor = (renderViewEntity.lastTickPosY + (renderViewEntity.posY - renderViewEntity.lastTickPosY) * partialTicks) * theWorld.provider.getVoidFogYFactor();

        if (renderViewEntity instanceof EntityLivingBase && ((EntityLivingBase)renderViewEntity).isPotionActive(Potion.blindness))
        {
            int duration = ((EntityLivingBase)renderViewEntity).getActivePotionEffect(Potion.blindness).getDuration();

            if (duration < 20)
            {
                voidFogFactor *= 1.0F - duration / 20.0F;
            }
            else
            {
                voidFogFactor = 0.0;
            }
        }

        if (voidFogFactor < 1.0)
        {
            if (voidFogFactor < 0.0)
            {
                voidFogFactor = 0.0;
            }

            voidFogFactor *= voidFogFactor;
            this.fogColorRed = (float)(this.fogColorRed * voidFogFactor);
            this.fogColorGreen = (float)(this.fogColorGreen * voidFogFactor);
            this.fogColorBlue = (float)(this.fogColorBlue * voidFogFactor);
        }

        if (this.bossColorModifier > 0.0F)
        {
            float interpolatedBossModifier = this.bossColorModifierPrev + (this.bossColorModifier - this.bossColorModifierPrev) * partialTicks;
            this.fogColorRed = this.fogColorRed * (1.0F - interpolatedBossModifier) + this.fogColorRed * 0.7F * interpolatedBossModifier;
            this.fogColorGreen = this.fogColorGreen * (1.0F - interpolatedBossModifier) + this.fogColorGreen * 0.6F * interpolatedBossModifier;
            this.fogColorBlue = this.fogColorBlue * (1.0F - interpolatedBossModifier) + this.fogColorBlue * 0.6F * interpolatedBossModifier;
        }

        if (renderViewEntity instanceof EntityLivingBase && ((EntityLivingBase)renderViewEntity).isPotionActive(Potion.nightVision))
        {
            float nightVisionBrightness = this.getNightVisionBrightness((EntityLivingBase)renderViewEntity, partialTicks);
            float nightVisionBoost = 1.0F / this.fogColorRed;

            if (nightVisionBoost > 1.0F / this.fogColorGreen)
            {
                nightVisionBoost = 1.0F / this.fogColorGreen;
            }

            if (nightVisionBoost > 1.0F / this.fogColorBlue)
            {
                nightVisionBoost = 1.0F / this.fogColorBlue;
            }

            this.fogColorRed = this.fogColorRed * (1.0F - nightVisionBrightness) + this.fogColorRed * nightVisionBoost * nightVisionBrightness;
            this.fogColorGreen = this.fogColorGreen * (1.0F - nightVisionBrightness) + this.fogColorGreen * nightVisionBoost * nightVisionBrightness;
            this.fogColorBlue = this.fogColorBlue * (1.0F - nightVisionBrightness) + this.fogColorBlue * nightVisionBoost * nightVisionBrightness;
        }

        if (this.mc.gameSettings.anaglyph)
        {
            float fogColorRed = (this.fogColorRed * 30.0F + this.fogColorGreen * 59.0F + this.fogColorBlue * 11.0F) / 100.0F;
            float fogColorGreen = (this.fogColorRed * 30.0F + this.fogColorGreen * 70.0F) / 100.0F;
            float fogColorBlue = (this.fogColorRed * 30.0F + this.fogColorBlue * 70.0F) / 100.0F;
            this.fogColorRed = fogColorRed;
            this.fogColorGreen = fogColorGreen;
            this.fogColorBlue = fogColorBlue;
        }

        GlStateManager.clearColor(this.fogColorRed, this.fogColorGreen, this.fogColorBlue, 0.0F);
    }

    private void setupFog(int startCoords, float partialTicks)
    {
        Entity renderViewEntity = this.mc.getRenderViewEntity();
        boolean isCreative = false;

        if (renderViewEntity instanceof EntityPlayer)
        {
            isCreative = ((EntityPlayer)renderViewEntity).capabilities.isCreativeMode;
        }

        GL11.glFogfv(GL11.GL_FOG_COLOR, this.setFogColorBuffer(this.fogColorRed, this.fogColorGreen, this.fogColorBlue, 1.0F));
        GL11.glNormal3f(0.0F, -1.0F, 0.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Block blockAtEntityViewpoint = ActiveRenderInfo.getBlockAtEntityViewpoint(this.mc.theWorld, renderViewEntity, partialTicks);

        if (renderViewEntity instanceof EntityLivingBase && ((EntityLivingBase)renderViewEntity).isPotionActive(Potion.blindness))
        {
            float param = 5.0F;
            int duration = ((EntityLivingBase)renderViewEntity).getActivePotionEffect(Potion.blindness).getDuration();

            if (duration < 20)
            {
                param = 5.0F + (this.farPlaneDistance - 5.0F) * (1.0F - duration / 20.0F);
            }

            GlStateManager.setFog(9729);

            if (startCoords == -1)
            {
                GlStateManager.setFogStart(0.0F);
                GlStateManager.setFogEnd(param * 0.8F);
            }
            else
            {
                GlStateManager.setFogStart(param * 0.25F);
                GlStateManager.setFogEnd(param);
            }

            if (GL.getCapabilities().GL_NV_fog_distance)
            {
                GL11.glFogi(34138, 34139);
            }
        }
        else if (this.cloudFog)
        {
            GlStateManager.setFog(2048);
            GlStateManager.setFogDensity(0.1F);
        }
        else if (blockAtEntityViewpoint.getMaterial() == Material.water)
        {
            GlStateManager.setFog(2048);

            if (renderViewEntity instanceof EntityLivingBase && ((EntityLivingBase)renderViewEntity).isPotionActive(Potion.waterBreathing))
            {
                GlStateManager.setFogDensity(0.01F);
            }
            else
            {
                GlStateManager.setFogDensity(0.1F - EnchantmentHelper.getRespiration(renderViewEntity) * 0.03F);
            }
        }
        else if (blockAtEntityViewpoint.getMaterial() == Material.lava)
        {
            GlStateManager.setFog(2048);
            GlStateManager.setFogDensity(2.0F);
        }
        else
        {
            float farPlaneDistance = this.farPlaneDistance;
            GlStateManager.setFog(9729);

            if (startCoords == -1)
            {
                GlStateManager.setFogStart(0.0F);
                GlStateManager.setFogEnd(farPlaneDistance);
            }
            else
            {
                GlStateManager.setFogStart(farPlaneDistance * 0.75F);
                GlStateManager.setFogEnd(farPlaneDistance);
            }

            if (GL.getCapabilities().GL_NV_fog_distance)
            {
                GL11.glFogi(34138, 34139);
            }

            if (this.mc.theWorld.provider.doesXZShowFog((int)renderViewEntity.posX, (int)renderViewEntity.posZ))
            {
                GlStateManager.setFogStart(farPlaneDistance * 0.05F);
                GlStateManager.setFogEnd(Math.min(farPlaneDistance, 192.0F) * 0.5F);
            }
        }

        GlStateManager.enableColorMaterial();
        GlStateManager.enableFog();
        GlStateManager.colorMaterial(1028, 4608);
    }

    private FloatBuffer setFogColorBuffer(float red, float green, float blue, float alpha)
    {
        ((Buffer)this.fogColorBuffer).clear();
        this.fogColorBuffer.put(red).put(green).put(blue).put(alpha);
        ((Buffer)this.fogColorBuffer).flip();
        return this.fogColorBuffer;
    }

    public MapItemRenderer getMapItemRenderer()
    {
        return this.theMapItemRenderer;
    }
}
