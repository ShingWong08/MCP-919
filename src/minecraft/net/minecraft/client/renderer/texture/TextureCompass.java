package net.minecraft.client.renderer.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class TextureCompass extends TextureAtlasSprite
{
    public double currentAngle;
    public double angleDelta;
    public static String locationSprite;

    public TextureCompass(String iconName)
    {
        super(iconName);
        locationSprite = iconName;
    }

    @Override
    public void updateAnimation()
    {
        Minecraft minecraft = Minecraft.getMinecraft();

        if (minecraft.theWorld != null && minecraft.thePlayer != null)
        {
            this.updateCompass(
                minecraft.theWorld,
                minecraft.thePlayer.posX,
                minecraft.thePlayer.posZ,
                minecraft.thePlayer.rotationYaw,
                false,
                false
            );
        }
        else
        {
            this.updateCompass(null, 0.0, 0.0, 0.0, true, false);
        }
    }

    public void updateCompass(World worldIn, double posX, double posZ, double rotationYaw, boolean ignoreWorld, boolean skipSmoothing)
    {
        if (!this.framesTextureData.isEmpty())
        {
            double currentAngle = 0.0;

            if (worldIn != null && !ignoreWorld)
            {
                BlockPos spawnPoint = worldIn.getSpawnPoint();
                double spawnDeltaX = spawnPoint.getX() - posX;
                double spawnDeltaZ = spawnPoint.getZ() - posZ;
                rotationYaw %= 360.0;
                currentAngle = -((rotationYaw - 90.0) * Math.PI / 180.0 - Math.atan2(spawnDeltaZ, spawnDeltaX));

                if (!worldIn.provider.isSurfaceWorld())
                {
                    currentAngle = Math.random() * (float) Math.PI * 2.0;
                }
            }

            if (skipSmoothing)
            {
                this.currentAngle = currentAngle;
            }
            else
            {
                double angleDifference = currentAngle - this.currentAngle;

                while (angleDifference < -Math.PI)
                {
                    angleDifference += Math.PI * 2;
                }

                while (angleDifference >= Math.PI)
                {
                    angleDifference -= Math.PI * 2;
                }

                angleDifference = MathHelper.clamp_double(angleDifference, -1.0, 1.0);
                this.angleDelta += angleDifference * 0.1;
                this.angleDelta *= 0.8;
                this.currentAngle = this.currentAngle + this.angleDelta;
            }

            int frameCounter = (int)((this.currentAngle / (Math.PI * 2) + 1.0) * this.framesTextureData.size()) % this.framesTextureData.size();

            while (frameCounter < 0)
            {
                frameCounter = (frameCounter + this.framesTextureData.size()) % this.framesTextureData.size();
            }

            if (frameCounter != this.frameCounter)
            {
                this.frameCounter = frameCounter;
                TextureUtil.uploadTextureMipmap(
                    this.framesTextureData.get(this.frameCounter), this.width, this.height, this.originX, this.originY, false, false
                );
            }
        }
    }
}
