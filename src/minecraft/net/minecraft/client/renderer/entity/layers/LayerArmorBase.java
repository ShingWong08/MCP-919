package net.minecraft.client.renderer.entity.layers;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public abstract class LayerArmorBase<T extends ModelBase> implements LayerRenderer<EntityLivingBase>
{
    protected static final ResourceLocation ENCHANTED_ITEM_GLINT_RES = new ResourceLocation("textures/misc/enchanted_item_glint.png");
    protected T modelLeggings;
    protected T modelArmor;
    private final RendererLivingEntity<?> renderer;
    private float alpha = 1.0F;
    private float colorR = 1.0F;
    private float colorG = 1.0F;
    private float colorB = 1.0F;
    private boolean skipRenderGlint;
    private static final Map<String, ResourceLocation> ARMOR_TEXTURE_RES_MAP = Maps.newHashMap();

    public LayerArmorBase(RendererLivingEntity<?> rendererIn)
    {
        this.renderer = rendererIn;
        this.initArmor();
    }

    @Override
    public void doRenderLayer(
        EntityLivingBase entitylivingbaseIn,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        float scale
    )
    {
        this.renderLayer(entitylivingbaseIn, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale, 4);
        this.renderLayer(entitylivingbaseIn, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale, 3);
        this.renderLayer(entitylivingbaseIn, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale, 2);
        this.renderLayer(entitylivingbaseIn, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale, 1);
    }

    @Override
    public boolean shouldCombineTextures()
    {
        return false;
    }

    private void renderLayer(
        EntityLivingBase entitylivingbaseIn,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        float scale,
        int armorSlot
    )
    {
        ItemStack currentArmor = this.getCurrentArmor(entitylivingbaseIn, armorSlot);

        if (currentArmor != null && currentArmor.getItem() instanceof ItemArmor)
        {
            ItemArmor itemArmor = (ItemArmor)currentArmor.getItem();
            T armorModel = this.getArmorModel(armorSlot);
            armorModel.setModelAttributes(this.renderer.getMainModel());
            armorModel.setLivingAnimations(entitylivingbaseIn, limbSwing, limbSwingAmount, partialTicks);
            this.setModelPartVisible(armorModel, armorSlot);
            boolean isSlotForLeggings = this.isSlotForLeggings(armorSlot);
            this.renderer.bindTexture(this.getArmorResource(itemArmor, isSlotForLeggings));

            switch (itemArmor.getArmorMaterial())
            {
                case LEATHER:
                    int color = itemArmor.getColor(currentArmor);
                    float dyeRed = (color >> 16 & 0xFF) / 255.0F;
                    float dyeGreen = (color >> 8 & 0xFF) / 255.0F;
                    float dyeBlue = (color & 0xFF) / 255.0F;
                    GlStateManager.color(this.colorR * dyeRed, this.colorG * dyeGreen, this.colorB * dyeBlue, this.alpha);
                    armorModel.render(entitylivingbaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
                    this.renderer.bindTexture(this.getArmorResource(itemArmor, isSlotForLeggings, "overlay"));

                case CHAIN:
                case IRON:
                case GOLD:
                case DIAMOND:
                    GlStateManager.color(this.colorR, this.colorG, this.colorB, this.alpha);
                    armorModel.render(entitylivingbaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);

                default:
                    if (!this.skipRenderGlint && currentArmor.isItemEnchanted())
                    {
                        this.renderGlint(entitylivingbaseIn, armorModel, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
                    }
            }
        }
    }

    public ItemStack getCurrentArmor(EntityLivingBase entitylivingbaseIn, int armorSlot)
    {
        return entitylivingbaseIn.getCurrentArmor(armorSlot - 1);
    }

    public T getArmorModel(int armorSlot)
    {
        return this.isSlotForLeggings(armorSlot) ? this.modelLeggings : this.modelArmor;
    }

    private boolean isSlotForLeggings(int armorSlot)
    {
        return armorSlot == 2;
    }

    private void renderGlint(
        EntityLivingBase entitylivingbaseIn,
        T modelbaseIn,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        float scale
    )
    {
        float glintTime = entitylivingbaseIn.ticksExisted + partialTicks;
        this.renderer.bindTexture(ENCHANTED_ITEM_GLINT_RES);
        GlStateManager.enableBlend();
        GlStateManager.depthFunc(514);
        GlStateManager.depthMask(false);
        float colorRed = 0.5F;
        GlStateManager.color(colorRed, colorRed, colorRed, 1.0F);

        for (int index = 0; index < 2; index++)
        {
            GlStateManager.disableLighting();
            GlStateManager.blendFunc(768, 1);
            float glintIntensity = 0.76F;
            GlStateManager.color(0.5F * glintIntensity, 0.25F * glintIntensity, 0.8F * glintIntensity, 1.0F);
            GlStateManager.matrixMode(5890);
            GlStateManager.loadIdentity();
            float x = 0.33333334F;
            GlStateManager.scale(x, x, x);
            GlStateManager.rotate(30.0F - index * 60.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.translate(0.0F, glintTime * (0.001F + index * 0.003F) * 20.0F, 0.0F);
            GlStateManager.matrixMode(5888);
            modelbaseIn.render(entitylivingbaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }

        GlStateManager.matrixMode(5890);
        GlStateManager.loadIdentity();
        GlStateManager.matrixMode(5888);
        GlStateManager.enableLighting();
        GlStateManager.depthMask(true);
        GlStateManager.depthFunc(515);
        GlStateManager.disableBlend();
    }

    private ResourceLocation getArmorResource(ItemArmor armor, boolean legSlotIn)
    {
        return this.getArmorResource(armor, legSlotIn, null);
    }

    private ResourceLocation getArmorResource(ItemArmor armor, boolean legSlotIn, String suffixOverlayIn)
    {
        String resourceName = String.format(
                       "textures/models/armor/%s_layer_%d%s.png",
                       armor.getArmorMaterial().getName(),
                       legSlotIn ? 2 : 1,
                       suffixOverlayIn == null ? "" : String.format("_%s", suffixOverlayIn)
                   );
        ResourceLocation resourceLocation = ARMOR_TEXTURE_RES_MAP.get(resourceName);

        if (resourceLocation == null)
        {
            resourceLocation = new ResourceLocation(resourceName);
            ARMOR_TEXTURE_RES_MAP.put(resourceName, resourceLocation);
        }

        return resourceLocation;
    }

    protected abstract void initArmor();

    protected abstract void setModelPartVisible(T model, int armorSlot);
}
