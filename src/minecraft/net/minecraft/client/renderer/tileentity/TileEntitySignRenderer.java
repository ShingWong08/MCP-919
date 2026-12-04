package net.minecraft.client.renderer.tileentity;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.client.model.ModelSign;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class TileEntitySignRenderer extends TileEntitySpecialRenderer<TileEntitySign>
{
    private static final ResourceLocation SIGN_TEXTURE = new ResourceLocation("textures/entity/sign.png");
    private final ModelSign model = new ModelSign();

    public void renderTileEntityAt(TileEntitySign te, double x, double y, double z, float partialTicks, int destroyStage)
    {
        Block blockType = te.getBlockType();
        GlStateManager.pushMatrix();
        float signScale = 0.6666667F;

        if (blockType == Blocks.standing_sign)
        {
            GlStateManager.translate((float)x + 0.5F, (float)y + 0.75F * signScale, (float)z + 0.5F);
            float standingRotation = te.getBlockMetadata() * 360 / 16.0F;
            GlStateManager.rotate(-standingRotation, 0.0F, 1.0F, 0.0F);
            this.model.signStick.showModel = true;
        }
        else
        {
            int blockMetadata = te.getBlockMetadata();
            float wallRotation = 0.0F;

            if (blockMetadata == 2)
            {
                wallRotation = 180.0F;
            }

            if (blockMetadata == 4)
            {
                wallRotation = 90.0F;
            }

            if (blockMetadata == 5)
            {
                wallRotation = -90.0F;
            }

            GlStateManager.translate((float)x + 0.5F, (float)y + 0.75F * signScale, (float)z + 0.5F);
            GlStateManager.rotate(-wallRotation, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(0.0F, -0.3125F, -0.4375F);
            this.model.signStick.showModel = false;
        }

        if (destroyStage >= 0)
        {
            this.bindTexture(DESTROY_STAGES[destroyStage]);
            GlStateManager.matrixMode(5890);
            GlStateManager.pushMatrix();
            GlStateManager.scale(4.0F, 2.0F, 1.0F);
            GlStateManager.translate(0.0625F, 0.0625F, 0.0625F);
            GlStateManager.matrixMode(5888);
        }
        else
        {
            this.bindTexture(SIGN_TEXTURE);
        }

        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        GlStateManager.scale(signScale, -signScale, -signScale);
        this.model.renderSign();
        GlStateManager.popMatrix();
        FontRenderer fontRenderer = this.getFontRenderer();
        float textScale = 0.015625F * signScale;
        GlStateManager.translate(0.0F, 0.5F * signScale, 0.07F * signScale);
        GlStateManager.scale(textScale, -textScale, textScale);
        GL11.glNormal3f(0.0F, 0.0F, -1.0F * textScale);
        GlStateManager.depthMask(false);
        int color = 0;

        if (destroyStage < 0)
        {
            for (int index = 0; index < te.signText.length; index++)
            {
                if (te.signText[index] != null)
                {
                    IChatComponent chatComponent = te.signText[index];
                    List<IChatComponent> list = GuiUtilRenderComponents.splitText(chatComponent, 90, fontRenderer, false, true);
                    String text = list != null && list.size() > 0 ? list.get(0).getFormattedText() : "";

                    if (index == te.lineBeingEdited)
                    {
                        text = "> " + text + " <";
                        fontRenderer.drawString(text, -fontRenderer.getStringWidth(text) / 2, index * 10 - te.signText.length * 5, color);
                    }
                    else
                    {
                        fontRenderer.drawString(text, -fontRenderer.getStringWidth(text) / 2, index * 10 - te.signText.length * 5, color);
                    }
                }
            }
        }

        GlStateManager.depthMask(true);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();

        if (destroyStage >= 0)
        {
            GlStateManager.matrixMode(5890);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5888);
        }
    }
}
