package net.minecraft.client.renderer.tileentity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureCompass;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.MapData;
import org.lwjgl.opengl.GL11;

public class RenderItemFrame extends Render<EntityItemFrame>
{
    private static final ResourceLocation mapBackgroundTextures = new ResourceLocation("textures/map/map_background.png");
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ModelResourceLocation itemFrameModel = new ModelResourceLocation("item_frame", "normal");
    private final ModelResourceLocation mapModel = new ModelResourceLocation("item_frame", "map");
    private RenderItem itemRenderer;

    public RenderItemFrame(RenderManager renderManagerIn, RenderItem itemRendererIn)
    {
        super(renderManagerIn);
        this.itemRenderer = itemRendererIn;
    }

    public void doRender(EntityItemFrame entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        GlStateManager.pushMatrix();
        BlockPos hangingPosition = entity.getHangingPosition();
        double blockRenderX = hangingPosition.getX() - entity.posX + x;
        double blockRenderY = hangingPosition.getY() - entity.posY + y;
        double blockRenderZ = hangingPosition.getZ() - entity.posZ + z;
        GlStateManager.translate(blockRenderX + 0.5, blockRenderY + 0.5, blockRenderZ + 0.5);
        GlStateManager.rotate(180.0F - entity.rotationYaw, 0.0F, 1.0F, 0.0F);
        this.renderManager.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        BlockRendererDispatcher blockRendererDispatcher = this.mc.getBlockRendererDispatcher();
        ModelManager modelManager = blockRendererDispatcher.getBlockModelShapes().getModelManager();
        IBakedModel bakedModel;

        if (entity.getDisplayedItem() != null && entity.getDisplayedItem().getItem() == Items.filled_map)
        {
            bakedModel = modelManager.getModel(this.mapModel);
        }
        else
        {
            bakedModel = modelManager.getModel(this.itemFrameModel);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        blockRendererDispatcher.getBlockModelRenderer().renderModelBrightnessColor(bakedModel, 1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
        GlStateManager.translate(0.0F, 0.0F, 0.4375F);
        this.renderItem(entity);
        GlStateManager.popMatrix();
        this.renderName(
            entity,
            x + entity.facingDirection.getFrontOffsetX() * 0.3F,
            y - 0.25,
            z + entity.facingDirection.getFrontOffsetZ() * 0.3F
        );
    }

    protected ResourceLocation getEntityTexture(EntityItemFrame entity)
    {
        return null;
    }

    private void renderItem(EntityItemFrame itemFrame)
    {
        ItemStack displayedItem = itemFrame.getDisplayedItem();

        if (displayedItem != null)
        {
            EntityItem entityItem = new EntityItem(itemFrame.worldObj, 0.0, 0.0, 0.0, displayedItem);
            Item item = entityItem.getEntityItem().getItem();
            entityItem.getEntityItem().stackSize = 1;
            entityItem.hoverStart = 0.0F;
            GlStateManager.pushMatrix();
            GlStateManager.disableLighting();
            int rotation = itemFrame.getRotation();

            if (item == Items.filled_map)
            {
                rotation = rotation % 4 * 2;
            }

            GlStateManager.rotate(rotation * 360.0F / 8.0F, 0.0F, 0.0F, 1.0F);

            if (item == Items.filled_map)
            {
                this.renderManager.renderEngine.bindTexture(mapBackgroundTextures);
                GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
                float x = 0.0078125F;
                GlStateManager.scale(x, x, x);
                GlStateManager.translate(-64.0F, -64.0F, 0.0F);
                MapData mapData = Items.filled_map.getMapData(entityItem.getEntityItem(), itemFrame.worldObj);
                GlStateManager.translate(0.0F, 0.0F, -1.0F);

                if (mapData != null)
                {
                    this.mc.entityRenderer.getMapItemRenderer().renderMap(mapData, true);
                }
            }
            else
            {
                TextureAtlasSprite textureAtlasSprite = null;

                if (item == Items.compass)
                {
                    textureAtlasSprite = this.mc.getTextureMapBlocks().getAtlasSprite(TextureCompass.locationSprite);
                    this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);

                    if (textureAtlasSprite instanceof TextureCompass)
                    {
                        TextureCompass textureCompass = (TextureCompass)textureAtlasSprite;
                        double currentAngle = textureCompass.currentAngle;
                        double angleDelta = textureCompass.angleDelta;
                        textureCompass.currentAngle = 0.0;
                        textureCompass.angleDelta = 0.0;
                        textureCompass.updateCompass(
                            itemFrame.worldObj,
                            itemFrame.posX,
                            itemFrame.posZ,
                            MathHelper.wrapAngleTo180_float(180 + itemFrame.facingDirection.getHorizontalIndex() * 90),
                            false,
                            true
                        );
                        textureCompass.currentAngle = currentAngle;
                        textureCompass.angleDelta = angleDelta;
                    }
                    else
                    {
                        textureAtlasSprite = null;
                    }
                }

                GlStateManager.scale(0.5F, 0.5F, 0.5F);

                if (!this.itemRenderer.shouldRenderItemIn3D(entityItem.getEntityItem()) || item instanceof ItemSkull)
                {
                    GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
                }

                GlStateManager.pushAttrib();
                RenderHelper.enableStandardItemLighting();
                this.itemRenderer.renderItem(entityItem.getEntityItem(), ItemCameraTransforms.TransformType.FIXED);
                RenderHelper.disableStandardItemLighting();
                GlStateManager.popAttrib();

                if (textureAtlasSprite != null && textureAtlasSprite.getFrameCount() > 0)
                {
                    textureAtlasSprite.updateAnimation();
                }
            }

            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }

    protected void renderName(EntityItemFrame entity, double x, double y, double z)
    {
        if (Minecraft.isGuiEnabled()
                && entity.getDisplayedItem() != null
                && entity.getDisplayedItem().hasDisplayName()
                && this.renderManager.pointedEntity == entity)
        {
            float scaleMultiplier = 1.6F;
            float labelScale = 0.016666668F * scaleMultiplier;
            double distanceSqToEntity = entity.getDistanceSqToEntity(this.renderManager.livingPlayer);
            float nameRenderDistance = entity.isSneaking() ? 32.0F : 64.0F;

            if (distanceSqToEntity < nameRenderDistance * nameRenderDistance)
            {
                String displayName = entity.getDisplayedItem().getDisplayName();

                if (entity.isSneaking())
                {
                    FontRenderer fontRenderer = this.getFontRendererFromRenderManager();
                    GlStateManager.pushMatrix();
                    GlStateManager.translate((float)x + 0.0F, (float)y + entity.height + 0.5F, (float)z);
                    GL11.glNormal3f(0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
                    GlStateManager.scale(-labelScale, -labelScale, labelScale);
                    GlStateManager.disableLighting();
                    GlStateManager.translate(0.0F, 0.25F / labelScale, 0.0F);
                    GlStateManager.depthMask(false);
                    GlStateManager.enableBlend();
                    GlStateManager.blendFunc(770, 771);
                    Tessellator instance = Tessellator.getInstance();
                    WorldRenderer worldRenderer = instance.getWorldRenderer();
                    int halfTextWidth = fontRenderer.getStringWidth(displayName) / 2;
                    GlStateManager.disableTexture2D();
                    worldRenderer.begin(7, DefaultVertexFormats.POSITION_COLOR);
                    worldRenderer.pos(-halfTextWidth - 1, -1.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
                    worldRenderer.pos(-halfTextWidth - 1, 8.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
                    worldRenderer.pos(halfTextWidth + 1, 8.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
                    worldRenderer.pos(halfTextWidth + 1, -1.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).endVertex();
                    instance.draw();
                    GlStateManager.enableTexture2D();
                    GlStateManager.depthMask(true);
                    fontRenderer.drawString(displayName, -fontRenderer.getStringWidth(displayName) / 2, 0, 553648127);
                    GlStateManager.enableLighting();
                    GlStateManager.disableBlend();
                    GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                    GlStateManager.popMatrix();
                }
                else
                {
                    this.renderLivingLabel(entity, displayName, x, y, z, 64);
                }
            }
        }
    }
}
