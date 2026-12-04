package net.minecraft.client.model;

import net.minecraft.entity.Entity;

public class ModelMinecart extends ModelBase
{
    public ModelRenderer[] sideModels = new ModelRenderer[7];

    public ModelMinecart()
    {
        this.sideModels[0] = new ModelRenderer(this, 0, 10);
        this.sideModels[1] = new ModelRenderer(this, 0, 0);
        this.sideModels[2] = new ModelRenderer(this, 0, 0);
        this.sideModels[3] = new ModelRenderer(this, 0, 0);
        this.sideModels[4] = new ModelRenderer(this, 0, 0);
        this.sideModels[5] = new ModelRenderer(this, 44, 10);
        int width = 20;
        int height = 8;
        int length = 16;
        int rotationPointYIn = 4;
        this.sideModels[0].addBox(-width / 2, -length / 2, -1.0F, width, length, 2, 0.0F);
        this.sideModels[0].setRotationPoint(0.0F, rotationPointYIn, 0.0F);
        this.sideModels[5].addBox(-width / 2 + 1, -length / 2 + 1, -1.0F, width - 2, length - 2, 1, 0.0F);
        this.sideModels[5].setRotationPoint(0.0F, rotationPointYIn, 0.0F);
        this.sideModels[1].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.sideModels[1].setRotationPoint(-width / 2 + 1, rotationPointYIn, 0.0F);
        this.sideModels[2].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.sideModels[2].setRotationPoint(width / 2 - 1, rotationPointYIn, 0.0F);
        this.sideModels[3].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.sideModels[3].setRotationPoint(0.0F, rotationPointYIn, -length / 2 + 1);
        this.sideModels[4].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.sideModels[4].setRotationPoint(0.0F, rotationPointYIn, length / 2 - 1);
        this.sideModels[0].rotateAngleX = (float)(Math.PI / 2);
        this.sideModels[1].rotateAngleY = (float)(Math.PI * 3.0 / 2.0);
        this.sideModels[2].rotateAngleY = (float)(Math.PI / 2);
        this.sideModels[3].rotateAngleY = (float) Math.PI;
        this.sideModels[5].rotateAngleX = (float)(-Math.PI / 2);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.sideModels[5].rotationPointY = 4.0F - ageInTicks;

        for (int index = 0; index < 6; index++)
        {
            this.sideModels[index].render(scale);
        }
    }
}
