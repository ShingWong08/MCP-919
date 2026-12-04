package net.minecraft.client.model;

import java.util.Random;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

public class ModelGhast extends ModelBase
{
    ModelRenderer body;
    ModelRenderer[] tentacles = new ModelRenderer[9];

    public ModelGhast()
    {
        int bodyOffsetY = -16;
        this.body = new ModelRenderer(this, 0, 0);
        this.body.addBox(-8.0F, -8.0F, -8.0F, 16, 16, 16);
        this.body.rotationPointY += 24 + bodyOffsetY;
        Random random = new Random(1660L);

        for (int index = 0; index < this.tentacles.length; index++)
        {
            this.tentacles[index] = new ModelRenderer(this, 0, 0);
            float rotationPointX = ((index % 3 - index / 3 % 2 * 0.5F + 0.25F) / 2.0F * 2.0F - 1.0F) * 5.0F;
            float rotationPointZ = (index / 3 / 2.0F * 2.0F - 1.0F) * 5.0F;
            int height = random.nextInt(7) + 8;
            this.tentacles[index].addBox(-1.0F, 0.0F, -1.0F, 2, height, 2);
            this.tentacles[index].rotationPointX = rotationPointX;
            this.tentacles[index].rotationPointZ = rotationPointZ;
            this.tentacles[index].rotationPointY = 31 + bodyOffsetY;
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        for (int index = 0; index < this.tentacles.length; index++)
        {
            this.tentacles[index].rotateAngleX = 0.2F * MathHelper.sin(ageInTicks * 0.3F + index) + 0.4F;
        }
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.6F, 0.0F);
        this.body.render(scale);

        for (ModelRenderer modelRenderer : this.tentacles)
        {
            modelRenderer.render(scale);
        }

        GlStateManager.popMatrix();
    }
}
