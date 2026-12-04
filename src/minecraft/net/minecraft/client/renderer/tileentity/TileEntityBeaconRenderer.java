package net.minecraft.client.renderer.tileentity;

import java.util.List;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class TileEntityBeaconRenderer extends TileEntitySpecialRenderer<TileEntityBeacon>
{
    private static final ResourceLocation beaconBeam = new ResourceLocation("textures/entity/beacon_beam.png");

    public void renderTileEntityAt(TileEntityBeacon te, double x, double y, double z, float partialTicks, int destroyStage)
    {
        float beamRenderScale = te.shouldBeamRender();
        GlStateManager.alphaFunc(516, 0.1F);

        if (beamRenderScale > 0.0F)
        {
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            GlStateManager.disableFog();
            List<TileEntityBeacon.BeamSegment> beamSegments = te.getBeamSegments();
            int segmentBottomY = 0;

            for (int index = 0; index < beamSegments.size(); index++)
            {
                TileEntityBeacon.BeamSegment tileentitybeacon$beamsegment = beamSegments.get(index);
                int segmentTopY = segmentBottomY + tileentitybeacon$beamsegment.getHeight();
                this.bindTexture(beaconBeam);
                GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 10497.0F);
                GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 10497.0F);
                GlStateManager.disableLighting();
                GlStateManager.disableCull();
                GlStateManager.disableBlend();
                GlStateManager.depthMask(true);
                GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
                double animationTime = (double)te.getWorld().getTotalWorldTime() + partialTicks;
                double textureScroll = MathHelper.getFractionalPart(-animationTime * 0.2 - MathHelper.floor_double(-animationTime * 0.1));
                float red = tileentitybeacon$beamsegment.getColors()[0];
                float green = tileentitybeacon$beamsegment.getColors()[1];
                float blue = tileentitybeacon$beamsegment.getColors()[2];
                double beamAngle = animationTime * 0.025 * -1.5;
                double beamRadius = 0.2;
                double southWestX = 0.5 + Math.cos(beamAngle + (Math.PI * 3.0 / 4.0)) * 0.2;
                double southWestZ = 0.5 + Math.sin(beamAngle + (Math.PI * 3.0 / 4.0)) * 0.2;
                double southEastX = 0.5 + Math.cos(beamAngle + (Math.PI / 4)) * 0.2;
                double southEastZ = 0.5 + Math.sin(beamAngle + (Math.PI / 4)) * 0.2;
                double northWestX = 0.5 + Math.cos(beamAngle + (Math.PI * 5.0 / 4.0)) * 0.2;
                double northWestZ = 0.5 + Math.sin(beamAngle + (Math.PI * 5.0 / 4.0)) * 0.2;
                double northEastX = 0.5 + Math.cos(beamAngle + (Math.PI * 7.0 / 4.0)) * 0.2;
                double northEastZ = 0.5 + Math.sin(beamAngle + (Math.PI * 7.0 / 4.0)) * 0.2;
                double glowMinV = 0.0;
                double glowMaxV = 1.0;
                double beamMinV = -1.0 + textureScroll;
                double beamMaxV = tileentitybeacon$beamsegment.getHeight() * beamRenderScale * 2.5 + beamMinV;
                worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
                worldRenderer.pos(x + southWestX, y + segmentTopY, z + southWestZ)
                .tex(1.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + southWestX, y + segmentBottomY, z + southWestZ)
                .tex(1.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + southEastX, y + segmentBottomY, z + southEastZ)
                .tex(0.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + southEastX, y + segmentTopY, z + southEastZ)
                .tex(0.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northEastX, y + segmentTopY, z + northEastZ)
                .tex(1.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northEastX, y + segmentBottomY, z + northEastZ)
                .tex(1.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northWestX, y + segmentBottomY, z + northWestZ)
                .tex(0.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northWestX, y + segmentTopY, z + northWestZ)
                .tex(0.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + southEastX, y + segmentTopY, z + southEastZ)
                .tex(1.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + southEastX, y + segmentBottomY, z + southEastZ)
                .tex(1.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northEastX, y + segmentBottomY, z + northEastZ)
                .tex(0.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northEastX, y + segmentTopY, z + northEastZ)
                .tex(0.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northWestX, y + segmentTopY, z + northWestZ)
                .tex(1.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + northWestX, y + segmentBottomY, z + northWestZ)
                .tex(1.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + southWestX, y + segmentBottomY, z + southWestZ)
                .tex(0.0, beamMinV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                worldRenderer.pos(x + southWestX, y + segmentTopY, z + southWestZ)
                .tex(0.0, beamMaxV)
                .color(red, green, blue, 1.0F)
                .endVertex();
                instance.draw();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                GlStateManager.depthMask(false);
                beamAngle = 0.2;
                beamRadius = 0.2;
                southWestX = 0.8;
                southWestZ = 0.2;
                southEastX = 0.2;
                southEastZ = 0.8;
                northWestX = 0.8;
                northWestZ = 0.8;
                northEastX = 0.0;
                northEastZ = 1.0;
                glowMinV = -1.0 + textureScroll;
                glowMaxV = tileentitybeacon$beamsegment.getHeight() * beamRenderScale + glowMinV;
                worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
                worldRenderer.pos(x + 0.2, y + segmentTopY, z + 0.2)
                .tex(1.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.2, y + segmentBottomY, z + 0.2)
                .tex(1.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentBottomY, z + 0.2)
                .tex(0.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentTopY, z + 0.2)
                .tex(0.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentTopY, z + 0.8)
                .tex(1.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentBottomY, z + 0.8)
                .tex(1.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.2, y + segmentBottomY, z + 0.8)
                .tex(0.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.2, y + segmentTopY, z + 0.8)
                .tex(0.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentTopY, z + 0.2)
                .tex(1.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentBottomY, z + 0.2)
                .tex(1.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentBottomY, z + 0.8)
                .tex(0.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.8, y + segmentTopY, z + 0.8)
                .tex(0.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.2, y + segmentTopY, z + 0.8)
                .tex(1.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.2, y + segmentBottomY, z + 0.8)
                .tex(1.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.2, y + segmentBottomY, z + 0.2)
                .tex(0.0, glowMinV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                worldRenderer.pos(x + 0.2, y + segmentTopY, z + 0.2)
                .tex(0.0, glowMaxV)
                .color(red, green, blue, 0.125F)
                .endVertex();
                instance.draw();
                GlStateManager.enableLighting();
                GlStateManager.enableTexture2D();
                GlStateManager.depthMask(true);
                segmentBottomY = segmentTopY;
            }

            GlStateManager.enableFog();
        }
    }

    @Override
    public boolean forceTileEntityRender()
    {
        return true;
    }
}
