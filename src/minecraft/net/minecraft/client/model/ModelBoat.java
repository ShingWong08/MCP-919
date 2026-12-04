package net.minecraft.client.model;

import net.minecraft.entity.Entity;

public class ModelBoat extends ModelBase
{
    public ModelRenderer[] boatSides = new ModelRenderer[5];

    public ModelBoat()
    {
        this.boatSides[0] = new ModelRenderer(this, 0, 8);
        this.boatSides[1] = new ModelRenderer(this, 0, 0);
        this.boatSides[2] = new ModelRenderer(this, 0, 0);
        this.boatSides[3] = new ModelRenderer(this, 0, 0);
        this.boatSides[4] = new ModelRenderer(this, 0, 0);
        int width = 24;
        int height = 6;
        int boatLength = 20;
        int rotationPointYIn = 4;
        this.boatSides[0].addBox(-width / 2, -boatLength / 2 + 2, -3.0F, width, boatLength - 4, 4, 0.0F);
        this.boatSides[0].setRotationPoint(0.0F, rotationPointYIn, 0.0F);
        this.boatSides[1].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.boatSides[1].setRotationPoint(-width / 2 + 1, rotationPointYIn, 0.0F);
        this.boatSides[2].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.boatSides[2].setRotationPoint(width / 2 - 1, rotationPointYIn, 0.0F);
        this.boatSides[3].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.boatSides[3].setRotationPoint(0.0F, rotationPointYIn, -boatLength / 2 + 1);
        this.boatSides[4].addBox(-width / 2 + 2, -height - 1, -1.0F, width - 4, height, 2, 0.0F);
        this.boatSides[4].setRotationPoint(0.0F, rotationPointYIn, boatLength / 2 - 1);
        this.boatSides[0].rotateAngleX = (float)(Math.PI / 2);
        this.boatSides[1].rotateAngleY = (float)(Math.PI * 3.0 / 2.0);
        this.boatSides[2].rotateAngleY = (float)(Math.PI / 2);
        this.boatSides[3].rotateAngleY = (float) Math.PI;
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        for (int index = 0; index < 5; index++)
        {
            this.boatSides[index].render(scale);
        }
    }
}
