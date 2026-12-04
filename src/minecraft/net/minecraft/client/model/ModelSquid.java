package net.minecraft.client.model;

import net.minecraft.entity.Entity;

public class ModelSquid extends ModelBase
{
    ModelRenderer squidBody;
    ModelRenderer[] squidTentacles = new ModelRenderer[8];

    public ModelSquid()
    {
        int rotationOffsetY = -16;
        this.squidBody = new ModelRenderer(this, 0, 0);
        this.squidBody.addBox(-6.0F, -8.0F, -6.0F, 12, 16, 12);
        this.squidBody.rotationPointY += 24 + rotationOffsetY;

        for (int index = 0; index < this.squidTentacles.length; index++)
        {
            this.squidTentacles[index] = new ModelRenderer(this, 48, 0);
            double tentacleAngle = index * Math.PI * 2.0 / this.squidTentacles.length;
            float rotationPointX = (float)Math.cos(tentacleAngle) * 5.0F;
            float rotationPointZ = (float)Math.sin(tentacleAngle) * 5.0F;
            this.squidTentacles[index].addBox(-1.0F, 0.0F, -1.0F, 2, 18, 2);
            this.squidTentacles[index].rotationPointX = rotationPointX;
            this.squidTentacles[index].rotationPointZ = rotationPointZ;
            this.squidTentacles[index].rotationPointY = 31 + rotationOffsetY;
            tentacleAngle = index * Math.PI * -2.0 / this.squidTentacles.length + (Math.PI / 2);
            this.squidTentacles[index].rotateAngleY = (float)tentacleAngle;
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        for (ModelRenderer modelRenderer : this.squidTentacles)
        {
            modelRenderer.rotateAngleX = ageInTicks;
        }
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.squidBody.render(scale);

        for (int index = 0; index < this.squidTentacles.length; index++)
        {
            this.squidTentacles[index].render(scale);
        }
    }
}
