package net.minecraft.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityIronGolem;

public class ModelIronGolem extends ModelBase
{
    public ModelRenderer ironGolemHead;
    public ModelRenderer ironGolemBody;
    public ModelRenderer ironGolemRightArm;
    public ModelRenderer ironGolemLeftArm;
    public ModelRenderer ironGolemLeftLeg;
    public ModelRenderer ironGolemRightLeg;

    public ModelIronGolem()
    {
        this(0.0F);
    }

    public ModelIronGolem(float scaleFactor)
    {
        this(scaleFactor, -7.0F);
    }

    public ModelIronGolem(float scaleFactor, float rotationOffsetY)
    {
        int textureWidthIn = 128;
        int textureHeightIn = 128;
        this.ironGolemHead = new ModelRenderer(this).setTextureSize(textureWidthIn, textureHeightIn);
        this.ironGolemHead.setRotationPoint(0.0F, 0.0F + rotationOffsetY, -2.0F);
        this.ironGolemHead.setTextureOffset(0, 0).addBox(-4.0F, -12.0F, -5.5F, 8, 10, 8, scaleFactor);
        this.ironGolemHead.setTextureOffset(24, 0).addBox(-1.0F, -5.0F, -7.5F, 2, 4, 2, scaleFactor);
        this.ironGolemBody = new ModelRenderer(this).setTextureSize(textureWidthIn, textureHeightIn);
        this.ironGolemBody.setRotationPoint(0.0F, 0.0F + rotationOffsetY, 0.0F);
        this.ironGolemBody.setTextureOffset(0, 40).addBox(-9.0F, -2.0F, -6.0F, 18, 12, 11, scaleFactor);
        this.ironGolemBody.setTextureOffset(0, 70).addBox(-4.5F, 10.0F, -3.0F, 9, 5, 6, scaleFactor + 0.5F);
        this.ironGolemRightArm = new ModelRenderer(this).setTextureSize(textureWidthIn, textureHeightIn);
        this.ironGolemRightArm.setRotationPoint(0.0F, -7.0F, 0.0F);
        this.ironGolemRightArm.setTextureOffset(60, 21).addBox(-13.0F, -2.5F, -3.0F, 4, 30, 6, scaleFactor);
        this.ironGolemLeftArm = new ModelRenderer(this).setTextureSize(textureWidthIn, textureHeightIn);
        this.ironGolemLeftArm.setRotationPoint(0.0F, -7.0F, 0.0F);
        this.ironGolemLeftArm.setTextureOffset(60, 58).addBox(9.0F, -2.5F, -3.0F, 4, 30, 6, scaleFactor);
        this.ironGolemLeftLeg = new ModelRenderer(this, 0, 22).setTextureSize(textureWidthIn, textureHeightIn);
        this.ironGolemLeftLeg.setRotationPoint(-4.0F, 18.0F + rotationOffsetY, 0.0F);
        this.ironGolemLeftLeg.setTextureOffset(37, 0).addBox(-3.5F, -3.0F, -3.0F, 6, 16, 5, scaleFactor);
        this.ironGolemRightLeg = new ModelRenderer(this, 0, 22).setTextureSize(textureWidthIn, textureHeightIn);
        this.ironGolemRightLeg.mirror = true;
        this.ironGolemRightLeg.setTextureOffset(60, 0).setRotationPoint(5.0F, 18.0F + rotationOffsetY, 0.0F);
        this.ironGolemRightLeg.addBox(-3.5F, -3.0F, -3.0F, 6, 16, 5, scaleFactor);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.ironGolemHead.render(scale);
        this.ironGolemBody.render(scale);
        this.ironGolemLeftLeg.render(scale);
        this.ironGolemRightLeg.render(scale);
        this.ironGolemRightArm.render(scale);
        this.ironGolemLeftArm.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        this.ironGolemHead.rotateAngleY = netHeadYaw / (180.0F / (float)Math.PI);
        this.ironGolemHead.rotateAngleX = headPitch / (180.0F / (float)Math.PI);
        this.ironGolemLeftLeg.rotateAngleX = -1.5F * this.triangleWave(limbSwing, 13.0F) * limbSwingAmount;
        this.ironGolemRightLeg.rotateAngleX = 1.5F * this.triangleWave(limbSwing, 13.0F) * limbSwingAmount;
        this.ironGolemLeftLeg.rotateAngleY = 0.0F;
        this.ironGolemRightLeg.rotateAngleY = 0.0F;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTickTime)
    {
        EntityIronGolem entityIronGolem = (EntityIronGolem)entitylivingbaseIn;
        int attackTimer = entityIronGolem.getAttackTimer();

        if (attackTimer > 0)
        {
            this.ironGolemRightArm.rotateAngleX = -2.0F + 1.5F * this.triangleWave(attackTimer - partialTickTime, 10.0F);
            this.ironGolemLeftArm.rotateAngleX = -2.0F + 1.5F * this.triangleWave(attackTimer - partialTickTime, 10.0F);
        }
        else
        {
            int holdRoseTick = entityIronGolem.getHoldRoseTick();

            if (holdRoseTick > 0)
            {
                this.ironGolemRightArm.rotateAngleX = -0.8F + 0.025F * this.triangleWave(holdRoseTick, 70.0F);
                this.ironGolemLeftArm.rotateAngleX = 0.0F;
            }
            else
            {
                this.ironGolemRightArm.rotateAngleX = (-0.2F + 1.5F * this.triangleWave(limbSwing, 13.0F)) * limbSwingAmount;
                this.ironGolemLeftArm.rotateAngleX = (-0.2F - 1.5F * this.triangleWave(limbSwing, 13.0F)) * limbSwingAmount;
            }
        }
    }

    private float triangleWave(float waveInput, float wavePeriod)
    {
        return (Math.abs(waveInput % wavePeriod - wavePeriod * 0.5F) - wavePeriod * 0.25F) / (wavePeriod * 0.25F);
    }
}
