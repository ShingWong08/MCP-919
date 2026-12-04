package net.minecraft.client.gui;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.block.material.MapColor;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec4b;
import net.minecraft.world.storage.MapData;

public class MapItemRenderer
{
    private static final ResourceLocation mapIcons = new ResourceLocation("textures/map/map_icons.png");
    private final TextureManager textureManager;
    private final Map<String, MapItemRenderer.Instance> loadedMaps = Maps.newHashMap();

    public MapItemRenderer(TextureManager textureManagerIn)
    {
        this.textureManager = textureManagerIn;
    }

    public void updateMapTexture(MapData mapdataIn)
    {
        this.getMapRendererInstance(mapdataIn).updateMapTexture();
    }

    public void renderMap(MapData mapdataIn, boolean noOverlayRendering)
    {
        this.getMapRendererInstance(mapdataIn).render(noOverlayRendering);
    }

    private MapItemRenderer.Instance getMapRendererInstance(MapData mapdataIn)
    {
        MapItemRenderer.Instance mapitemrenderer$instance = this.loadedMaps.get(mapdataIn.mapName);

        if (mapitemrenderer$instance == null)
        {
            mapitemrenderer$instance = new MapItemRenderer.Instance(mapdataIn);
            this.loadedMaps.put(mapdataIn.mapName, mapitemrenderer$instance);
        }

        return mapitemrenderer$instance;
    }

    public void clearLoadedMaps()
    {
        for (MapItemRenderer.Instance mapitemrenderer$instance : this.loadedMaps.values())
        {
            this.textureManager.deleteTexture(mapitemrenderer$instance.location);
        }

        this.loadedMaps.clear();
    }

    class Instance
    {
        private final MapData mapData;
        private final DynamicTexture mapTexture;
        private final ResourceLocation location;
        private final int[] mapTextureData;

        private Instance(MapData mapdataIn)
        {
            this.mapData = mapdataIn;
            this.mapTexture = new DynamicTexture(128, 128);
            this.mapTextureData = this.mapTexture.getTextureData();
            this.location = MapItemRenderer.this.textureManager.getDynamicTextureLocation("map/" + mapdataIn.mapName, this.mapTexture);

            for (int index = 0; index < this.mapTextureData.length; index++)
            {
                this.mapTextureData[index] = 0;
            }
        }

        private void updateMapTexture()
        {
            for (int index = 0; index < 16384; index++)
            {
                int packedColor = this.mapData.colors[index] & 255;

                if (packedColor / 4 == 0)
                {
                    this.mapTextureData[index] = (index + index / 128 & 1) * 8 + 16 << 24;
                }
                else
                {
                    this.mapTextureData[index] = MapColor.mapColorArray[packedColor / 4].getMapColor(packedColor & 3);
                }
            }

            this.mapTexture.updateDynamicTexture();
        }

        private void render(boolean noOverlayRendering)
        {
            int originX = 0;
            int originY = 0;
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            float inset = 0.0F;
            MapItemRenderer.this.textureManager.bindTexture(this.location);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(1, 771, 0, 1);
            GlStateManager.disableAlpha();
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.pos(originX + 0 + inset, originY + 128 - inset, -0.01F).tex(0.0, 1.0).endVertex();
            worldRenderer.pos(originX + 128 - inset, originY + 128 - inset, -0.01F).tex(1.0, 1.0).endVertex();
            worldRenderer.pos(originX + 128 - inset, originY + 0 + inset, -0.01F).tex(1.0, 0.0).endVertex();
            worldRenderer.pos(originX + 0 + inset, originY + 0 + inset, -0.01F).tex(0.0, 0.0).endVertex();
            instance.draw();
            GlStateManager.enableAlpha();
            GlStateManager.disableBlend();
            MapItemRenderer.this.textureManager.bindTexture(MapItemRenderer.mapIcons);
            int decorationIndex = 0;

            for (Vec4b vec4b : this.mapData.mapDecorations.values())
            {
                if (!noOverlayRendering || vec4b.getImage() == 1)
                {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(originX + vec4b.getX() / 2.0F + 64.0F, originY + vec4b.getY() / 2.0F + 64.0F, -0.02F);
                    GlStateManager.rotate(vec4b.getRotation() * 360 / 16.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.scale(4.0F, 4.0F, 3.0F);
                    GlStateManager.translate(-0.125F, 0.125F, 0.0F);
                    byte image = vec4b.getImage();
                    float minU = (image % 4 + 0) / 4.0F;
                    float minV = (image / 4 + 0) / 4.0F;
                    float maxU = (image % 4 + 1) / 4.0F;
                    float maxV = (image / 4 + 1) / 4.0F;
                    worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
                    float depthStep = -0.001F;
                    worldRenderer.pos(-1.0, 1.0, decorationIndex * -0.001F).tex(minU, minV).endVertex();
                    worldRenderer.pos(1.0, 1.0, decorationIndex * -0.001F).tex(maxU, minV).endVertex();
                    worldRenderer.pos(1.0, -1.0, decorationIndex * -0.001F).tex(maxU, maxV).endVertex();
                    worldRenderer.pos(-1.0, -1.0, decorationIndex * -0.001F).tex(minU, maxV).endVertex();
                    instance.draw();
                    GlStateManager.popMatrix();
                    decorationIndex++;
                }
            }

            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0F, 0.0F, -0.04F);
            GlStateManager.scale(1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }
}
