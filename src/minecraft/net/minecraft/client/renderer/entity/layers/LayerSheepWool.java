package net.minecraft.client.renderer.entity.layers;

import net.minecraft.client.model.ModelSheep1;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderSheep;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.ResourceLocation;

public class LayerSheepWool implements LayerRenderer<EntitySheep>
{
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/sheep/sheep_fur.png");
    private final RenderSheep sheepRenderer;
    private final ModelSheep1 sheepModel = new ModelSheep1();

    public LayerSheepWool(RenderSheep sheepRendererIn)
    {
        this.sheepRenderer = sheepRendererIn;
    }

    public void doRenderLayer(
        EntitySheep entitylivingbaseIn,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        float scale
    )
    {
        if (!entitylivingbaseIn.getSheared() && !entitylivingbaseIn.isInvisible())
        {
            this.sheepRenderer.bindTexture(TEXTURE);

            if (entitylivingbaseIn.hasCustomName() && "jeb_".equals(entitylivingbaseIn.getCustomNameTag()))
            {
                int ticksPerColor = 25;
                int colorCycle = entitylivingbaseIn.ticksExisted / 25 + entitylivingbaseIn.getEntityId();
                int length = EnumDyeColor.values().length;
                int meta = colorCycle % length;
                int nextMeta = (colorCycle + 1) % length;
                float blendProgress = (entitylivingbaseIn.ticksExisted % 25 + partialTicks) / 25.0F;
                float[] dyeRgb = EntitySheep.getDyeRgb(EnumDyeColor.byMetadata(meta));
                float[] nextDyeRgb = EntitySheep.getDyeRgb(EnumDyeColor.byMetadata(nextMeta));
                GlStateManager.color(
                    dyeRgb[0] * (1.0F - blendProgress) + nextDyeRgb[0] * blendProgress, dyeRgb[1] * (1.0F - blendProgress) + nextDyeRgb[1] * blendProgress, dyeRgb[2] * (1.0F - blendProgress) + nextDyeRgb[2] * blendProgress
                );
            }
            else
            {
                float[] fleeceRgb = EntitySheep.getDyeRgb(entitylivingbaseIn.getFleeceColor());
                GlStateManager.color(fleeceRgb[0], fleeceRgb[1], fleeceRgb[2]);
            }

            this.sheepModel.setModelAttributes(this.sheepRenderer.getMainModel());
            this.sheepModel.setLivingAnimations(entitylivingbaseIn, limbSwing, limbSwingAmount, partialTicks);
            this.sheepModel.render(entitylivingbaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
    }

    @Override
    public boolean shouldCombineTextures()
    {
        return true;
    }
}
