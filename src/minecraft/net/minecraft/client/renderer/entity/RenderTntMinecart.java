package net.minecraft.client.renderer.entity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.item.EntityMinecartTNT;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;

public class RenderTntMinecart extends RenderMinecart<EntityMinecartTNT>
{
    public RenderTntMinecart(RenderManager renderManagerIn)
    {
        super(renderManagerIn);
    }

    /**
     * Renders the block shown inside the minecart (its display tile) at the cart's current brightness.
     */
    protected void renderCartContents(EntityMinecartTNT minecart, float partialTicks, IBlockState state)
    {
        int fuseTicks = minecart.getFuseTicks();

        if (fuseTicks > -1 && fuseTicks - partialTicks + 1.0F < 10.0F)
        {
            float swellProgress = 1.0F - (fuseTicks - partialTicks + 1.0F) / 10.0F;
            swellProgress = MathHelper.clamp_float(swellProgress, 0.0F, 1.0F);
            swellProgress *= swellProgress;
            swellProgress *= swellProgress;
            float x = 1.0F + swellProgress * 0.3F;
            GlStateManager.scale(x, x, x);
        }

        super.renderCartContents(minecart, partialTicks, state);

        if (fuseTicks > -1 && fuseTicks / 5 % 2 == 0)
        {
            BlockRendererDispatcher blockRendererDispatcher = Minecraft.getMinecraft().getBlockRendererDispatcher();
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(770, 772);
            GlStateManager.color(1.0F, 1.0F, 1.0F, (1.0F - (fuseTicks - partialTicks + 1.0F) / 100.0F) * 0.8F);
            GlStateManager.pushMatrix();
            blockRendererDispatcher.renderBlockBrightness(Blocks.tnt.getDefaultState(), 1.0F);
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
        }
    }
}
