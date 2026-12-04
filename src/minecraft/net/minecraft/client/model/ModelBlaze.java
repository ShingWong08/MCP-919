package net.minecraft.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

public class ModelBlaze extends ModelBase
{
    private ModelRenderer[] blazeSticks = new ModelRenderer[12];
    private ModelRenderer blazeHead;

    public ModelBlaze()
    {
        for (int index = 0; index < this.blazeSticks.length; index++)
        {
            this.blazeSticks[index] = new ModelRenderer(this, 0, 16);
            this.blazeSticks[index].addBox(0.0F, 0.0F, 0.0F, 2, 8, 2);
        }

        this.blazeHead = new ModelRenderer(this, 0, 0);
        this.blazeHead.addBox(-4.0F, -4.0F, -4.0F, 8, 8, 8);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.blazeHead.render(scale);

        for (int index = 0; index < this.blazeSticks.length; index++)
        {
            this.blazeSticks[index].render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        float stickAngle = ageInTicks * (float) Math.PI * -0.1F;

        for (int index = 0; index < 4; index++)
        {
            this.blazeSticks[index].rotationPointY = -2.0F + MathHelper.cos((index * 2 + ageInTicks) * 0.25F);
            this.blazeSticks[index].rotationPointX = MathHelper.cos(stickAngle) * 9.0F;
            this.blazeSticks[index].rotationPointZ = MathHelper.sin(stickAngle) * 9.0F;
            stickAngle += (float)(Math.PI / 2);
        }

        stickAngle = (float)(Math.PI / 4) + ageInTicks * (float) Math.PI * 0.03F;

        for (int middleStickIndex = 4; middleStickIndex < 8; middleStickIndex++)
        {
            this.blazeSticks[middleStickIndex].rotationPointY = 2.0F + MathHelper.cos((middleStickIndex * 2 + ageInTicks) * 0.25F);
            this.blazeSticks[middleStickIndex].rotationPointX = MathHelper.cos(stickAngle) * 7.0F;
            this.blazeSticks[middleStickIndex].rotationPointZ = MathHelper.sin(stickAngle) * 7.0F;
            stickAngle += (float)(Math.PI / 2);
        }

        stickAngle = 0.47123894F + ageInTicks * (float) Math.PI * -0.05F;

        for (int lowerStickIndex = 8; lowerStickIndex < 12; lowerStickIndex++)
        {
            this.blazeSticks[lowerStickIndex].rotationPointY = 11.0F + MathHelper.cos((lowerStickIndex * 1.5F + ageInTicks) * 0.5F);
            this.blazeSticks[lowerStickIndex].rotationPointX = MathHelper.cos(stickAngle) * 5.0F;
            this.blazeSticks[lowerStickIndex].rotationPointZ = MathHelper.sin(stickAngle) * 5.0F;
            stickAngle += (float)(Math.PI / 2);
        }

        this.blazeHead.rotateAngleY = netHeadYaw / (180.0F / (float)Math.PI);
        this.blazeHead.rotateAngleX = headPitch / (180.0F / (float)Math.PI);
    }
}
