package net.minecraft.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

public class ModelWitch extends ModelVillager
{
    public boolean holdingItem;
    private ModelRenderer mole = new ModelRenderer(this).setTextureSize(64, 128);
    private ModelRenderer witchHat;

    public ModelWitch(float scale)
    {
        super(scale, 0.0F, 64, 128);
        this.mole.setRotationPoint(0.0F, -2.0F, 0.0F);
        this.mole.setTextureOffset(0, 0).addBox(0.0F, 3.0F, -6.75F, 1, 1, 1, -0.25F);
        this.villagerNose.addChild(this.mole);
        this.witchHat = new ModelRenderer(this).setTextureSize(64, 128);
        this.witchHat.setRotationPoint(-5.0F, -10.03125F, -5.0F);
        this.witchHat.setTextureOffset(0, 64).addBox(0.0F, 0.0F, 0.0F, 10, 2, 10);
        this.villagerHead.addChild(this.witchHat);
        ModelRenderer modelRenderer = new ModelRenderer(this).setTextureSize(64, 128);
        modelRenderer.setRotationPoint(1.75F, -4.0F, 2.0F);
        modelRenderer.setTextureOffset(0, 76).addBox(0.0F, 0.0F, 0.0F, 7, 4, 7);
        modelRenderer.rotateAngleX = -0.05235988F;
        modelRenderer.rotateAngleZ = 0.02617994F;
        this.witchHat.addChild(modelRenderer);
        ModelRenderer hatUpperSection = new ModelRenderer(this).setTextureSize(64, 128);
        hatUpperSection.setRotationPoint(1.75F, -4.0F, 2.0F);
        hatUpperSection.setTextureOffset(0, 87).addBox(0.0F, 0.0F, 0.0F, 4, 4, 4);
        hatUpperSection.rotateAngleX = -0.10471976F;
        hatUpperSection.rotateAngleZ = 0.05235988F;
        modelRenderer.addChild(hatUpperSection);
        ModelRenderer hatTip = new ModelRenderer(this).setTextureSize(64, 128);
        hatTip.setRotationPoint(1.75F, -2.0F, 2.0F);
        hatTip.setTextureOffset(0, 95).addBox(0.0F, 0.0F, 0.0F, 1, 2, 1, 0.25F);
        hatTip.rotateAngleX = (float)(-Math.PI / 15);
        hatTip.rotateAngleZ = 0.10471976F;
        hatUpperSection.addChild(hatTip);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor, entityIn);
        this.villagerNose.offsetX = this.villagerNose.offsetY = this.villagerNose.offsetZ = 0.0F;
        float noseWiggleSpeed = 0.01F * (entityIn.getEntityId() % 10);
        this.villagerNose.rotateAngleX = MathHelper.sin(entityIn.ticksExisted * noseWiggleSpeed) * 4.5F * (float) Math.PI / 180.0F;
        this.villagerNose.rotateAngleY = 0.0F;
        this.villagerNose.rotateAngleZ = MathHelper.cos(entityIn.ticksExisted * noseWiggleSpeed) * 2.5F * (float) Math.PI / 180.0F;

        if (this.holdingItem)
        {
            this.villagerNose.rotateAngleX = -0.9F;
            this.villagerNose.offsetZ = -0.09375F;
            this.villagerNose.offsetY = 0.1875F;
        }
    }
}
