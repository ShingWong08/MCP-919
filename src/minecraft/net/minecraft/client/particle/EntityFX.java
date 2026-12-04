package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityFX extends Entity
{
    protected int particleTextureIndexX;
    protected int particleTextureIndexY;
    protected float particleTextureJitterX;
    protected float particleTextureJitterY;
    protected int particleAge;
    protected int particleMaxAge;
    protected float particleScale;
    protected float particleGravity;
    protected float particleRed;
    protected float particleGreen;
    protected float particleBlue;
    protected float particleAlpha = 1.0F;
    protected TextureAtlasSprite particleIcon;
    public static double interpPosX;
    public static double interpPosY;
    public static double interpPosZ;

    protected EntityFX(World worldIn, double posXIn, double posYIn, double posZIn)
    {
        super(worldIn);
        this.setSize(0.2F, 0.2F);
        this.setPosition(posXIn, posYIn, posZIn);
        this.lastTickPosX = this.prevPosX = posXIn;
        this.lastTickPosY = this.prevPosY = posYIn;
        this.lastTickPosZ = this.prevPosZ = posZIn;
        this.particleRed = this.particleGreen = this.particleBlue = 1.0F;
        this.particleTextureJitterX = this.rand.nextFloat() * 3.0F;
        this.particleTextureJitterY = this.rand.nextFloat() * 3.0F;
        this.particleScale = (this.rand.nextFloat() * 0.5F + 0.5F) * 2.0F;
        this.particleMaxAge = (int)(4.0F / (this.rand.nextFloat() * 0.9F + 0.1F));
        this.particleAge = 0;
    }

    public EntityFX(World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeedIn, double ySpeedIn, double zSpeedIn)
    {
        this(worldIn, xCoordIn, yCoordIn, zCoordIn);
        this.motionX = xSpeedIn + (Math.random() * 2.0 - 1.0) * 0.4F;
        this.motionY = ySpeedIn + (Math.random() * 2.0 - 1.0) * 0.4F;
        this.motionZ = zSpeedIn + (Math.random() * 2.0 - 1.0) * 0.4F;
        float randomSpeed = (float)(Math.random() + Math.random() + 1.0) * 0.15F;
        float motionLength = MathHelper.sqrt_double(
                       this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ
                   );
        this.motionX = this.motionX / motionLength * randomSpeed * 0.4F;
        this.motionY = this.motionY / motionLength * randomSpeed * 0.4F + 0.1F;
        this.motionZ = this.motionZ / motionLength * randomSpeed * 0.4F;
    }

    public EntityFX multiplyVelocity(float multiplier)
    {
        this.motionX *= multiplier;
        this.motionY = (this.motionY - 0.1F) * multiplier + 0.1F;
        this.motionZ *= multiplier;
        return this;
    }

    public EntityFX multipleParticleScaleBy(float scale)
    {
        this.setSize(0.2F * scale, 0.2F * scale);
        this.particleScale *= scale;
        return this;
    }

    public void setRBGColorF(float particleRedIn, float particleGreenIn, float particleBlueIn)
    {
        this.particleRed = particleRedIn;
        this.particleGreen = particleGreenIn;
        this.particleBlue = particleBlueIn;
    }

    public void setAlphaF(float alpha)
    {
        if (this.particleAlpha == 1.0F && alpha < 1.0F)
        {
            Minecraft.getMinecraft().effectRenderer.moveToAlphaLayer(this);
        }
        else if (this.particleAlpha < 1.0F && alpha == 1.0F)
        {
            Minecraft.getMinecraft().effectRenderer.moveToNoAlphaLayer(this);
        }

        this.particleAlpha = alpha;
    }

    public float getRedColorF()
    {
        return this.particleRed;
    }

    public float getGreenColorF()
    {
        return this.particleGreen;
    }

    public float getBlueColorF()
    {
        return this.particleBlue;
    }

    public float getAlpha()
    {
        return this.particleAlpha;
    }

    @Override
    protected boolean canTriggerWalking()
    {
        return false;
    }

    @Override
    protected void entityInit()
    {
    }

    @Override
    public void onUpdate()
    {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;

        if (this.particleAge++ >= this.particleMaxAge)
        {
            this.setDead();
        }

        this.motionY = this.motionY - 0.04 * this.particleGravity;
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.98F;
        this.motionY *= 0.98F;
        this.motionZ *= 0.98F;

        if (this.onGround)
        {
            this.motionX *= 0.7F;
            this.motionZ *= 0.7F;
        }
    }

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
        float minU = this.particleTextureIndexX / 16.0F;
        float maxU = minU + 0.0624375F;
        float minV = this.particleTextureIndexY / 16.0F;
        float maxV = minV + 0.0624375F;
        float halfSize = 0.1F * this.particleScale;

        if (this.particleIcon != null)
        {
            minU = this.particleIcon.getMinU();
            maxU = this.particleIcon.getMaxU();
            minV = this.particleIcon.getMinV();
            maxV = this.particleIcon.getMaxV();
        }

        float renderX = (float)(this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX);
        float renderY = (float)(this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY);
        float renderZ = (float)(this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ);
        int brightness = this.getBrightnessForRender(partialTicks);
        int skyLight = brightness >> 16 & 65535;
        int blockLight = brightness & 65535;
        worldRendererIn.pos(renderX - rotationX * halfSize - rotationXY * halfSize, renderY - rotationZ * halfSize, renderZ - rotationYZ * halfSize - rotationXZ * halfSize)
        .tex(maxU, maxV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
        .lightmap(skyLight, blockLight)
        .endVertex();
        worldRendererIn.pos(renderX - rotationX * halfSize + rotationXY * halfSize, renderY + rotationZ * halfSize, renderZ - rotationYZ * halfSize + rotationXZ * halfSize)
        .tex(maxU, minV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
        .lightmap(skyLight, blockLight)
        .endVertex();
        worldRendererIn.pos(renderX + rotationX * halfSize + rotationXY * halfSize, renderY + rotationZ * halfSize, renderZ + rotationYZ * halfSize + rotationXZ * halfSize)
        .tex(minU, minV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
        .lightmap(skyLight, blockLight)
        .endVertex();
        worldRendererIn.pos(renderX + rotationX * halfSize - rotationXY * halfSize, renderY - rotationZ * halfSize, renderZ + rotationYZ * halfSize - rotationXZ * halfSize)
        .tex(minU, maxV)
        .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
        .lightmap(skyLight, blockLight)
        .endVertex();
    }

    public int getFXLayer()
    {
        return 0;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
    }

    public void setParticleIcon(TextureAtlasSprite icon)
    {
        int fxLayer = this.getFXLayer();

        if (fxLayer == 1)
        {
            this.particleIcon = icon;
        }
        else
        {
            throw new RuntimeException("Invalid call to Particle.setTex, use coordinate methods");
        }
    }

    public void setParticleTextureIndex(int particleTextureIndex)
    {
        if (this.getFXLayer() != 0)
        {
            throw new RuntimeException("Invalid call to Particle.setMiscTex");
        }

        this.particleTextureIndexX = particleTextureIndex % 16;
        this.particleTextureIndexY = particleTextureIndex / 16;
    }

    public void nextTextureIndexX()
    {
        this.particleTextureIndexX++;
    }

    @Override
    public boolean canAttackWithItem()
    {
        return false;
    }

    @Override
    public String toString()
    {
        return this.getClass().getSimpleName()
               + ", Pos ("
               + this.posX
               + ","
               + this.posY
               + ","
               + this.posZ
               + "), RGBA ("
               + this.particleRed
               + ","
               + this.particleGreen
               + ","
               + this.particleBlue
               + ","
               + this.particleAlpha
               + "), Age "
               + this.particleAge;
    }
}
