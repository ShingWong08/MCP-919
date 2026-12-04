package net.minecraft.client.renderer.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;

public class TextureClock extends TextureAtlasSprite
{
    private double currentAngle;
    private double angleDelta;

    public TextureClock(String iconName)
    {
        super(iconName);
    }

    @Override
    public void updateAnimation()
    {
        if (!this.framesTextureData.isEmpty())
        {
            Minecraft minecraft = Minecraft.getMinecraft();
            double targetAngle = 0.0;

            if (minecraft.theWorld != null && minecraft.thePlayer != null)
            {
                targetAngle = minecraft.theWorld.getCelestialAngle(1.0F);

                if (!minecraft.theWorld.provider.isSurfaceWorld())
                {
                    targetAngle = Math.random();
                }
            }

            double angleDifference = targetAngle - this.currentAngle;

            while (angleDifference < -0.5)
            {
                angleDifference++;
            }

            while (angleDifference >= 0.5)
            {
                angleDifference--;
            }

            angleDifference = MathHelper.clamp_double(angleDifference, -1.0, 1.0);
            this.angleDelta += angleDifference * 0.1;
            this.angleDelta *= 0.8;
            this.currentAngle = this.currentAngle + this.angleDelta;
            int frameCounter = (int)((this.currentAngle + 1.0) * this.framesTextureData.size()) % this.framesTextureData.size();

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
