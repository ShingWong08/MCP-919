package net.minecraft.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMagmaCube;

public class ModelMagmaCube extends ModelBase
{
    ModelRenderer[] segments = new ModelRenderer[8];
    ModelRenderer core;

    public ModelMagmaCube()
    {
        for (int index = 0; index < this.segments.length; index++)
        {
            int texOffX = 0;
            int texOffY = index;

            if (index == 2)
            {
                texOffX = 24;
                texOffY = 10;
            }
            else if (index == 3)
            {
                texOffX = 24;
                texOffY = 19;
            }

            this.segments[index] = new ModelRenderer(this, texOffX, texOffY);
            this.segments[index].addBox(-4.0F, 16 + index, -4.0F, 8, 1, 8);
        }

        this.core = new ModelRenderer(this, 0, 16);
        this.core.addBox(-2.0F, 18.0F, -2.0F, 4, 4, 4);
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTickTime)
    {
        EntityMagmaCube entityMagmaCube = (EntityMagmaCube)entitylivingbaseIn;
        float squishAmount = entityMagmaCube.prevSquishFactor + (entityMagmaCube.squishFactor - entityMagmaCube.prevSquishFactor) * partialTickTime;

        if (squishAmount < 0.0F)
        {
            squishAmount = 0.0F;
        }

        for (int index = 0; index < this.segments.length; index++)
        {
            this.segments[index].rotationPointY = -(4 - index) * squishAmount * 1.7F;
        }
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.core.render(scale);

        for (int index = 0; index < this.segments.length; index++)
        {
            this.segments[index].render(scale);
        }
    }
}
