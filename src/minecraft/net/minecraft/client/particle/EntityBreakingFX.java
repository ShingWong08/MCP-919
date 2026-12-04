package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.world.World;

public class EntityBreakingFX extends EntityFX
{
    protected EntityBreakingFX(World worldIn, double posXIn, double posYIn, double posZIn, Item itemIn)
    {
        this(worldIn, posXIn, posYIn, posZIn, itemIn, 0);
    }

    protected EntityBreakingFX(
        World worldIn,
        double posXIn,
        double posYIn,
        double posZIn,
        double xSpeedIn,
        double ySpeedIn,
        double zSpeedIn,
        Item itemIn,
        int meta
    )
    {
        this(worldIn, posXIn, posYIn, posZIn, itemIn, meta);
        this.motionX *= 0.1F;
        this.motionY *= 0.1F;
        this.motionZ *= 0.1F;
        this.motionX += xSpeedIn;
        this.motionY += ySpeedIn;
        this.motionZ += zSpeedIn;
    }

    protected EntityBreakingFX(World worldIn, double posXIn, double posYIn, double posZIn, Item itemIn, int meta)
    {
        super(worldIn, posXIn, posYIn, posZIn, 0.0, 0.0, 0.0);
        this.setParticleIcon(Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getParticleIcon(itemIn, meta));
        this.particleRed = this.particleGreen = this.particleBlue = 1.0F;
        this.particleGravity = Blocks.snow.blockParticleGravity;
        this.particleScale /= 2.0F;
    }

    @Override
    public int getFXLayer()
    {
        return 1;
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
        float minU = (this.particleTextureIndexX + this.particleTextureJitterX / 4.0F) / 16.0F;
        float maxU = minU + 0.015609375F;
        float minV = (this.particleTextureIndexY + this.particleTextureJitterY / 4.0F) / 16.0F;
        float maxV = minV + 0.015609375F;
        float halfSize = 0.1F * this.particleScale;

        if (this.particleIcon != null)
        {
            minU = this.particleIcon.getInterpolatedU(this.particleTextureJitterX / 4.0F * 16.0F);
            maxU = this.particleIcon.getInterpolatedU((this.particleTextureJitterX + 1.0F) / 4.0F * 16.0F);
            minV = this.particleIcon.getInterpolatedV(this.particleTextureJitterY / 4.0F * 16.0F);
            maxV = this.particleIcon.getInterpolatedV((this.particleTextureJitterY + 1.0F) / 4.0F * 16.0F);
        }

        float renderX = (float)(this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX);
        float renderY = (float)(this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY);
        float renderZ = (float)(this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ);
        int brightness = this.getBrightnessForRender(partialTicks);
        int skyLight = brightness >> 16 & 65535;
        int blockLight = brightness & 65535;
        worldRendererIn.pos(renderX - rotationX * halfSize - rotationXY * halfSize, renderY - rotationZ * halfSize, renderZ - rotationYZ * halfSize - rotationXZ * halfSize)
        .tex(minU, maxV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
        .lightmap(skyLight, blockLight)
        .endVertex();
        worldRendererIn.pos(renderX - rotationX * halfSize + rotationXY * halfSize, renderY + rotationZ * halfSize, renderZ - rotationYZ * halfSize + rotationXZ * halfSize)
        .tex(minU, minV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
        .lightmap(skyLight, blockLight)
        .endVertex();
        worldRendererIn.pos(renderX + rotationX * halfSize + rotationXY * halfSize, renderY + rotationZ * halfSize, renderZ + rotationYZ * halfSize + rotationXZ * halfSize)
        .tex(maxU, minV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
        .lightmap(skyLight, blockLight)
        .endVertex();
        worldRendererIn.pos(renderX + rotationX * halfSize - rotationXY * halfSize, renderY - rotationZ * halfSize, renderZ + rotationYZ * halfSize - rotationXZ * halfSize)
        .tex(maxU, maxV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
        .lightmap(skyLight, blockLight)
        .endVertex();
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
            int meta = ints.length > 1 ? ints[1] : 0;
            return new EntityBreakingFX(
                       worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn, Item.getItemById(ints[0]), meta
                   );
        }
    }

    public static class SlimeFactory implements IParticleFactory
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
            return new EntityBreakingFX(worldIn, xCoordIn, yCoordIn, zCoordIn, Items.slime_ball);
        }
    }

    public static class SnowballFactory implements IParticleFactory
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
            return new EntityBreakingFX(worldIn, xCoordIn, yCoordIn, zCoordIn, Items.snowball);
        }
    }
}
