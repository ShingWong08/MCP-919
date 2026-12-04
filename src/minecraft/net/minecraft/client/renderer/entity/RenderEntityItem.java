package net.minecraft.client.renderer.entity;

import java.util.Random;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class RenderEntityItem extends Render<EntityItem>
{
    private final RenderItem itemRenderer;
    private Random random = new Random();

    public RenderEntityItem(RenderManager renderManagerIn, RenderItem itemRendererIn)
    {
        super(renderManagerIn);
        this.itemRenderer = itemRendererIn;
        this.shadowSize = 0.15F;
        this.shadowOpaque = 0.75F;
    }

    private int transformModelCount(EntityItem itemIn, double renderX, double renderY, double renderZ, float partialTicks, IBakedModel bakedModel)
    {
        ItemStack entityItem = itemIn.getEntityItem();
        Item item = entityItem.getItem();

        if (item == null)
        {
            return 0;
        }

        boolean isGui3d = bakedModel.isGui3d();
        int modelCount = this.getModelCount(entityItem);
        float groundOffsetFactor = 0.25F;
        float bobOffset = MathHelper.sin((itemIn.getAge() + partialTicks) / 10.0F + itemIn.hoverStart) * 0.1F + 0.1F;
        float y = bakedModel.getItemCameraTransforms().getTransform(ItemCameraTransforms.TransformType.GROUND).scale.y;
        GlStateManager.translate((float)renderX, (float)renderY + bobOffset + 0.25F * y, (float)renderZ);

        if (isGui3d || this.renderManager.options != null)
        {
            float angle = ((itemIn.getAge() + partialTicks) / 20.0F + itemIn.hoverStart) * (180.0F / (float)Math.PI);
            GlStateManager.rotate(angle, 0.0F, 1.0F, 0.0F);
        }

        if (!isGui3d)
        {
            float x = -0.0F * (modelCount - 1) * 0.5F;
            float stackOffsetY = -0.0F * (modelCount - 1) * 0.5F;
            float z = -0.046875F * (modelCount - 1) * 0.5F;
            GlStateManager.translate(x, stackOffsetY, z);
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        return modelCount;
    }

    private int getModelCount(ItemStack stack)
    {
        int modelCount = 1;

        if (stack.stackSize > 48)
        {
            modelCount = 5;
        }
        else if (stack.stackSize > 32)
        {
            modelCount = 4;
        }
        else if (stack.stackSize > 16)
        {
            modelCount = 3;
        }
        else if (stack.stackSize > 1)
        {
            modelCount = 2;
        }

        return modelCount;
    }

    public void doRender(EntityItem entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        ItemStack entityItem = entity.getEntityItem();
        this.random.setSeed(187L);
        boolean hasSetBlurMipmap = false;

        if (this.bindEntityTexture(entity))
        {
            this.renderManager.renderEngine.getTexture(this.getEntityTexture(entity)).setBlurMipmap(false, false);
            hasSetBlurMipmap = true;
        }

        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.pushMatrix();
        IBakedModel itemModel = this.itemRenderer.getItemModelMesher().getItemModel(entityItem);
        int modelCount = this.transformModelCount(entity, x, y, z, partialTicks, itemModel);

        for (int index = 0; index < modelCount; index++)
        {
            if (itemModel.isGui3d())
            {
                GlStateManager.pushMatrix();

                if (index > 0)
                {
                    float jitterX = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    float jitterY = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    float jitterZ = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    GlStateManager.translate(jitterX, jitterY, jitterZ);
                }

                GlStateManager.scale(0.5F, 0.5F, 0.5F);
                itemModel.getItemCameraTransforms().applyTransform(ItemCameraTransforms.TransformType.GROUND);
                this.itemRenderer.renderItem(entityItem, itemModel);
                GlStateManager.popMatrix();
            }
            else
            {
                GlStateManager.pushMatrix();
                itemModel.getItemCameraTransforms().applyTransform(ItemCameraTransforms.TransformType.GROUND);
                this.itemRenderer.renderItem(entityItem, itemModel);
                GlStateManager.popMatrix();
                float groundScaleX = itemModel.getItemCameraTransforms().ground.scale.x;
                float groundScaleY = itemModel.getItemCameraTransforms().ground.scale.y;
                float groundScaleZ = itemModel.getItemCameraTransforms().ground.scale.z;
                GlStateManager.translate(0.0F * groundScaleX, 0.0F * groundScaleY, 0.046875F * groundScaleZ);
            }
        }

        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
        this.bindEntityTexture(entity);

        if (hasSetBlurMipmap)
        {
            this.renderManager.renderEngine.getTexture(this.getEntityTexture(entity)).restoreLastBlurMipmap();
        }

        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    protected ResourceLocation getEntityTexture(EntityItem entity)
    {
        return TextureMap.locationBlocksTexture;
    }
}
