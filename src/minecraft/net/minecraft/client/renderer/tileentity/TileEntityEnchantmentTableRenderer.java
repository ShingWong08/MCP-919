package net.minecraft.client.renderer.tileentity;

import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.tileentity.TileEntityEnchantmentTable;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class TileEntityEnchantmentTableRenderer extends TileEntitySpecialRenderer<TileEntityEnchantmentTable>
{
    private static final ResourceLocation TEXTURE_BOOK = new ResourceLocation("textures/entity/enchanting_table_book.png");
    private ModelBook modelBook = new ModelBook();

    public void renderTileEntityAt(
        TileEntityEnchantmentTable te, double x, double y, double z, float partialTicks, int destroyStage
    )
    {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x + 0.5F, (float)y + 0.75F, (float)z + 0.5F);
        float limbSwing = te.tickCount + partialTicks;
        GlStateManager.translate(0.0F, 0.1F + MathHelper.sin(limbSwing * 0.1F) * 0.01F, 0.0F);
        float rotationDelta = te.bookRotation - te.bookRotationPrev;

        while (rotationDelta >= (float) Math.PI)
        {
            rotationDelta -= (float)(Math.PI * 2);
        }

        while (rotationDelta < (float) - Math.PI)
        {
            rotationDelta += (float)(Math.PI * 2);
        }

        float interpolatedRotation = te.bookRotationPrev + rotationDelta * partialTicks;
        GlStateManager.rotate(-interpolatedRotation * 180.0F / (float) Math.PI, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(80.0F, 0.0F, 0.0F, 1.0F);
        this.bindTexture(TEXTURE_BOOK);
        float limbSwingAmount = te.pageFlipPrev + (te.pageFlip - te.pageFlipPrev) * partialTicks + 0.25F;
        float ageInTicks = te.pageFlipPrev + (te.pageFlip - te.pageFlipPrev) * partialTicks + 0.75F;
        limbSwingAmount = (limbSwingAmount - MathHelper.truncateDoubleToInt(limbSwingAmount)) * 1.6F - 0.3F;
        ageInTicks = (ageInTicks - MathHelper.truncateDoubleToInt(ageInTicks)) * 1.6F - 0.3F;

        if (limbSwingAmount < 0.0F)
        {
            limbSwingAmount = 0.0F;
        }

        if (ageInTicks < 0.0F)
        {
            ageInTicks = 0.0F;
        }

        if (limbSwingAmount > 1.0F)
        {
            limbSwingAmount = 1.0F;
        }

        if (ageInTicks > 1.0F)
        {
            ageInTicks = 1.0F;
        }

        float netHeadYaw = te.bookSpreadPrev + (te.bookSpread - te.bookSpreadPrev) * partialTicks;
        GlStateManager.enableCull();
        this.modelBook.render(null, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, 0.0F, 0.0625F);
        GlStateManager.popMatrix();
    }
}
