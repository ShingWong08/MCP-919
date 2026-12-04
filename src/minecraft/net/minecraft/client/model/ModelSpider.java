package net.minecraft.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

public class ModelSpider extends ModelBase
{
    public ModelRenderer spiderHead;
    public ModelRenderer spiderNeck;
    public ModelRenderer spiderBody;
    public ModelRenderer spiderLeg1;
    public ModelRenderer spiderLeg2;
    public ModelRenderer spiderLeg3;
    public ModelRenderer spiderLeg4;
    public ModelRenderer spiderLeg5;
    public ModelRenderer spiderLeg6;
    public ModelRenderer spiderLeg7;
    public ModelRenderer spiderLeg8;

    public ModelSpider()
    {
        float scaleFactor = 0.0F;
        int rotationPointYIn = 15;
        this.spiderHead = new ModelRenderer(this, 32, 4);
        this.spiderHead.addBox(-4.0F, -4.0F, -8.0F, 8, 8, 8, scaleFactor);
        this.spiderHead.setRotationPoint(0.0F, rotationPointYIn, -3.0F);
        this.spiderNeck = new ModelRenderer(this, 0, 0);
        this.spiderNeck.addBox(-3.0F, -3.0F, -3.0F, 6, 6, 6, scaleFactor);
        this.spiderNeck.setRotationPoint(0.0F, rotationPointYIn, 0.0F);
        this.spiderBody = new ModelRenderer(this, 0, 12);
        this.spiderBody.addBox(-5.0F, -4.0F, -6.0F, 10, 8, 12, scaleFactor);
        this.spiderBody.setRotationPoint(0.0F, rotationPointYIn, 9.0F);
        this.spiderLeg1 = new ModelRenderer(this, 18, 0);
        this.spiderLeg1.addBox(-15.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg1.setRotationPoint(-4.0F, rotationPointYIn, 2.0F);
        this.spiderLeg2 = new ModelRenderer(this, 18, 0);
        this.spiderLeg2.addBox(-1.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg2.setRotationPoint(4.0F, rotationPointYIn, 2.0F);
        this.spiderLeg3 = new ModelRenderer(this, 18, 0);
        this.spiderLeg3.addBox(-15.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg3.setRotationPoint(-4.0F, rotationPointYIn, 1.0F);
        this.spiderLeg4 = new ModelRenderer(this, 18, 0);
        this.spiderLeg4.addBox(-1.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg4.setRotationPoint(4.0F, rotationPointYIn, 1.0F);
        this.spiderLeg5 = new ModelRenderer(this, 18, 0);
        this.spiderLeg5.addBox(-15.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg5.setRotationPoint(-4.0F, rotationPointYIn, 0.0F);
        this.spiderLeg6 = new ModelRenderer(this, 18, 0);
        this.spiderLeg6.addBox(-1.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg6.setRotationPoint(4.0F, rotationPointYIn, 0.0F);
        this.spiderLeg7 = new ModelRenderer(this, 18, 0);
        this.spiderLeg7.addBox(-15.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg7.setRotationPoint(-4.0F, rotationPointYIn, -1.0F);
        this.spiderLeg8 = new ModelRenderer(this, 18, 0);
        this.spiderLeg8.addBox(-1.0F, -1.0F, -1.0F, 16, 2, 2, scaleFactor);
        this.spiderLeg8.setRotationPoint(4.0F, rotationPointYIn, -1.0F);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.spiderHead.render(scale);
        this.spiderNeck.render(scale);
        this.spiderBody.render(scale);
        this.spiderLeg1.render(scale);
        this.spiderLeg2.render(scale);
        this.spiderLeg3.render(scale);
        this.spiderLeg4.render(scale);
        this.spiderLeg5.render(scale);
        this.spiderLeg6.render(scale);
        this.spiderLeg7.render(scale);
        this.spiderLeg8.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        this.spiderHead.rotateAngleY = netHeadYaw / (180.0F / (float)Math.PI);
        this.spiderHead.rotateAngleX = headPitch / (180.0F / (float)Math.PI);
        float rotateAngleZ = (float)(Math.PI / 4);
        this.spiderLeg1.rotateAngleZ = -rotateAngleZ;
        this.spiderLeg2.rotateAngleZ = rotateAngleZ;
        this.spiderLeg3.rotateAngleZ = -rotateAngleZ * 0.74F;
        this.spiderLeg4.rotateAngleZ = rotateAngleZ * 0.74F;
        this.spiderLeg5.rotateAngleZ = -rotateAngleZ * 0.74F;
        this.spiderLeg6.rotateAngleZ = rotateAngleZ * 0.74F;
        this.spiderLeg7.rotateAngleZ = -rotateAngleZ;
        this.spiderLeg8.rotateAngleZ = rotateAngleZ;
        float legYawOffset = -0.0F;
        float legYawSpread = (float)(Math.PI / 8);
        this.spiderLeg1.rotateAngleY = legYawSpread * 2.0F + legYawOffset;
        this.spiderLeg2.rotateAngleY = -legYawSpread * 2.0F - legYawOffset;
        this.spiderLeg3.rotateAngleY = legYawSpread * 1.0F + legYawOffset;
        this.spiderLeg4.rotateAngleY = -legYawSpread * 1.0F - legYawOffset;
        this.spiderLeg5.rotateAngleY = -legYawSpread * 1.0F + legYawOffset;
        this.spiderLeg6.rotateAngleY = legYawSpread * 1.0F - legYawOffset;
        this.spiderLeg7.rotateAngleY = -legYawSpread * 2.0F + legYawOffset;
        this.spiderLeg8.rotateAngleY = legYawSpread * 2.0F - legYawOffset;
        float backLegsYawSwing = -(MathHelper.cos(limbSwing * 0.6662F * 2.0F + 0.0F) * 0.4F) * limbSwingAmount;
        float backMiddleLegsYawSwing = -(MathHelper.cos(limbSwing * 0.6662F * 2.0F + (float) Math.PI) * 0.4F) * limbSwingAmount;
        float frontMiddleLegsYawSwing = -(MathHelper.cos(limbSwing * 0.6662F * 2.0F + (float)(Math.PI / 2)) * 0.4F) * limbSwingAmount;
        float frontLegsYawSwing = -(MathHelper.cos(limbSwing * 0.6662F * 2.0F + (float)(Math.PI * 3.0 / 2.0)) * 0.4F) * limbSwingAmount;
        float backLegsLift = Math.abs(MathHelper.sin(limbSwing * 0.6662F + 0.0F) * 0.4F) * limbSwingAmount;
        float backMiddleLegsLift = Math.abs(MathHelper.sin(limbSwing * 0.6662F + (float) Math.PI) * 0.4F) * limbSwingAmount;
        float frontMiddleLegsLift = Math.abs(MathHelper.sin(limbSwing * 0.6662F + (float)(Math.PI / 2)) * 0.4F) * limbSwingAmount;
        float frontLegsLift = Math.abs(MathHelper.sin(limbSwing * 0.6662F + (float)(Math.PI * 3.0 / 2.0)) * 0.4F) * limbSwingAmount;
        this.spiderLeg1.rotateAngleY += backLegsYawSwing;
        this.spiderLeg2.rotateAngleY += -backLegsYawSwing;
        this.spiderLeg3.rotateAngleY += backMiddleLegsYawSwing;
        this.spiderLeg4.rotateAngleY += -backMiddleLegsYawSwing;
        this.spiderLeg5.rotateAngleY += frontMiddleLegsYawSwing;
        this.spiderLeg6.rotateAngleY += -frontMiddleLegsYawSwing;
        this.spiderLeg7.rotateAngleY += frontLegsYawSwing;
        this.spiderLeg8.rotateAngleY += -frontLegsYawSwing;
        this.spiderLeg1.rotateAngleZ += backLegsLift;
        this.spiderLeg2.rotateAngleZ += -backLegsLift;
        this.spiderLeg3.rotateAngleZ += backMiddleLegsLift;
        this.spiderLeg4.rotateAngleZ += -backMiddleLegsLift;
        this.spiderLeg5.rotateAngleZ += frontMiddleLegsLift;
        this.spiderLeg6.rotateAngleZ += -frontMiddleLegsLift;
        this.spiderLeg7.rotateAngleZ += frontLegsLift;
        this.spiderLeg8.rotateAngleZ += -frontLegsLift;
    }
}
