package net.minecraft.client.renderer.entity;

import java.util.Random;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.util.ResourceLocation;

public class RenderLightningBolt extends Render<EntityLightningBolt>
{
    public RenderLightningBolt(RenderManager renderManagerIn)
    {
        super(renderManagerIn);
    }

    public void doRender(EntityLightningBolt entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 1);
        double[] doubles = new double[8];
        double[] segmentOffsetsZ = new double[8];
        double driftX = 0.0;
        double driftZ = 0.0;
        Random random = new Random(entity.boltVertex);

        for (int index = 7; index >= 0; index--)
        {
            doubles[index] = driftX;
            segmentOffsetsZ[index] = driftZ;
            driftX += random.nextInt(11) - 5;
            driftZ += random.nextInt(11) - 5;
        }

        for (int glowLayer = 0; glowLayer < 4; glowLayer++)
        {
            Random layerRandom = new Random(entity.boltVertex);

            for (int branch = 0; branch < 3; branch++)
            {
                int topSegment = 7;
                int bottomSegment = 0;

                if (branch > 0)
                {
                    topSegment = 7 - branch;
                }

                if (branch > 0)
                {
                    bottomSegment = topSegment - 2;
                }

                double currentOffsetX = doubles[topSegment] - driftX;
                double currentOffsetZ = segmentOffsetsZ[topSegment] - driftZ;

                for (int segment = topSegment; segment >= bottomSegment; segment--)
                {
                    double previousOffsetX = currentOffsetX;
                    double previousOffsetZ = currentOffsetZ;

                    if (branch == 0)
                    {
                        currentOffsetX += layerRandom.nextInt(11) - 5;
                        currentOffsetZ += layerRandom.nextInt(11) - 5;
                    }
                    else
                    {
                        currentOffsetX += layerRandom.nextInt(31) - 15;
                        currentOffsetZ += layerRandom.nextInt(31) - 15;
                    }

                    worldRenderer.begin(5, DefaultVertexFormats.POSITION_COLOR);
                    float brightness = 0.5F;
                    float red = 0.45F;
                    float green = 0.45F;
                    float blue = 0.5F;
                    double topRadius = 0.1 + glowLayer * 0.2;

                    if (branch == 0)
                    {
                        topRadius *= segment * 0.1 + 1.0;
                    }

                    double bottomRadius = 0.1 + glowLayer * 0.2;

                    if (branch == 0)
                    {
                        bottomRadius *= (segment - 1) * 0.1 + 1.0;
                    }

                    for (int corner = 0; corner < 5; corner++)
                    {
                        double topCornerX = x + 0.5 - topRadius;
                        double topCornerZ = z + 0.5 - topRadius;

                        if (corner == 1 || corner == 2)
                        {
                            topCornerX += topRadius * 2.0;
                        }

                        if (corner == 2 || corner == 3)
                        {
                            topCornerZ += topRadius * 2.0;
                        }

                        double bottomCornerX = x + 0.5 - bottomRadius;
                        double bottomCornerZ = z + 0.5 - bottomRadius;

                        if (corner == 1 || corner == 2)
                        {
                            bottomCornerX += bottomRadius * 2.0;
                        }

                        if (corner == 2 || corner == 3)
                        {
                            bottomCornerZ += bottomRadius * 2.0;
                        }

                        worldRenderer.pos(bottomCornerX + currentOffsetX, y + segment * 16, bottomCornerZ + currentOffsetZ).color(0.45F, 0.45F, 0.5F, 0.3F).endVertex();
                        worldRenderer.pos(topCornerX + previousOffsetX, y + (segment + 1) * 16, topCornerZ + previousOffsetZ).color(0.45F, 0.45F, 0.5F, 0.3F).endVertex();
                    }

                    instance.draw();
                }
            }
        }

        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    protected ResourceLocation getEntityTexture(EntityLightningBolt entity)
    {
        return null;
    }
}
