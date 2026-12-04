package net.minecraft.client.renderer.entity;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderArrow extends Render<EntityArrow>
{
    private static final ResourceLocation arrowTextures = new ResourceLocation("textures/entity/arrow.png");

    public RenderArrow(RenderManager renderManagerIn)
    {
        super(renderManagerIn);
    }

    public void doRender(EntityArrow entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        this.bindEntityTexture(entity);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x, (float)y, (float)z);
        GlStateManager.rotate(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks, 0.0F, 0.0F, 1.0F);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        int textureVariant = 0;
        float shaftMinU = 0.0F;
        float shaftMaxU = 0.5F;
        float shaftMinV = (0 + textureVariant * 10) / 32.0F;
        float shaftMaxV = (5 + textureVariant * 10) / 32.0F;
        float backMinU = 0.0F;
        float backMaxU = 0.15625F;
        float backMinV = (5 + textureVariant * 10) / 32.0F;
        float backMaxV = (10 + textureVariant * 10) / 32.0F;
        float arrowScale = 0.05625F;
        GlStateManager.enableRescaleNormal();
        float shakeTime = entity.arrowShake - partialTicks;

        if (shakeTime > 0.0F)
        {
            float angle = -MathHelper.sin(shakeTime * 3.0F) * shakeTime;
            GlStateManager.rotate(angle, 0.0F, 0.0F, 1.0F);
        }

        GlStateManager.rotate(45.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(arrowScale, arrowScale, arrowScale);
        GlStateManager.translate(-4.0F, 0.0F, 0.0F);
        GL11.glNormal3f(arrowScale, 0.0F, 0.0F);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-7.0, -2.0, -2.0).tex(backMinU, backMinV).endVertex();
        worldRenderer.pos(-7.0, -2.0, 2.0).tex(backMaxU, backMinV).endVertex();
        worldRenderer.pos(-7.0, 2.0, 2.0).tex(backMaxU, backMaxV).endVertex();
        worldRenderer.pos(-7.0, 2.0, -2.0).tex(backMinU, backMaxV).endVertex();
        instance.draw();
        GL11.glNormal3f(-arrowScale, 0.0F, 0.0F);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-7.0, 2.0, -2.0).tex(backMinU, backMinV).endVertex();
        worldRenderer.pos(-7.0, 2.0, 2.0).tex(backMaxU, backMinV).endVertex();
        worldRenderer.pos(-7.0, -2.0, 2.0).tex(backMaxU, backMaxV).endVertex();
        worldRenderer.pos(-7.0, -2.0, -2.0).tex(backMinU, backMaxV).endVertex();
        instance.draw();

        for (int index = 0; index < 4; index++)
        {
            GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            GL11.glNormal3f(0.0F, 0.0F, arrowScale);
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.pos(-8.0, -2.0, 0.0).tex(shaftMinU, shaftMinV).endVertex();
            worldRenderer.pos(8.0, -2.0, 0.0).tex(shaftMaxU, shaftMinV).endVertex();
            worldRenderer.pos(8.0, 2.0, 0.0).tex(shaftMaxU, shaftMaxV).endVertex();
            worldRenderer.pos(-8.0, 2.0, 0.0).tex(shaftMinU, shaftMaxV).endVertex();
            instance.draw();
        }

        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    protected ResourceLocation getEntityTexture(EntityArrow entity)
    {
        return arrowTextures;
    }
}
