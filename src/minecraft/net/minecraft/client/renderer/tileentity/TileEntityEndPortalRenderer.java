package net.minecraft.client.renderer.tileentity;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntityEndPortal;
import net.minecraft.util.ResourceLocation;

public class TileEntityEndPortalRenderer extends TileEntitySpecialRenderer<TileEntityEndPortal>
{
    private static final ResourceLocation END_SKY_TEXTURE = new ResourceLocation("textures/environment/end_sky.png");
    private static final ResourceLocation END_PORTAL_TEXTURE = new ResourceLocation("textures/entity/end_portal.png");
    private static final Random RANDOM = new Random(31100L);
    FloatBuffer buffer = GLAllocation.createDirectFloatBuffer(16);

    public void renderTileEntityAt(TileEntityEndPortal te, double x, double y, double z, float partialTicks, int destroyStage)
    {
        float entityX = (float)this.rendererDispatcher.entityX;
        float entityY = (float)this.rendererDispatcher.entityY;
        float entityZ = (float)this.rendererDispatcher.entityZ;
        GlStateManager.disableLighting();
        RANDOM.setSeed(31100L);
        float surfaceHeight = 0.75F;

        for (int index = 0; index < 16; index++)
        {
            GlStateManager.pushMatrix();
            float layerDepth = 16 - index;
            float textureScale = 0.0625F;
            float layerBrightness = 1.0F / (layerDepth + 1.0F);

            if (index == 0)
            {
                this.bindTexture(END_SKY_TEXTURE);
                layerBrightness = 0.1F;
                layerDepth = 65.0F;
                textureScale = 0.125F;
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(770, 771);
            }

            if (index >= 1)
            {
                this.bindTexture(END_PORTAL_TEXTURE);
            }

            if (index == 1)
            {
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(1, 1);
                textureScale = 0.5F;
            }

            float invertedSurfaceY = (float)(-(y + surfaceHeight));
            float cameraOffsetY = invertedSurfaceY + (float)ActiveRenderInfo.getPosition().yCoord;
            float layerCameraOffsetY = invertedSurfaceY + layerDepth + (float)ActiveRenderInfo.getPosition().yCoord;
            float layerY = cameraOffsetY / layerCameraOffsetY;
            layerY = (float)(y + surfaceHeight) + layerY;
            GlStateManager.translate(entityX, layerY, entityZ);
            GlStateManager.texGen(GlStateManager.TexGen.S, 9217);
            GlStateManager.texGen(GlStateManager.TexGen.T, 9217);
            GlStateManager.texGen(GlStateManager.TexGen.R, 9217);
            GlStateManager.texGen(GlStateManager.TexGen.Q, 9216);
            GlStateManager.texGen(GlStateManager.TexGen.S, 9473, this.getBuffer(1.0F, 0.0F, 0.0F, 0.0F));
            GlStateManager.texGen(GlStateManager.TexGen.T, 9473, this.getBuffer(0.0F, 0.0F, 1.0F, 0.0F));
            GlStateManager.texGen(GlStateManager.TexGen.R, 9473, this.getBuffer(0.0F, 0.0F, 0.0F, 1.0F));
            GlStateManager.texGen(GlStateManager.TexGen.Q, 9474, this.getBuffer(0.0F, 1.0F, 0.0F, 0.0F));
            GlStateManager.enableTexGenCoord(GlStateManager.TexGen.S);
            GlStateManager.enableTexGenCoord(GlStateManager.TexGen.T);
            GlStateManager.enableTexGenCoord(GlStateManager.TexGen.R);
            GlStateManager.enableTexGenCoord(GlStateManager.TexGen.Q);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5890);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            GlStateManager.translate(0.0F, (float)(Minecraft.getSystemTime() % 700000L) / 700000.0F, 0.0F);
            GlStateManager.scale(textureScale, textureScale, textureScale);
            GlStateManager.translate(0.5F, 0.5F, 0.0F);
            GlStateManager.rotate((index * index * 4321 + index * 9) * 2.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.translate(-0.5F, -0.5F, 0.0F);
            GlStateManager.translate(-entityX, -entityZ, -entityY);
            cameraOffsetY = invertedSurfaceY + (float)ActiveRenderInfo.getPosition().yCoord;
            GlStateManager.translate(
                (float)ActiveRenderInfo.getPosition().xCoord * layerDepth / cameraOffsetY, (float)ActiveRenderInfo.getPosition().zCoord * layerDepth / cameraOffsetY, -entityY
            );
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_COLOR);
            float red = (RANDOM.nextFloat() * 0.5F + 0.1F) * layerBrightness;
            float green = (RANDOM.nextFloat() * 0.5F + 0.4F) * layerBrightness;
            float blue = (RANDOM.nextFloat() * 0.5F + 0.5F) * layerBrightness;

            if (index == 0)
            {
                red = green = blue = 1.0F * layerBrightness;
            }

            worldRenderer.pos(x, y + surfaceHeight, z).color(red, green, blue, 1.0F).endVertex();
            worldRenderer.pos(x, y + surfaceHeight, z + 1.0).color(red, green, blue, 1.0F).endVertex();
            worldRenderer.pos(x + 1.0, y + surfaceHeight, z + 1.0).color(red, green, blue, 1.0F).endVertex();
            worldRenderer.pos(x + 1.0, y + surfaceHeight, z).color(red, green, blue, 1.0F).endVertex();
            instance.draw();
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5888);
            this.bindTexture(END_SKY_TEXTURE);
        }

        GlStateManager.disableBlend();
        GlStateManager.disableTexGenCoord(GlStateManager.TexGen.S);
        GlStateManager.disableTexGenCoord(GlStateManager.TexGen.T);
        GlStateManager.disableTexGenCoord(GlStateManager.TexGen.R);
        GlStateManager.disableTexGenCoord(GlStateManager.TexGen.Q);
        GlStateManager.enableLighting();
    }

    private FloatBuffer getBuffer(float planeX, float planeY, float planeZ, float planeW)
    {
        ((Buffer)this.buffer).clear();
        this.buffer.put(planeX).put(planeY).put(planeZ).put(planeW);
        ((Buffer)this.buffer).flip();
        return this.buffer;
    }
}
