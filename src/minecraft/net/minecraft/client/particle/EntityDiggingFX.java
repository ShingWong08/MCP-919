package net.minecraft.client.particle;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class EntityDiggingFX extends EntityFX
{
    private IBlockState sourceState;
    private BlockPos sourcePos;

    protected EntityDiggingFX(
        World worldIn,
        double xCoordIn,
        double yCoordIn,
        double zCoordIn,
        double xSpeedIn,
        double ySpeedIn,
        double zSpeedIn,
        IBlockState state
    )
    {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);
        this.sourceState = state;
        this.setParticleIcon(Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes().getTexture(state));
        this.particleGravity = state.getBlock().blockParticleGravity;
        this.particleRed = this.particleGreen = this.particleBlue = 0.6F;
        this.particleScale /= 2.0F;
    }

    public EntityDiggingFX setBlockPos(BlockPos pos)
    {
        this.sourcePos = pos;

        if (this.sourceState.getBlock() == Blocks.grass)
        {
            return this;
        }

        int blockColor = this.sourceState.getBlock().colorMultiplier(this.worldObj, pos);
        this.particleRed *= (blockColor >> 16 & 0xFF) / 255.0F;
        this.particleGreen *= (blockColor >> 8 & 0xFF) / 255.0F;
        this.particleBlue *= (blockColor & 0xFF) / 255.0F;
        return this;
    }

    public EntityDiggingFX init()
    {
        this.sourcePos = new BlockPos(this.posX, this.posY, this.posZ);
        Block block = this.sourceState.getBlock();

        if (block == Blocks.grass)
        {
            return this;
        }

        int renderColor = block.getRenderColor(this.sourceState);
        this.particleRed *= (renderColor >> 16 & 0xFF) / 255.0F;
        this.particleGreen *= (renderColor >> 8 & 0xFF) / 255.0F;
        this.particleBlue *= (renderColor & 0xFF) / 255.0F;
        return this;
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

    @Override
    public int getBrightnessForRender(float partialTicks)
    {
        int brightness = super.getBrightnessForRender(partialTicks);
        int sourceBrightness = 0;

        if (this.worldObj.isBlockLoaded(this.sourcePos))
        {
            sourceBrightness = this.worldObj.getCombinedLight(this.sourcePos, 0);
        }

        return brightness == 0 ? sourceBrightness : brightness;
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
            return new EntityDiggingFX(
                       worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn, Block.getStateById(ints[0])
                   )
                   .init();
        }
    }
}
