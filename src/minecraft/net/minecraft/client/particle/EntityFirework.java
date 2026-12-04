package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemDye;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityFirework
{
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
            EntityFirework.SparkFX entityfirework$sparkfx = new EntityFirework.SparkFX(
                worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn, Minecraft.getMinecraft().effectRenderer
            );
            entityfirework$sparkfx.setAlphaF(0.99F);
            return entityfirework$sparkfx;
        }
    }

    public static class OverlayFX extends EntityFX
    {
        protected OverlayFX(World world, double posXIn, double posYIn, double posZIn)
        {
            super(world, posXIn, posYIn, posZIn);
            this.particleMaxAge = 4;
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
            float minU = 0.25F;
            float maxU = 0.5F;
            float minV = 0.125F;
            float maxV = 0.375F;
            float flashSize = 7.1F * MathHelper.sin((this.particleAge + partialTicks - 1.0F) * 0.25F * (float) Math.PI);
            this.particleAlpha = 0.6F - (this.particleAge + partialTicks - 1.0F) * 0.25F * 0.5F;
            float renderX = (float)(this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX);
            float renderY = (float)(this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY);
            float renderZ = (float)(this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ);
            int brightness = this.getBrightnessForRender(partialTicks);
            int skyLight = brightness >> 16 & 65535;
            int blockLight = brightness & 65535;
            worldRendererIn.pos(renderX - rotationX * flashSize - rotationXY * flashSize, renderY - rotationZ * flashSize, renderZ - rotationYZ * flashSize - rotationXZ * flashSize)
            .tex(0.5, 0.375)
            .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
            .lightmap(skyLight, blockLight)
            .endVertex();
            worldRendererIn.pos(renderX - rotationX * flashSize + rotationXY * flashSize, renderY + rotationZ * flashSize, renderZ - rotationYZ * flashSize + rotationXZ * flashSize)
            .tex(0.5, 0.125)
            .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
            .lightmap(skyLight, blockLight)
            .endVertex();
            worldRendererIn.pos(renderX + rotationX * flashSize + rotationXY * flashSize, renderY + rotationZ * flashSize, renderZ + rotationYZ * flashSize + rotationXZ * flashSize)
            .tex(0.25, 0.125)
            .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
            .lightmap(skyLight, blockLight)
            .endVertex();
            worldRendererIn.pos(renderX + rotationX * flashSize - rotationXY * flashSize, renderY - rotationZ * flashSize, renderZ + rotationYZ * flashSize - rotationXZ * flashSize)
            .tex(0.25, 0.375)
            .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha)
            .lightmap(skyLight, blockLight)
            .endVertex();
        }
    }

    public static class SparkFX extends EntityFX
    {
        private int baseTextureIndex = 160;
        private boolean trail;
        private boolean twinkle;
        private final EffectRenderer effectRenderer;
        private float fadeColourRed;
        private float fadeColourGreen;
        private float fadeColourBlue;
        private boolean hasFadeColour;

        public SparkFX(
            World world,
            double posXIn,
            double posYIn,
            double posZIn,
            double motionX,
            double motionY,
            double motionZ,
            EffectRenderer effectRenderer
        )
        {
            super(world, posXIn, posYIn, posZIn);
            this.motionX = motionX;
            this.motionY = motionY;
            this.motionZ = motionZ;
            this.effectRenderer = effectRenderer;
            this.particleScale *= 0.75F;
            this.particleMaxAge = 48 + this.rand.nextInt(12);
            this.noClip = false;
        }

        public void setTrail(boolean trailIn)
        {
            this.trail = trailIn;
        }

        public void setTwinkle(boolean twinkleIn)
        {
            this.twinkle = twinkleIn;
        }

        public void setColour(int colour)
        {
            float red = ((colour & 0xFF0000) >> 16) / 255.0F;
            float green = ((colour & 0xFF00) >> 8) / 255.0F;
            float blue = ((colour & 0xFF) >> 0) / 255.0F;
            float colorScale = 1.0F;
            this.setRBGColorF(red * colorScale, green * colorScale, blue * colorScale);
        }

        public void setFadeColour(int faceColour)
        {
            this.fadeColourRed = ((faceColour & 0xFF0000) >> 16) / 255.0F;
            this.fadeColourGreen = ((faceColour & 0xFF00) >> 8) / 255.0F;
            this.fadeColourBlue = ((faceColour & 0xFF) >> 0) / 255.0F;
            this.hasFadeColour = true;
        }

        @Override
        public AxisAlignedBB getCollisionBoundingBox()
        {
            return null;
        }

        @Override
        public boolean canBePushed()
        {
            return false;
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
            if (!this.twinkle || this.particleAge < this.particleMaxAge / 3 || (this.particleAge + this.particleMaxAge) / 3 % 2 == 0)
            {
                super.renderParticle(worldRendererIn, entityIn, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
            }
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

            if (this.particleAge > this.particleMaxAge / 2)
            {
                this.setAlphaF(1.0F - ((float)this.particleAge - this.particleMaxAge / 2) / this.particleMaxAge);

                if (this.hasFadeColour)
                {
                    this.particleRed = this.particleRed + (this.fadeColourRed - this.particleRed) * 0.2F;
                    this.particleGreen = this.particleGreen + (this.fadeColourGreen - this.particleGreen) * 0.2F;
                    this.particleBlue = this.particleBlue + (this.fadeColourBlue - this.particleBlue) * 0.2F;
                }
            }

            this.setParticleTextureIndex(this.baseTextureIndex + (7 - this.particleAge * 8 / this.particleMaxAge));
            this.motionY -= 0.004;
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.91F;
            this.motionY *= 0.91F;
            this.motionZ *= 0.91F;

            if (this.onGround)
            {
                this.motionX *= 0.7F;
                this.motionZ *= 0.7F;
            }

            if (this.trail && this.particleAge < this.particleMaxAge / 2 && (this.particleAge + this.particleMaxAge) % 2 == 0)
            {
                EntityFirework.SparkFX entityfirework$sparkfx = new EntityFirework.SparkFX(
                    this.worldObj, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, this.effectRenderer
                );
                entityfirework$sparkfx.setAlphaF(0.99F);
                entityfirework$sparkfx.setRBGColorF(this.particleRed, this.particleGreen, this.particleBlue);
                entityfirework$sparkfx.particleAge = entityfirework$sparkfx.particleMaxAge / 2;

                if (this.hasFadeColour)
                {
                    entityfirework$sparkfx.hasFadeColour = true;
                    entityfirework$sparkfx.fadeColourRed = this.fadeColourRed;
                    entityfirework$sparkfx.fadeColourGreen = this.fadeColourGreen;
                    entityfirework$sparkfx.fadeColourBlue = this.fadeColourBlue;
                }

                entityfirework$sparkfx.twinkle = this.twinkle;
                this.effectRenderer.addEffect(entityfirework$sparkfx);
            }
        }

        @Override
        public int getBrightnessForRender(float partialTicks)
        {
            return 15728880;
        }

        @Override
        public float getBrightness(float partialTicks)
        {
            return 1.0F;
        }
    }

    public static class StarterFX extends EntityFX
    {
        private int fireworkAge;
        private final EffectRenderer theEffectRenderer;
        private NBTTagList fireworkExplosions;
        boolean twinkle;

        public StarterFX(
            World world,
            double xCoordIn,
            double yCoordIn,
            double zCoordIn,
            double motionX,
            double motionY,
            double motionZ,
            EffectRenderer effectRenderer,
            NBTTagCompound nbtTagCompound
        )
        {
            super(world, xCoordIn, yCoordIn, zCoordIn, 0.0, 0.0, 0.0);
            this.motionX = motionX;
            this.motionY = motionY;
            this.motionZ = motionZ;
            this.theEffectRenderer = effectRenderer;
            this.particleMaxAge = 8;

            if (nbtTagCompound != null)
            {
                this.fireworkExplosions = nbtTagCompound.getTagList("Explosions", 10);

                if (this.fireworkExplosions.tagCount() == 0)
                {
                    this.fireworkExplosions = null;
                }
                else
                {
                    this.particleMaxAge = this.fireworkExplosions.tagCount() * 2 - 1;

                    for (int index = 0; index < this.fireworkExplosions.tagCount(); index++)
                    {
                        NBTTagCompound compoundTagAt = this.fireworkExplosions.getCompoundTagAt(index);

                        if (compoundTagAt.getBoolean("Flicker"))
                        {
                            this.twinkle = true;
                            this.particleMaxAge += 15;
                            break;
                        }
                    }
                }
            }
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
        }

        @Override
        public void onUpdate()
        {
            if (this.fireworkAge == 0 && this.fireworkExplosions != null)
            {
                boolean isFarFromCamera = this.isFarFromCamera();
                boolean isLargeBlast = false;

                if (this.fireworkExplosions.tagCount() >= 3)
                {
                    isLargeBlast = true;
                }
                else
                {
                    for (int index = 0; index < this.fireworkExplosions.tagCount(); index++)
                    {
                        NBTTagCompound compoundTagAt = this.fireworkExplosions.getCompoundTagAt(index);

                        if (compoundTagAt.getByte("Type") == 1)
                        {
                            isLargeBlast = true;
                            break;
                        }
                    }
                }

                String soundName = "fireworks." + (isLargeBlast ? "largeBlast" : "blast") + (isFarFromCamera ? "_far" : "");
                this.worldObj
                .playSound(this.posX, this.posY, this.posZ, soundName, 20.0F, 0.95F + this.rand.nextFloat() * 0.1F, true);
            }

            if (this.fireworkAge % 2 == 0 && this.fireworkExplosions != null && this.fireworkAge / 2 < this.fireworkExplosions.tagCount())
            {
                int explosionIndex = this.fireworkAge / 2;
                NBTTagCompound explosionTag = this.fireworkExplosions.getCompoundTagAt(explosionIndex);
                int explosionType = explosionTag.getByte("Type");
                boolean trail = explosionTag.getBoolean("Trail");
                boolean twinkleIn = explosionTag.getBoolean("Flicker");
                int[] intArray = explosionTag.getIntArray("Colors");
                int[] fadeColors = explosionTag.getIntArray("FadeColors");

                if (intArray.length == 0)
                {
                    intArray = new int[] {ItemDye.dyeColors[0]};
                }

                if (explosionType == 1)
                {
                    this.createBall(0.5, 4, intArray, fadeColors, trail, twinkleIn);
                }
                else if (explosionType == 2)
                {
                    this.createShaped(
                        0.5,
                        new double[][]
                        {
                            {0.0, 1.0},
                            {0.3455, 0.309},
                            {0.9511, 0.309},
                            {0.3795918367346939, -0.12653061224489795},
                            {0.6122448979591837, -0.8040816326530612},
                            {0.0, -0.35918367346938773}
                        },
                        intArray,
                        fadeColors,
                        trail,
                        twinkleIn,
                        false
                    );
                }
                else if (explosionType == 3)
                {
                    this.createShaped(
                        0.5,
                        new double[][]
                        {
                            {0.0, 0.2},
                            {0.2, 0.2},
                            {0.2, 0.6},
                            {0.6, 0.6},
                            {0.6, 0.2},
                            {0.2, 0.2},
                            {0.2, 0.0},
                            {0.4, 0.0},
                            {0.4, -0.6},
                            {0.2, -0.6},
                            {0.2, -0.4},
                            {0.0, -0.4}
                        },
                        intArray,
                        fadeColors,
                        trail,
                        twinkleIn,
                        true
                    );
                }
                else if (explosionType == 4)
                {
                    this.createBurst(intArray, fadeColors, trail, twinkleIn);
                }
                else
                {
                    this.createBall(0.25, 2, intArray, fadeColors, trail, twinkleIn);
                }

                int flashColor = intArray[0];
                float particleRedIn = ((flashColor & 0xFF0000) >> 16) / 255.0F;
                float particleGreenIn = ((flashColor & 0xFF00) >> 8) / 255.0F;
                float particleBlueIn = ((flashColor & 0xFF) >> 0) / 255.0F;
                EntityFirework.OverlayFX entityfirework$overlayfx = new EntityFirework.OverlayFX(
                    this.worldObj, this.posX, this.posY, this.posZ
                );
                entityfirework$overlayfx.setRBGColorF(particleRedIn, particleGreenIn, particleBlueIn);
                this.theEffectRenderer.addEffect(entityfirework$overlayfx);
            }

            this.fireworkAge++;

            if (this.fireworkAge > this.particleMaxAge)
            {
                if (this.twinkle)
                {
                    boolean isTwinkleFar = this.isFarFromCamera();
                    String twinkleSoundName = "fireworks." + (isTwinkleFar ? "twinkle_far" : "twinkle");
                    this.worldObj
                    .playSound(this.posX, this.posY, this.posZ, twinkleSoundName, 20.0F, 0.9F + this.rand.nextFloat() * 0.15F, true);
                }

                this.setDead();
            }
        }

        private boolean isFarFromCamera()
        {
            Minecraft minecraft = Minecraft.getMinecraft();
            return minecraft == null
                   || minecraft.getRenderViewEntity() == null
                   || !(minecraft.getRenderViewEntity().getDistanceSq(this.posX, this.posY, this.posZ) < 256.0);
        }

        private void createParticle(
            double x,
            double y,
            double z,
            double motionX,
            double motionY,
            double motionZ,
            int[] sparkColors,
            int[] sparkColorFades,
            boolean hasTrail,
            boolean hasTwinkle
        )
        {
            EntityFirework.SparkFX entityfirework$sparkfx = new EntityFirework.SparkFX(
                this.worldObj, x, y, z, motionX, motionY, motionZ, this.theEffectRenderer
            );
            entityfirework$sparkfx.setAlphaF(0.99F);
            entityfirework$sparkfx.setTrail(hasTrail);
            entityfirework$sparkfx.setTwinkle(hasTwinkle);
            int colorIndex = this.rand.nextInt(sparkColors.length);
            entityfirework$sparkfx.setColour(sparkColors[colorIndex]);

            if (sparkColorFades != null && sparkColorFades.length > 0)
            {
                entityfirework$sparkfx.setFadeColour(sparkColorFades[this.rand.nextInt(sparkColorFades.length)]);
            }

            this.theEffectRenderer.addEffect(entityfirework$sparkfx);
        }

        private void createBall(double speed, int size, int[] colours, int[] fadeColours, boolean trail, boolean twinkleIn)
        {
            double posX = this.posX;
            double posY = this.posY;
            double posZ = this.posZ;

            for (int index = -size; index <= size; index++)
            {
                for (int gridX = -size; gridX <= size; gridX++)
                {
                    for (int gridZ = -size; gridZ <= size; gridZ++)
                    {
                        double offsetX = gridX + (this.rand.nextDouble() - this.rand.nextDouble()) * 0.5;
                        double offsetY = index + (this.rand.nextDouble() - this.rand.nextDouble()) * 0.5;
                        double offsetZ = gridZ + (this.rand.nextDouble() - this.rand.nextDouble()) * 0.5;
                        double speedDivisor = MathHelper.sqrt_double(offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ) / speed + this.rand.nextGaussian() * 0.05;
                        this.createParticle(posX, posY, posZ, offsetX / speedDivisor, offsetY / speedDivisor, offsetZ / speedDivisor, colours, fadeColours, trail, twinkleIn);

                        if (index != -size && index != size && gridX != -size && gridX != size)
                        {
                            gridZ += size * 2 - 1;
                        }
                    }
                }
            }
        }

        private void createShaped(
            double speed, double[][] shape, int[] colours, int[] fadeColours, boolean trail, boolean twinkleIn, boolean isCreeperShape
        )
        {
            double firstPointX = shape[0][0];
            double firstPointY = shape[0][1];
            this.createParticle(
                this.posX, this.posY, this.posZ, firstPointX * speed, firstPointY * speed, 0.0, colours, fadeColours, trail, twinkleIn
            );
            float baseAngle = this.rand.nextFloat() * (float) Math.PI;
            double angleStep = isCreeperShape ? 0.034 : 0.34;

            for (int index = 0; index < 3; index++)
            {
                double rotationAngle = baseAngle + index * (float) Math.PI * angleStep;
                double prevPointX = firstPointX;
                double prevPointY = firstPointY;

                for (int pointIndex = 1; pointIndex < shape.length; pointIndex++)
                {
                    double pointX = shape[pointIndex][0];
                    double pointY = shape[pointIndex][1];

                    for (double lerpStep = 0.25; lerpStep <= 1.0; lerpStep += 0.25)
                    {
                        double horizontalMotion = (prevPointX + (pointX - prevPointX) * lerpStep) * speed;
                        double motionY = (prevPointY + (pointY - prevPointY) * lerpStep) * speed;
                        double motionZ = horizontalMotion * Math.sin(rotationAngle);
                        horizontalMotion *= Math.cos(rotationAngle);

                        for (double mirrorSign = -1.0; mirrorSign <= 1.0; mirrorSign += 2.0)
                        {
                            this.createParticle(
                                this.posX, this.posY, this.posZ, horizontalMotion * mirrorSign, motionY, motionZ * mirrorSign, colours, fadeColours, trail, twinkleIn
                            );
                        }
                    }

                    prevPointX = pointX;
                    prevPointY = pointY;
                }
            }
        }

        private void createBurst(int[] colours, int[] fadeColours, boolean trail, boolean twinkleIn)
        {
            double driftX = this.rand.nextGaussian() * 0.05;
            double driftZ = this.rand.nextGaussian() * 0.05;

            for (int index = 0; index < 70; index++)
            {
                double motionX = this.motionX * 0.5 + this.rand.nextGaussian() * 0.15 + driftX;
                double motionZ = this.motionZ * 0.5 + this.rand.nextGaussian() * 0.15 + driftZ;
                double motionY = this.motionY * 0.5 + this.rand.nextDouble() * 0.5;
                this.createParticle(this.posX, this.posY, this.posZ, motionX, motionY, motionZ, colours, fadeColours, trail, twinkleIn);
            }
        }

        @Override
        public int getFXLayer()
        {
            return 0;
        }
    }
}
