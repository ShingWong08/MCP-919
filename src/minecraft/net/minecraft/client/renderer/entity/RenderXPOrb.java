package net.minecraft.client.renderer.entity;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class RenderXPOrb extends Render<EntityXPOrb>
{
    private static final ResourceLocation experienceOrbTextures = new ResourceLocation("textures/entity/experience_orb.png");

    public RenderXPOrb(RenderManager renderManagerIn)
    {
        super(renderManagerIn);
        this.shadowSize = 0.15F;
        this.shadowOpaque = 0.75F;
    }

    public void doRender(EntityXPOrb entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x, (float)y, (float)z);
        this.bindEntityTexture(entity);
        int texture = entity.getTextureByXP();
        float minU = (texture % 4 * 16 + 0) / 64.0F;
        float maxU = (texture % 4 * 16 + 16) / 64.0F;
        float minV = (texture / 4 * 16 + 0) / 64.0F;
        float maxV = (texture / 4 * 16 + 16) / 64.0F;
        float quadSize = 1.0F;
        float quadOffsetX = 0.5F;
        float quadOffsetY = 0.25F;
        int brightness = entity.getBrightnessForRender(partialTicks);
        int blockLight = brightness % 65536;
        int red = brightness / 65536;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, blockLight / 1.0F, red / 1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        float maxColorValue = 255.0F;
        float colorPhase = (entity.xpColor + partialTicks) / 2.0F;
        red = (int)((MathHelper.sin(colorPhase + 0.0F) + 1.0F) * 0.5F * 255.0F);
        int green = 255;
        int blue = (int)((MathHelper.sin(colorPhase + (float)(Math.PI * 4.0 / 3.0)) + 1.0F) * 0.1F * 255.0F);
        GlStateManager.rotate(180.0F - this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
        float orbScale = 0.3F;
        GlStateManager.scale(0.3F, 0.3F, 0.3F);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        worldRenderer.pos(0.0F - quadOffsetX, 0.0F - quadOffsetY, 0.0)
        .tex(minU, maxV)
        .color(red, 255, blue, 128)
        .normal(0.0F, 1.0F, 0.0F)
        .endVertex();
        worldRenderer.pos(quadSize - quadOffsetX, 0.0F - quadOffsetY, 0.0).tex(maxU, maxV).color(red, 255, blue, 128).normal(0.0F, 1.0F, 0.0F).endVertex();
        worldRenderer.pos(quadSize - quadOffsetX, 1.0F - quadOffsetY, 0.0).tex(maxU, minV).color(red, 255, blue, 128).normal(0.0F, 1.0F, 0.0F).endVertex();
        worldRenderer.pos(0.0F - quadOffsetX, 1.0F - quadOffsetY, 0.0)
        .tex(minU, minV)
        .color(red, 255, blue, 128)
        .normal(0.0F, 1.0F, 0.0F)
        .endVertex();
        instance.draw();
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    protected ResourceLocation getEntityTexture(EntityXPOrb entity)
    {
        return experienceOrbTextures;
    }
}
