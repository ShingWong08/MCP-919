package net.minecraft.client.renderer;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.MapData;
import org.lwjgl.opengl.GL11;

public class ItemRenderer
{
    private static final ResourceLocation RES_MAP_BACKGROUND = new ResourceLocation("textures/map/map_background.png");
    private static final ResourceLocation RES_UNDERWATER_OVERLAY = new ResourceLocation("textures/misc/underwater.png");
    private final Minecraft mc;
    private ItemStack itemToRender;
    private float equippedProgress;
    private float prevEquippedProgress;
    private final RenderManager renderManager;
    private final RenderItem itemRenderer;
    private int equippedItemSlot = -1;

    public ItemRenderer(Minecraft mcIn)
    {
        this.mc = mcIn;
        this.renderManager = mcIn.getRenderManager();
        this.itemRenderer = mcIn.getRenderItem();
    }

    public void renderItem(EntityLivingBase entityIn, ItemStack heldStack, ItemCameraTransforms.TransformType transform)
    {
        if (heldStack != null)
        {
            Item item = heldStack.getItem();
            Block block = Block.getBlockFromItem(item);
            GlStateManager.pushMatrix();

            if (this.itemRenderer.shouldRenderItemIn3D(heldStack))
            {
                GlStateManager.scale(2.0F, 2.0F, 2.0F);

                if (this.isBlockTranslucent(block))
                {
                    GlStateManager.depthMask(false);
                }
            }

            this.itemRenderer.renderItemModelForEntity(heldStack, entityIn, transform);

            if (this.isBlockTranslucent(block))
            {
                GlStateManager.depthMask(true);
            }

            GlStateManager.popMatrix();
        }
    }

    private boolean isBlockTranslucent(Block blockIn)
    {
        return blockIn != null && blockIn.getBlockLayer() == EnumWorldBlockLayer.TRANSLUCENT;
    }

    private void rotateArroundXAndY(float angle, float angleY)
    {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(angle, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(angleY, 0.0F, 1.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void setLightMapFromPlayer(AbstractClientPlayer clientPlayer)
    {
        int combinedLight = this.mc
                .theWorld
                .getCombinedLight(new BlockPos(clientPlayer.posX, clientPlayer.posY + clientPlayer.getEyeHeight(), clientPlayer.posZ), 0);
        float x = combinedLight & 65535;
        float y = combinedLight >> 16;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
    }

    private void rotateWithPlayerRotations(EntityPlayerSP entityplayerspIn, float partialTicks)
    {
        float armPitch = entityplayerspIn.prevRenderArmPitch + (entityplayerspIn.renderArmPitch - entityplayerspIn.prevRenderArmPitch) * partialTicks;
        float armYaw = entityplayerspIn.prevRenderArmYaw + (entityplayerspIn.renderArmYaw - entityplayerspIn.prevRenderArmYaw) * partialTicks;
        GlStateManager.rotate((entityplayerspIn.rotationPitch - armPitch) * 0.1F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate((entityplayerspIn.rotationYaw - armYaw) * 0.1F, 0.0F, 1.0F, 0.0F);
    }

    private float getMapAngleFromPitch(float pitch)
    {
        float pitchFactor = 1.0F - pitch / 45.0F + 0.1F;
        pitchFactor = MathHelper.clamp_float(pitchFactor, 0.0F, 1.0F);
        return -MathHelper.cos(pitchFactor * (float) Math.PI) * 0.5F + 0.5F;
    }

    private void renderRightArm(RenderPlayer renderPlayerIn)
    {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(54.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(64.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(-62.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.translate(0.25F, -0.85F, 0.75F);
        renderPlayerIn.renderRightArm(this.mc.thePlayer);
        GlStateManager.popMatrix();
    }

    private void renderLeftArm(RenderPlayer renderPlayerIn)
    {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(92.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(45.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(41.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.translate(-0.3F, -1.1F, 0.45F);
        renderPlayerIn.renderLeftArm(this.mc.thePlayer);
        GlStateManager.popMatrix();
    }

    private void renderPlayerArms(AbstractClientPlayer clientPlayer)
    {
        this.mc.getTextureManager().bindTexture(clientPlayer.getLocationSkin());
        Render<AbstractClientPlayer> entityRenderObject = this.renderManager.getEntityRenderObject(this.mc.thePlayer);
        RenderPlayer renderPlayer = (RenderPlayer)entityRenderObject;

        if (!clientPlayer.isInvisible())
        {
            GlStateManager.disableCull();
            this.renderRightArm(renderPlayer);
            this.renderLeftArm(renderPlayer);
            GlStateManager.enableCull();
        }
    }

    private void renderItemMap(AbstractClientPlayer clientPlayer, float pitch, float equipmentProgress, float swingProgress)
    {
        float x = -0.4F * MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI);
        float y = 0.2F * MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI * 2.0F);
        float z = -0.2F * MathHelper.sin(swingProgress * (float) Math.PI);
        GlStateManager.translate(x, y, z);
        float mapAngle = this.getMapAngleFromPitch(pitch);
        GlStateManager.translate(0.0F, 0.04F, -0.72F);
        GlStateManager.translate(0.0F, equipmentProgress * -1.2F, 0.0F);
        GlStateManager.translate(0.0F, mapAngle * -0.5F, 0.0F);
        GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(mapAngle * -85.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(0.0F, 1.0F, 0.0F, 0.0F);
        this.renderPlayerArms(clientPlayer);
        float swingCurveSquared = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        float swingCurveRoot = MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI);
        GlStateManager.rotate(swingCurveSquared * -20.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(swingCurveRoot * -20.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(swingCurveRoot * -80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.38F, 0.38F, 0.38F);
        GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(0.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(-1.0F, -1.0F, 0.0F);
        GlStateManager.scale(0.015625F, 0.015625F, 0.015625F);
        this.mc.getTextureManager().bindTexture(RES_MAP_BACKGROUND);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        GL11.glNormal3f(0.0F, 0.0F, -1.0F);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-7.0, 135.0, 0.0).tex(0.0, 1.0).endVertex();
        worldRenderer.pos(135.0, 135.0, 0.0).tex(1.0, 1.0).endVertex();
        worldRenderer.pos(135.0, -7.0, 0.0).tex(1.0, 0.0).endVertex();
        worldRenderer.pos(-7.0, -7.0, 0.0).tex(0.0, 0.0).endVertex();
        instance.draw();
        MapData mapData = Items.filled_map.getMapData(this.itemToRender, this.mc.theWorld);

        if (mapData != null)
        {
            this.mc.entityRenderer.getMapItemRenderer().renderMap(mapData, false);
        }
    }

    private void renderPlayerArm(AbstractClientPlayer clientPlayer, float equipProgress, float swingProgress)
    {
        float x = -0.3F * MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI);
        float y = 0.4F * MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI * 2.0F);
        float z = -0.4F * MathHelper.sin(swingProgress * (float) Math.PI);
        GlStateManager.translate(x, y, z);
        GlStateManager.translate(0.64000005F, -0.6F, -0.71999997F);
        GlStateManager.translate(0.0F, equipProgress * -0.6F, 0.0F);
        GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
        float swingCurveSquared = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        float swingCurveRoot = MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI);
        GlStateManager.rotate(swingCurveRoot * 70.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(swingCurveSquared * -20.0F, 0.0F, 0.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(clientPlayer.getLocationSkin());
        GlStateManager.translate(-1.0F, 3.6F, 3.5F);
        GlStateManager.rotate(120.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(200.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(-135.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(1.0F, 1.0F, 1.0F);
        GlStateManager.translate(5.6F, 0.0F, 0.0F);
        Render<AbstractClientPlayer> entityRenderObject = this.renderManager.getEntityRenderObject(this.mc.thePlayer);
        GlStateManager.disableCull();
        RenderPlayer renderPlayer = (RenderPlayer)entityRenderObject;
        renderPlayer.renderRightArm(this.mc.thePlayer);
        GlStateManager.enableCull();
    }

    private void doItemUsedTransformations(float swingProgress)
    {
        float x = -0.4F * MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI);
        float y = 0.2F * MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI * 2.0F);
        float z = -0.2F * MathHelper.sin(swingProgress * (float) Math.PI);
        GlStateManager.translate(x, y, z);
    }

    private void performDrinking(AbstractClientPlayer clientPlayer, float partialTicks)
    {
        float useTicksLeft = clientPlayer.getItemInUseCount() - partialTicks + 1.0F;
        float remainingUseFraction = useTicksLeft / this.itemToRender.getMaxItemUseDuration();
        float y = MathHelper.abs(MathHelper.cos(useTicksLeft / 4.0F * (float) Math.PI) * 0.1F);

        if (remainingUseFraction >= 0.8F)
        {
            y = 0.0F;
        }

        GlStateManager.translate(0.0F, y, 0.0F);
        float liftProgress = 1.0F - (float)Math.pow(remainingUseFraction, 27.0);
        GlStateManager.translate(liftProgress * 0.6F, liftProgress * -0.5F, liftProgress * 0.0F);
        GlStateManager.rotate(liftProgress * 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(liftProgress * 10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(liftProgress * 30.0F, 0.0F, 0.0F, 1.0F);
    }

    private void transformFirstPersonItem(float equipProgress, float swingProgress)
    {
        GlStateManager.translate(0.56F, -0.52F, -0.71999997F);
        GlStateManager.translate(0.0F, equipProgress * -0.6F, 0.0F);
        GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
        float swingCurveSquared = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        float swingCurveRoot = MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI);
        GlStateManager.rotate(swingCurveSquared * -20.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(swingCurveRoot * -20.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(swingCurveRoot * -80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.4F, 0.4F, 0.4F);
    }

    private void doBowTransformations(float partialTicks, AbstractClientPlayer clientPlayer)
    {
        GlStateManager.rotate(-18.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(-12.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-8.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(-0.9F, 0.2F, 0.0F);
        float drawTicks = this.itemToRender.getMaxItemUseDuration() - (clientPlayer.getItemInUseCount() - partialTicks + 1.0F);
        float drawStrength = drawTicks / 20.0F;
        drawStrength = (drawStrength * drawStrength + drawStrength * 2.0F) / 3.0F;

        if (drawStrength > 1.0F)
        {
            drawStrength = 1.0F;
        }

        if (drawStrength > 0.1F)
        {
            float shakeWave = MathHelper.sin((drawTicks - 0.1F) * 1.3F);
            float shakeStrength = drawStrength - 0.1F;
            float shakeOffset = shakeWave * shakeStrength;
            GlStateManager.translate(shakeOffset * 0.0F, shakeOffset * 0.01F, shakeOffset * 0.0F);
        }

        GlStateManager.translate(drawStrength * 0.0F, drawStrength * 0.0F, drawStrength * 0.1F);
        GlStateManager.scale(1.0F, 1.0F, 1.0F + drawStrength * 0.2F);
    }

    private void doBlockTransformations()
    {
        GlStateManager.translate(-0.5F, 0.2F, 0.0F);
        GlStateManager.rotate(30.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(60.0F, 0.0F, 1.0F, 0.0F);
    }

    public void renderItemInFirstPerson(float partialTicks)
    {
        float equipmentProgress = 1.0F - (this.prevEquippedProgress + (this.equippedProgress - this.prevEquippedProgress) * partialTicks);
        AbstractClientPlayer thePlayer = this.mc.thePlayer;
        float swingProgress = thePlayer.getSwingProgress(partialTicks);
        float angle = thePlayer.prevRotationPitch + (thePlayer.rotationPitch - thePlayer.prevRotationPitch) * partialTicks;
        float angleY = thePlayer.prevRotationYaw + (thePlayer.rotationYaw - thePlayer.prevRotationYaw) * partialTicks;
        this.rotateArroundXAndY(angle, angleY);
        this.setLightMapFromPlayer(thePlayer);
        this.rotateWithPlayerRotations((EntityPlayerSP)thePlayer, partialTicks);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();

        if (this.itemToRender != null)
        {
            if (this.itemToRender.getItem() == Items.filled_map)
            {
                this.renderItemMap(thePlayer, angle, equipmentProgress, swingProgress);
            }
            else if (thePlayer.getItemInUseCount() > 0)
            {
                EnumAction itemUseAction = this.itemToRender.getItemUseAction();

                switch (itemUseAction)
                {
                    case NONE:
                        this.transformFirstPersonItem(equipmentProgress, 0.0F);
                        break;

                    case EAT:
                    case DRINK:
                        this.performDrinking(thePlayer, partialTicks);
                        this.transformFirstPersonItem(equipmentProgress, 0.0F);
                        break;

                    case BLOCK:
                        this.transformFirstPersonItem(equipmentProgress, 0.0F);
                        this.doBlockTransformations();
                        break;

                    case BOW:
                        this.transformFirstPersonItem(equipmentProgress, 0.0F);
                        this.doBowTransformations(partialTicks, thePlayer);
                }
            }
            else
            {
                this.doItemUsedTransformations(swingProgress);
                this.transformFirstPersonItem(equipmentProgress, swingProgress);
            }

            this.renderItem(thePlayer, this.itemToRender, ItemCameraTransforms.TransformType.FIRST_PERSON);
        }
        else if (!thePlayer.isInvisible())
        {
            this.renderPlayerArm(thePlayer, equipmentProgress, swingProgress);
        }

        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
    }

    public void renderOverlays(float partialTicks)
    {
        GlStateManager.disableAlpha();

        if (this.mc.thePlayer.isEntityInsideOpaqueBlock())
        {
            IBlockState blockState = this.mc.theWorld.getBlockState(new BlockPos(this.mc.thePlayer));
            EntityPlayer thePlayer = this.mc.thePlayer;

            for (int index = 0; index < 8; index++)
            {
                double x = thePlayer.posX + ((index >> 0) % 2 - 0.5F) * thePlayer.width * 0.8F;
                double sampleY = thePlayer.posY + ((index >> 1) % 2 - 0.5F) * 0.1F;
                double z = thePlayer.posZ + ((index >> 2) % 2 - 0.5F) * thePlayer.width * 0.8F;
                BlockPos blockPos = new BlockPos(x, sampleY + thePlayer.getEyeHeight(), z);
                IBlockState sampledState = this.mc.theWorld.getBlockState(blockPos);

                if (sampledState.getBlock().isVisuallyOpaque())
                {
                    blockState = sampledState;
                }
            }

            if (blockState.getBlock().getRenderType() != -1)
            {
                this.renderBlockInHand(partialTicks, this.mc.getBlockRendererDispatcher().getBlockModelShapes().getTexture(blockState));
            }
        }

        if (!this.mc.thePlayer.isSpectator())
        {
            if (this.mc.thePlayer.isInsideOfMaterial(Material.water))
            {
                this.renderWaterOverlayTexture(partialTicks);
            }

            if (this.mc.thePlayer.isBurning())
            {
                this.renderFireInFirstPerson(partialTicks);
            }
        }

        GlStateManager.enableAlpha();
    }

    private void renderBlockInHand(float partialTicks, TextureAtlasSprite atlas)
    {
        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        float overlayBrightness = 0.1F;
        GlStateManager.color(0.1F, 0.1F, 0.1F, 0.5F);
        GlStateManager.pushMatrix();
        float minX = -1.0F;
        float maxX = 1.0F;
        float minY = -1.0F;
        float maxY = 1.0F;
        float depthZ = -0.5F;
        float minU = atlas.getMinU();
        float maxU = atlas.getMaxU();
        float minV = atlas.getMinV();
        float maxV = atlas.getMaxV();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-1.0, -1.0, -0.5).tex(maxU, maxV).endVertex();
        worldRenderer.pos(1.0, -1.0, -0.5).tex(minU, maxV).endVertex();
        worldRenderer.pos(1.0, 1.0, -0.5).tex(minU, minV).endVertex();
        worldRenderer.pos(-1.0, 1.0, -0.5).tex(maxU, minV).endVertex();
        instance.draw();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderWaterOverlayTexture(float partialTicks)
    {
        this.mc.getTextureManager().bindTexture(RES_UNDERWATER_OVERLAY);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        float brightness = this.mc.thePlayer.getBrightness(partialTicks);
        GlStateManager.color(brightness, brightness, brightness, 0.5F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.pushMatrix();
        float textureScale = 4.0F;
        float minX = -1.0F;
        float maxX = 1.0F;
        float minY = -1.0F;
        float maxY = 1.0F;
        float depthZ = -0.5F;
        float textureOffsetU = -this.mc.thePlayer.rotationYaw / 64.0F;
        float textureOffsetV = this.mc.thePlayer.rotationPitch / 64.0F;
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-1.0, -1.0, -0.5).tex(4.0F + textureOffsetU, 4.0F + textureOffsetV).endVertex();
        worldRenderer.pos(1.0, -1.0, -0.5).tex(0.0F + textureOffsetU, 4.0F + textureOffsetV).endVertex();
        worldRenderer.pos(1.0, 1.0, -0.5).tex(0.0F + textureOffsetU, 0.0F + textureOffsetV).endVertex();
        worldRenderer.pos(-1.0, 1.0, -0.5).tex(4.0F + textureOffsetU, 0.0F + textureOffsetV).endVertex();
        instance.draw();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
    }

    private void renderFireInFirstPerson(float partialTicks)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 0.9F);
        GlStateManager.depthFunc(519);
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        float fireSize = 1.0F;

        for (int index = 0; index < 2; index++)
        {
            GlStateManager.pushMatrix();
            TextureAtlasSprite atlasSprite = this.mc.getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_1");
            this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
            float minU = atlasSprite.getMinU();
            float maxU = atlasSprite.getMaxU();
            float minV = atlasSprite.getMinV();
            float maxV = atlasSprite.getMaxV();
            float x = (0.0F - fireSize) / 2.0F;
            float maxX = x + fireSize;
            float y = 0.0F - fireSize / 2.0F;
            float maxY = y + fireSize;
            float z = -0.5F;
            GlStateManager.translate(-(index * 2 - 1) * 0.24F, -0.3F, 0.0F);
            GlStateManager.rotate((index * 2 - 1) * 10.0F, 0.0F, 1.0F, 0.0F);
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.pos(x, y, z).tex(maxU, maxV).endVertex();
            worldRenderer.pos(maxX, y, z).tex(minU, maxV).endVertex();
            worldRenderer.pos(maxX, maxY, z).tex(minU, minV).endVertex();
            worldRenderer.pos(x, maxY, z).tex(maxU, minV).endVertex();
            instance.draw();
            GlStateManager.popMatrix();
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.depthFunc(515);
    }

    public void updateEquippedItem()
    {
        this.prevEquippedProgress = this.equippedProgress;
        EntityPlayer thePlayer = this.mc.thePlayer;
        ItemStack currentItem = thePlayer.inventory.getCurrentItem();
        boolean hasItemChanged = false;

        if (this.itemToRender != null && currentItem != null)
        {
            if (!this.itemToRender.getIsItemStackEqual(currentItem))
            {
                hasItemChanged = true;
            }
        }
        else if (this.itemToRender == null && currentItem == null)
        {
            hasItemChanged = false;
        }
        else
        {
            hasItemChanged = true;
        }

        float maxProgressStep = 0.4F;
        float targetProgress = hasItemChanged ? 0.0F : 1.0F;
        float progressStep = MathHelper.clamp_float(targetProgress - this.equippedProgress, -maxProgressStep, maxProgressStep);
        this.equippedProgress += progressStep;

        if (this.equippedProgress < 0.1F)
        {
            this.itemToRender = currentItem;
            this.equippedItemSlot = thePlayer.inventory.currentItem;
        }
    }

    public void resetEquippedProgress()
    {
        this.equippedProgress = 0.0F;
    }

    public void resetEquippedProgress2()
    {
        this.equippedProgress = 0.0F;
    }
}
