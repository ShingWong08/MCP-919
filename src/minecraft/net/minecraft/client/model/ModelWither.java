package net.minecraft.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.util.MathHelper;

public class ModelWither extends ModelBase
{
    private ModelRenderer[] upperBodyParts;
    private ModelRenderer[] heads;

    public ModelWither(float scaleFactor)
    {
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.upperBodyParts = new ModelRenderer[3];
        this.upperBodyParts[0] = new ModelRenderer(this, 0, 16);
        this.upperBodyParts[0].addBox(-10.0F, 3.9F, -0.5F, 20, 3, 3, scaleFactor);
        this.upperBodyParts[1] = new ModelRenderer(this).setTextureSize(this.textureWidth, this.textureHeight);
        this.upperBodyParts[1].setRotationPoint(-2.0F, 6.9F, -0.5F);
        this.upperBodyParts[1].setTextureOffset(0, 22).addBox(0.0F, 0.0F, 0.0F, 3, 10, 3, scaleFactor);
        this.upperBodyParts[1].setTextureOffset(24, 22).addBox(-4.0F, 1.5F, 0.5F, 11, 2, 2, scaleFactor);
        this.upperBodyParts[1].setTextureOffset(24, 22).addBox(-4.0F, 4.0F, 0.5F, 11, 2, 2, scaleFactor);
        this.upperBodyParts[1].setTextureOffset(24, 22).addBox(-4.0F, 6.5F, 0.5F, 11, 2, 2, scaleFactor);
        this.upperBodyParts[2] = new ModelRenderer(this, 12, 22);
        this.upperBodyParts[2].addBox(0.0F, 0.0F, 0.0F, 3, 6, 3, scaleFactor);
        this.heads = new ModelRenderer[3];
        this.heads[0] = new ModelRenderer(this, 0, 0);
        this.heads[0].addBox(-4.0F, -4.0F, -4.0F, 8, 8, 8, scaleFactor);
        this.heads[1] = new ModelRenderer(this, 32, 0);
        this.heads[1].addBox(-4.0F, -4.0F, -4.0F, 6, 6, 6, scaleFactor);
        this.heads[1].rotationPointX = -8.0F;
        this.heads[1].rotationPointY = 4.0F;
        this.heads[2] = new ModelRenderer(this, 32, 0);
        this.heads[2].addBox(-4.0F, -4.0F, -4.0F, 6, 6, 6, scaleFactor);
        this.heads[2].rotationPointX = 10.0F;
        this.heads[2].rotationPointY = 4.0F;
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);

        for (ModelRenderer modelRenderer : this.heads)
        {
            modelRenderer.render(scale);
        }

        for (ModelRenderer upperBodyPart : this.upperBodyParts)
        {
            upperBodyPart.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        float bodySwayCycle = MathHelper.cos(ageInTicks * 0.1F);
        this.upperBodyParts[1].rotateAngleX = (0.065F + 0.05F * bodySwayCycle) * (float) Math.PI;
        this.upperBodyParts[2]
        .setRotationPoint(
            -2.0F,
            6.9F + MathHelper.cos(this.upperBodyParts[1].rotateAngleX) * 10.0F,
            -0.5F + MathHelper.sin(this.upperBodyParts[1].rotateAngleX) * 10.0F
        );
        this.upperBodyParts[2].rotateAngleX = (0.265F + 0.1F * bodySwayCycle) * (float) Math.PI;
        this.heads[0].rotateAngleY = netHeadYaw / (180.0F / (float)Math.PI);
        this.heads[0].rotateAngleX = headPitch / (180.0F / (float)Math.PI);
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTickTime)
    {
        EntityWither entityWither = (EntityWither)entitylivingbaseIn;

        for (int index = 1; index < 3; index++)
        {
            this.heads[index].rotateAngleY = (entityWither.getHeadYRotation(index - 1) - entitylivingbaseIn.renderYawOffset) / (180.0F / (float)Math.PI);
            this.heads[index].rotateAngleX = entityWither.getHeadXRotation(index - 1) / (180.0F / (float)Math.PI);
        }
    }
}
