package net.minecraft.client.renderer.entity;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

public abstract class Render<T extends Entity>
{
    private static final ResourceLocation shadowTextures = new ResourceLocation("textures/misc/shadow.png");
    protected final RenderManager renderManager;
    protected float shadowSize;
    protected float shadowOpaque = 1.0F;

    protected Render(RenderManager renderManager)
    {
        this.renderManager = renderManager;
    }

    public boolean shouldRender(T livingEntity, ICamera camera, double camX, double camY, double camZ)
    {
        AxisAlignedBB entityBoundingBox = livingEntity.getEntityBoundingBox();

        if (entityBoundingBox.hasNaN() || entityBoundingBox.getAverageEdgeLength() == 0.0)
        {
            entityBoundingBox = new AxisAlignedBB(
                livingEntity.posX - 2.0,
                livingEntity.posY - 2.0,
                livingEntity.posZ - 2.0,
                livingEntity.posX + 2.0,
                livingEntity.posY + 2.0,
                livingEntity.posZ + 2.0
            );
        }

        return livingEntity.isInRangeToRender3d(camX, camY, camZ) && (livingEntity.ignoreFrustumCheck || camera.isBoundingBoxInFrustum(entityBoundingBox));
    }

    public void doRender(T entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        this.renderName(entity, x, y, z);
    }

    protected void renderName(T entity, double x, double y, double z)
    {
        if (this.canRenderName(entity))
        {
            this.renderLivingLabel(entity, entity.getDisplayName().getFormattedText(), x, y, z, 64);
        }
    }

    protected boolean canRenderName(T entity)
    {
        return entity.getAlwaysRenderNameTagForRender() && entity.hasCustomName();
    }

    protected void renderOffsetLivingLabel(
        T entityIn, double x, double y, double z, String str, float labelScale, double distanceSq
    )
    {
        this.renderLivingLabel(entityIn, str, x, y, z, 64);
    }

    protected abstract ResourceLocation getEntityTexture(T entity);

    protected boolean bindEntityTexture(T entity)
    {
        ResourceLocation entityTexture = this.getEntityTexture(entity);

        if (entityTexture == null)
        {
            return false;
        }

        this.bindTexture(entityTexture);
        return true;
    }

    public void bindTexture(ResourceLocation location)
    {
        this.renderManager.renderEngine.bindTexture(location);
    }

    private void renderEntityOnFire(Entity entity, double x, double y, double z, float partialTicks)
    {
        GlStateManager.disableLighting();
        TextureMap textureMapBlocks = Minecraft.getMinecraft().getTextureMapBlocks();
        TextureAtlasSprite atlasSprite = textureMapBlocks.getAtlasSprite("minecraft:blocks/fire_layer_0");
        TextureAtlasSprite secondFireSprite = textureMapBlocks.getAtlasSprite("minecraft:blocks/fire_layer_1");
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x, (float)y, (float)z);
        float fireScale = entity.width * 1.4F;
        GlStateManager.scale(fireScale, fireScale, fireScale);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        float quadHalfWidth = 0.5F;
        float quadOffsetX = 0.0F;
        float remainingHeight = entity.height / fireScale;
        float quadOffsetY = (float)(entity.posY - entity.getEntityBoundingBox().minY);
        GlStateManager.rotate(-this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0F, 0.0F, -0.3F + (int)remainingHeight * 0.02F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        float quadZ = 0.0F;
        int layerIndex = 0;
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);

        while (remainingHeight > 0.0F)
        {
            TextureAtlasSprite textureAtlasSprite = layerIndex % 2 == 0 ? atlasSprite : secondFireSprite;
            this.bindTexture(TextureMap.locationBlocksTexture);
            float minU = textureAtlasSprite.getMinU();
            float minV = textureAtlasSprite.getMinV();
            float maxU = textureAtlasSprite.getMaxU();
            float maxV = textureAtlasSprite.getMaxV();

            if (layerIndex / 2 % 2 == 0)
            {
                float originalMaxU = maxU;
                maxU = minU;
                minU = originalMaxU;
            }

            worldRenderer.pos(quadHalfWidth - quadOffsetX, 0.0F - quadOffsetY, quadZ).tex(maxU, maxV).endVertex();
            worldRenderer.pos(-quadHalfWidth - quadOffsetX, 0.0F - quadOffsetY, quadZ).tex(minU, maxV).endVertex();
            worldRenderer.pos(-quadHalfWidth - quadOffsetX, 1.4F - quadOffsetY, quadZ).tex(minU, minV).endVertex();
            worldRenderer.pos(quadHalfWidth - quadOffsetX, 1.4F - quadOffsetY, quadZ).tex(maxU, minV).endVertex();
            remainingHeight -= 0.45F;
            quadOffsetY -= 0.45F;
            quadHalfWidth *= 0.9F;
            quadZ += 0.03F;
            layerIndex++;
        }

        instance.draw();
        GlStateManager.popMatrix();
        GlStateManager.enableLighting();
    }

    private void renderShadow(Entity entityIn, double x, double y, double z, float shadowAlpha, float partialTicks)
    {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        this.renderManager.renderEngine.bindTexture(shadowTextures);
        World world = this.getWorldFromRenderManager();
        GlStateManager.depthMask(false);
        float shadowSize = this.shadowSize;

        if (entityIn instanceof EntityLiving)
        {
            EntityLiving entityLiving = (EntityLiving)entityIn;
            shadowSize *= entityLiving.getRenderSizeModifier();

            if (entityLiving.isChild())
            {
                shadowSize *= 0.5F;
            }
        }

        double entityX = entityIn.lastTickPosX + (entityIn.posX - entityIn.lastTickPosX) * partialTicks;
        double entityY = entityIn.lastTickPosY + (entityIn.posY - entityIn.lastTickPosY) * partialTicks;
        double entityZ = entityIn.lastTickPosZ + (entityIn.posZ - entityIn.lastTickPosZ) * partialTicks;
        int minBlockX = MathHelper.floor_double(entityX - shadowSize);
        int maxBlockX = MathHelper.floor_double(entityX + shadowSize);
        int minBlockY = MathHelper.floor_double(entityY - shadowSize);
        int maxBlockY = MathHelper.floor_double(entityY);
        int minBlockZ = MathHelper.floor_double(entityZ - shadowSize);
        int maxBlockZ = MathHelper.floor_double(entityZ + shadowSize);
        double renderOffsetX = x - entityX;
        double renderOffsetY = y - entityY;
        double renderOffsetZ = z - entityZ;
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);

        for (BlockPos blockPos : BlockPos.getAllInBoxMutable(new BlockPos(minBlockX, minBlockY, minBlockZ), new BlockPos(maxBlockX, maxBlockY, maxBlockZ)))
        {
            Block block = world.getBlockState(blockPos.down()).getBlock();

            if (block.getRenderType() != -1 && world.getLightFromNeighbors(blockPos) > 3)
            {
                this.renderShadowBlock(block, x, y, z, blockPos, shadowAlpha, shadowSize, renderOffsetX, renderOffsetY, renderOffsetZ);
            }
        }

        instance.draw();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
    }

    private World getWorldFromRenderManager()
    {
        return this.renderManager.worldObj;
    }

    private void renderShadowBlock(
        Block blockIn,
        double entityRenderX,
        double entityRenderY,
        double entityRenderZ,
        BlockPos pos,
        float shadowAlpha,
        float shadowRadius,
        double renderOffsetX,
        double renderOffsetY,
        double renderOffsetZ
    )
    {
        if (blockIn.isFullCube())
        {
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            double blockAlpha = (shadowAlpha - (entityRenderY - (pos.getY() + renderOffsetY)) / 2.0) * 0.5 * this.getWorldFromRenderManager().getLightBrightness(pos);

            if (!(blockAlpha < 0.0))
            {
                if (blockAlpha > 1.0)
                {
                    blockAlpha = 1.0;
                }

                double x = pos.getX() + blockIn.getBlockBoundsMinX() + renderOffsetX;
                double maxX = pos.getX() + blockIn.getBlockBoundsMaxX() + renderOffsetX;
                double y = pos.getY() + blockIn.getBlockBoundsMinY() + renderOffsetY + 0.015625;
                double z = pos.getZ() + blockIn.getBlockBoundsMinZ() + renderOffsetZ;
                double maxZ = pos.getZ() + blockIn.getBlockBoundsMaxZ() + renderOffsetZ;
                float uAtMinX = (float)((entityRenderX - x) / 2.0 / shadowRadius + 0.5);
                float uAtMaxX = (float)((entityRenderX - maxX) / 2.0 / shadowRadius + 0.5);
                float vAtMinZ = (float)((entityRenderZ - z) / 2.0 / shadowRadius + 0.5);
                float vAtMaxZ = (float)((entityRenderZ - maxZ) / 2.0 / shadowRadius + 0.5);
                worldRenderer.pos(x, y, z).tex(uAtMinX, vAtMinZ).color(1.0F, 1.0F, 1.0F, (float)blockAlpha).endVertex();
                worldRenderer.pos(x, y, maxZ).tex(uAtMinX, vAtMaxZ).color(1.0F, 1.0F, 1.0F, (float)blockAlpha).endVertex();
                worldRenderer.pos(maxX, y, maxZ).tex(uAtMaxX, vAtMaxZ).color(1.0F, 1.0F, 1.0F, (float)blockAlpha).endVertex();
                worldRenderer.pos(maxX, y, z).tex(uAtMaxX, vAtMinZ).color(1.0F, 1.0F, 1.0F, (float)blockAlpha).endVertex();
            }
        }
    }

    public static void renderOffsetAABB(AxisAlignedBB boundingBox, double x, double y, double z)
    {
        GlStateManager.disableTexture2D();
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        worldRenderer.setTranslation(x, y, z);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_NORMAL);
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ)
        .normal(0.0F, 0.0F, -1.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ)
        .normal(0.0F, 0.0F, -1.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.minZ)
        .normal(0.0F, 0.0F, -1.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ)
        .normal(0.0F, 0.0F, -1.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.maxZ).normal(0.0F, 0.0F, 1.0F).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ).normal(0.0F, 0.0F, 1.0F).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ).normal(0.0F, 0.0F, 1.0F).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ).normal(0.0F, 0.0F, 1.0F).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ)
        .normal(0.0F, -1.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.minZ)
        .normal(0.0F, -1.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ)
        .normal(0.0F, -1.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.maxZ)
        .normal(0.0F, -1.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ).normal(0.0F, 1.0F, 0.0F).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ).normal(0.0F, 1.0F, 0.0F).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ).normal(0.0F, 1.0F, 0.0F).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ).normal(0.0F, 1.0F, 0.0F).endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.maxZ)
        .normal(-1.0F, 0.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ)
        .normal(-1.0F, 0.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.maxY, boundingBox.minZ)
        .normal(-1.0F, 0.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.minX, boundingBox.minY, boundingBox.minZ)
        .normal(-1.0F, 0.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.minZ).normal(1.0F, 0.0F, 0.0F).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ).normal(1.0F, 0.0F, 0.0F).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ).normal(1.0F, 0.0F, 0.0F).endVertex();
        worldRenderer.pos(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ).normal(1.0F, 0.0F, 0.0F).endVertex();
        instance.draw();
        worldRenderer.setTranslation(0.0, 0.0, 0.0);
        GlStateManager.enableTexture2D();
    }

    public void doRenderShadowAndFire(Entity entityIn, double x, double y, double z, float yaw, float partialTicks)
    {
        if (this.renderManager.options != null)
        {
            if (this.renderManager.options.entityShadows && this.shadowSize > 0.0F && !entityIn.isInvisible() && this.renderManager.isRenderShadow())
            {
                double distanceToCamera = this.renderManager.getDistanceToCamera(entityIn.posX, entityIn.posY, entityIn.posZ);
                float shadowAlpha = (float)((1.0 - distanceToCamera / 256.0) * this.shadowOpaque);

                if (shadowAlpha > 0.0F)
                {
                    this.renderShadow(entityIn, x, y, z, shadowAlpha, partialTicks);
                }
            }

            if (entityIn.canRenderOnFire() && (!(entityIn instanceof EntityPlayer) || !((EntityPlayer)entityIn).isSpectator()))
            {
                this.renderEntityOnFire(entityIn, x, y, z, partialTicks);
            }
        }
    }

    public FontRenderer getFontRendererFromRenderManager()
    {
        return this.renderManager.getFontRenderer();
    }

    protected void renderLivingLabel(T entityIn, String str, double x, double y, double z, int maxDistance)
    {
        double distanceSqToEntity = entityIn.getDistanceSqToEntity(this.renderManager.livingPlayer);

        if (!(distanceSqToEntity > maxDistance * maxDistance))
        {
            FontRenderer fontRenderer = this.getFontRendererFromRenderManager();
            float baseScale = 1.6F;
            float labelScale = 0.016666668F * baseScale;
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)x + 0.0F, (float)y + entityIn.height + 0.5F, (float)z);
            GL11.glNormal3f(0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(-this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(-labelScale, -labelScale, labelScale);
            GlStateManager.disableLighting();
            GlStateManager.depthMask(false);
            GlStateManager.disableDepth();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            int textOffsetY = 0;

            if (str.equals("deadmau5"))
            {
                textOffsetY = -10;
            }

            int halfTextWidth = fontRenderer.getStringWidth(str) / 2;
            GlStateManager.disableTexture2D();
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_COLOR);
            worldRenderer.pos(-halfTextWidth - 1, -1 + textOffsetY, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
            worldRenderer.pos(-halfTextWidth - 1, 8 + textOffsetY, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
            worldRenderer.pos(halfTextWidth + 1, 8 + textOffsetY, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
            worldRenderer.pos(halfTextWidth + 1, -1 + textOffsetY, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
            instance.draw();
            GlStateManager.enableTexture2D();
            fontRenderer.drawString(str, -fontRenderer.getStringWidth(str) / 2, textOffsetY, 553648127);
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            fontRenderer.drawString(str, -fontRenderer.getStringWidth(str) / 2, textOffsetY, -1);
            GlStateManager.enableLighting();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    public RenderManager getRenderManager()
    {
        return this.renderManager;
    }
}
