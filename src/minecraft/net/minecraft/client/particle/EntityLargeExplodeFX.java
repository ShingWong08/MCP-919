package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

public class EntityLargeExplodeFX extends EntityFX
{
    private static final ResourceLocation EXPLOSION_TEXTURE = new ResourceLocation("textures/entity/explosion.png");
    private static final VertexFormat VERTEX_FORMAT = new VertexFormat()
    .addElement(DefaultVertexFormats.POSITION_3F)
    .addElement(DefaultVertexFormats.TEX_2F)
    .addElement(DefaultVertexFormats.COLOR_4UB)
    .addElement(DefaultVertexFormats.TEX_2S)
    .addElement(DefaultVertexFormats.NORMAL_3B)
    .addElement(DefaultVertexFormats.PADDING_1B);
    private int life;
    private int lifeTime;
    private TextureManager theRenderEngine;
    private float size;

    protected EntityLargeExplodeFX(
        TextureManager renderEngine,
        World worldIn,
        double xCoordIn,
        double yCoordIn,
        double zCoordIn,
        double sizeReduction,
        double ySpeedIn,
        double zSpeedIn
    )
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, 0.0, 0.0, 0.0);
        this.theRenderEngine = renderEngine;
        this.lifeTime = 6 + this.rand.nextInt(4);
        this.particleRed = this.particleGreen = this.particleBlue = this.rand.nextFloat() * 0.6F + 0.4F;
        this.size = 1.0F - (float)sizeReduction * 0.5F;
    }

    @Override
    public void renderParticle(
        WorldRenderer worldRendererIn,
        Entity entityIn,
        float partialTicks,
        float rotationX,
        float rotationZ,
        float rotationYZ,
        float rotationXY,
        float rotationXZ
    )
    {
        int frameIndex = (int)((this.life + partialTicks) * 15.0F / this.lifeTime);

        if (frameIndex <= 15)
        {
            this.theRenderEngine.bindTexture(EXPLOSION_TEXTURE);
            float minU = frameIndex % 4 / 4.0F;
            float maxU = minU + 0.24975F;
            float minV = frameIndex / 4 / 4.0F;
            float maxV = minV + 0.24975F;
            float halfSize = 2.0F * this.size;
            float renderX = (float)(this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX);
            float renderY = (float)(this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY);
            float renderZ = (float)(this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableLighting();
            RenderHelper.disableStandardItemLighting();
            worldRendererIn.begin(7, VERTEX_FORMAT);
            worldRendererIn.pos(renderX - rotationX * halfSize - rotationXY * halfSize, renderY - rotationZ * halfSize, renderZ - rotationYZ * halfSize - rotationXZ * halfSize)
            .tex(maxU, maxV)
            .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
            .lightmap(0, 240)
            .normal(0.0F, 1.0F, 0.0F)
            .endVertex();
            worldRendererIn.pos(renderX - rotationX * halfSize + rotationXY * halfSize, renderY + rotationZ * halfSize, renderZ - rotationYZ * halfSize + rotationXZ * halfSize)
            .tex(maxU, minV)
            .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
            .lightmap(0, 240)
            .normal(0.0F, 1.0F, 0.0F)
            .endVertex();
            worldRendererIn.pos(renderX + rotationX * halfSize + rotationXY * halfSize, renderY + rotationZ * halfSize, renderZ + rotationYZ * halfSize + rotationXZ * halfSize)
            .tex(minU, minV)
            .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
            .lightmap(0, 240)
            .normal(0.0F, 1.0F, 0.0F)
            .endVertex();
            worldRendererIn.pos(renderX + rotationX * halfSize - rotationXY * halfSize, renderY - rotationZ * halfSize, renderZ + rotationYZ * halfSize - rotationXZ * halfSize)
            .tex(minU, maxV)
            .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
            .lightmap(0, 240)
            .normal(0.0F, 1.0F, 0.0F)
            .endVertex();
            Tessellator.getInstance().draw();
            GlStateManager.enableLighting();
        }
    }

    @Override
    public int getBrightnessForRender(float partialTicks)
    {
        return 61680;
    }

    @Override
    public void onUpdate()
    {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.life++;

        if (this.life == this.lifeTime)
        {
            this.setDead();
        }
    }

    @Override
    public int getFXLayer()
    {
        return 3;
    }

    public static class Factory implements IParticleFactory
    {
        @Override
        public EntityFX getEntityFX(
            int particleID,
            World worldIn,
            double xCoordIn,
            double yCoordIn,
            double zCoordIn,
            double xSpeedIn,
            double ySpeedIn,
            double zSpeedIn,
            int... ints
        )
        {
            return new EntityLargeExplodeFX(
                       Minecraft.getMinecraft().getTextureManager(), worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn
                   );
        }
    }
}
