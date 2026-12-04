package net.minecraft.client.renderer.entity;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class RenderPainting extends Render<EntityPainting>
{
    private static final ResourceLocation KRISTOFFER_PAINTING_TEXTURE = new ResourceLocation("textures/painting/paintings_kristoffer_zetterstrand.png");

    public RenderPainting(RenderManager renderManagerIn)
    {
        super(renderManagerIn);
    }

    public void doRender(EntityPainting entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - entityYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.enableRescaleNormal();
        this.bindEntityTexture(entity);
        EntityPainting.EnumArt entitypainting$enumart = entity.art;
        float pixelScale = 0.0625F;
        GlStateManager.scale(pixelScale, pixelScale, pixelScale);
        this.renderPainting(
            entity,
            entitypainting$enumart.sizeX,
            entitypainting$enumart.sizeY,
            entitypainting$enumart.offsetX,
            entitypainting$enumart.offsetY
        );
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    protected ResourceLocation getEntityTexture(EntityPainting entity)
    {
        return KRISTOFFER_PAINTING_TEXTURE;
    }

    private void renderPainting(EntityPainting painting, int width, int height, int textureU, int textureV)
    {
        float originX = -width / 2.0F;
        float originY = -height / 2.0F;
        float z = 0.5F;
        float backMinU = 0.75F;
        float backMaxU = 0.8125F;
        float backMinV = 0.0F;
        float backMaxV = 0.0625F;
        float horizontalEdgeMinU = 0.75F;
        float horizontalEdgeMaxU = 0.8125F;
        float horizontalEdgeMinV = 0.001953125F;
        float horizontalEdgeMaxV = 0.001953125F;
        float verticalEdgeMinU = 0.7519531F;
        float verticalEdgeMaxU = 0.7519531F;
        float verticalEdgeMinV = 0.0F;
        float verticalEdgeMaxV = 0.0625F;

        for (int index = 0; index < width / 16; index++)
        {
            for (int tileRow = 0; tileRow < height / 16; tileRow++)
            {
                float x = originX + (index + 1) * 16;
                float tileMinX = originX + index * 16;
                float y = originY + (tileRow + 1) * 16;
                float tileMinY = originY + tileRow * 16;
                this.setLightmap(painting, (x + tileMinX) / 2.0F, (y + tileMinY) / 2.0F);
                float uAtMinX = (textureU + width - index * 16) / 256.0F;
                float uAtMaxX = (textureU + width - (index + 1) * 16) / 256.0F;
                float vAtMinY = (textureV + height - tileRow * 16) / 256.0F;
                float vAtMaxY = (textureV + height - (tileRow + 1) * 16) / 256.0F;
                Tessellator instance = Tessellator.getInstance();
                WorldRenderer worldRenderer = instance.getWorldRenderer();
                worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_NORMAL);
                worldRenderer.pos(x, tileMinY, -z).tex(uAtMaxX, vAtMinY).normal(0.0F, 0.0F, -1.0F).endVertex();
                worldRenderer.pos(tileMinX, tileMinY, -z).tex(uAtMinX, vAtMinY).normal(0.0F, 0.0F, -1.0F).endVertex();
                worldRenderer.pos(tileMinX, y, -z).tex(uAtMinX, vAtMaxY).normal(0.0F, 0.0F, -1.0F).endVertex();
                worldRenderer.pos(x, y, -z).tex(uAtMaxX, vAtMaxY).normal(0.0F, 0.0F, -1.0F).endVertex();
                worldRenderer.pos(x, y, z).tex(backMinU, backMinV).normal(0.0F, 0.0F, 1.0F).endVertex();
                worldRenderer.pos(tileMinX, y, z).tex(backMaxU, backMinV).normal(0.0F, 0.0F, 1.0F).endVertex();
                worldRenderer.pos(tileMinX, tileMinY, z).tex(backMaxU, backMaxV).normal(0.0F, 0.0F, 1.0F).endVertex();
                worldRenderer.pos(x, tileMinY, z).tex(backMinU, backMaxV).normal(0.0F, 0.0F, 1.0F).endVertex();
                worldRenderer.pos(x, y, -z).tex(horizontalEdgeMinU, horizontalEdgeMinV).normal(0.0F, 1.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, y, -z).tex(horizontalEdgeMaxU, horizontalEdgeMinV).normal(0.0F, 1.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, y, z).tex(horizontalEdgeMaxU, horizontalEdgeMaxV).normal(0.0F, 1.0F, 0.0F).endVertex();
                worldRenderer.pos(x, y, z).tex(horizontalEdgeMinU, horizontalEdgeMaxV).normal(0.0F, 1.0F, 0.0F).endVertex();
                worldRenderer.pos(x, tileMinY, z).tex(horizontalEdgeMinU, horizontalEdgeMinV).normal(0.0F, -1.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, tileMinY, z).tex(horizontalEdgeMaxU, horizontalEdgeMinV).normal(0.0F, -1.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, tileMinY, -z).tex(horizontalEdgeMaxU, horizontalEdgeMaxV).normal(0.0F, -1.0F, 0.0F).endVertex();
                worldRenderer.pos(x, tileMinY, -z).tex(horizontalEdgeMinU, horizontalEdgeMaxV).normal(0.0F, -1.0F, 0.0F).endVertex();
                worldRenderer.pos(x, y, z).tex(verticalEdgeMaxU, verticalEdgeMinV).normal(-1.0F, 0.0F, 0.0F).endVertex();
                worldRenderer.pos(x, tileMinY, z).tex(verticalEdgeMaxU, verticalEdgeMaxV).normal(-1.0F, 0.0F, 0.0F).endVertex();
                worldRenderer.pos(x, tileMinY, -z).tex(verticalEdgeMinU, verticalEdgeMaxV).normal(-1.0F, 0.0F, 0.0F).endVertex();
                worldRenderer.pos(x, y, -z).tex(verticalEdgeMinU, verticalEdgeMinV).normal(-1.0F, 0.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, y, -z).tex(verticalEdgeMaxU, verticalEdgeMinV).normal(1.0F, 0.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, tileMinY, -z).tex(verticalEdgeMaxU, verticalEdgeMaxV).normal(1.0F, 0.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, tileMinY, z).tex(verticalEdgeMinU, verticalEdgeMaxV).normal(1.0F, 0.0F, 0.0F).endVertex();
                worldRenderer.pos(tileMinX, y, z).tex(verticalEdgeMinU, verticalEdgeMinV).normal(1.0F, 0.0F, 0.0F).endVertex();
                instance.draw();
            }
        }
    }

    private void setLightmap(EntityPainting painting, float tileCenterX, float tileCenterY)
    {
        int x = MathHelper.floor_double(painting.posX);
        int y = MathHelper.floor_double(painting.posY + tileCenterY / 16.0F);
        int z = MathHelper.floor_double(painting.posZ);
        EnumFacing facingDirection = painting.facingDirection;

        if (facingDirection == EnumFacing.NORTH)
        {
            x = MathHelper.floor_double(painting.posX + tileCenterX / 16.0F);
        }

        if (facingDirection == EnumFacing.WEST)
        {
            z = MathHelper.floor_double(painting.posZ - tileCenterX / 16.0F);
        }

        if (facingDirection == EnumFacing.SOUTH)
        {
            x = MathHelper.floor_double(painting.posX - tileCenterX / 16.0F);
        }

        if (facingDirection == EnumFacing.EAST)
        {
            z = MathHelper.floor_double(painting.posZ + tileCenterX / 16.0F);
        }

        int combinedLight = this.renderManager.worldObj.getCombinedLight(new BlockPos(x, y, z), 0);
        int blockLight = combinedLight % 65536;
        int skyLight = combinedLight / 65536;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, blockLight, skyLight);
        GlStateManager.color(1.0F, 1.0F, 1.0F);
    }
}
