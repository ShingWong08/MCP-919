package net.minecraft.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

public class ModelGuardian extends ModelBase
{
    private ModelRenderer guardianBody;
    private ModelRenderer guardianEye;
    private ModelRenderer[] guardianSpines;
    private ModelRenderer[] guardianTail;

    public ModelGuardian()
    {
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.guardianSpines = new ModelRenderer[12];
        this.guardianBody = new ModelRenderer(this);
        this.guardianBody.setTextureOffset(0, 0).addBox(-6.0F, 10.0F, -8.0F, 12, 12, 16);
        this.guardianBody.setTextureOffset(0, 28).addBox(-8.0F, 10.0F, -6.0F, 2, 12, 12);
        this.guardianBody.setTextureOffset(0, 28).addBox(6.0F, 10.0F, -6.0F, 2, 12, 12, true);
        this.guardianBody.setTextureOffset(16, 40).addBox(-6.0F, 8.0F, -6.0F, 12, 2, 12);
        this.guardianBody.setTextureOffset(16, 40).addBox(-6.0F, 22.0F, -6.0F, 12, 2, 12);

        for (int index = 0; index < this.guardianSpines.length; index++)
        {
            this.guardianSpines[index] = new ModelRenderer(this, 0, 0);
            this.guardianSpines[index].addBox(-1.0F, -4.5F, -1.0F, 2, 9, 2);
            this.guardianBody.addChild(this.guardianSpines[index]);
        }

        this.guardianEye = new ModelRenderer(this, 8, 0);
        this.guardianEye.addBox(-1.0F, 15.0F, 0.0F, 2, 2, 1);
        this.guardianBody.addChild(this.guardianEye);
        this.guardianTail = new ModelRenderer[3];
        this.guardianTail[0] = new ModelRenderer(this, 40, 0);
        this.guardianTail[0].addBox(-2.0F, 14.0F, 7.0F, 4, 4, 8);
        this.guardianTail[1] = new ModelRenderer(this, 0, 54);
        this.guardianTail[1].addBox(0.0F, 14.0F, 0.0F, 3, 3, 7);
        this.guardianTail[2] = new ModelRenderer(this);
        this.guardianTail[2].setTextureOffset(41, 32).addBox(0.0F, 14.0F, 0.0F, 2, 2, 6);
        this.guardianTail[2].setTextureOffset(25, 19).addBox(1.0F, 10.5F, 3.0F, 1, 9, 9);
        this.guardianBody.addChild(this.guardianTail[0]);
        this.guardianTail[0].addChild(this.guardianTail[1]);
        this.guardianTail[1].addChild(this.guardianTail[2]);
    }

    /**
     * Returns a fixed model version number that the renderer compares to decide whether to rebuild the model.
     */
    public int getModelVersion()
    {
        return 54;
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale)
    {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.guardianBody.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn)
    {
        EntityGuardian entityGuardian = (EntityGuardian)entityIn;
        float partialTicks = ageInTicks - entityGuardian.ticksExisted;
        this.guardianBody.rotateAngleY = netHeadYaw / (180.0F / (float)Math.PI);
        this.guardianBody.rotateAngleX = headPitch / (180.0F / (float)Math.PI);
        float[] floats = new float[] {1.75F, 0.25F, 0.0F, 0.0F, 0.5F, 0.5F, 0.5F, 0.5F, 1.25F, 0.75F, 0.0F, 0.0F};
        float[] spineAnglesY = new float[] {0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 1.75F, 1.25F, 0.75F, 0.0F, 0.0F, 0.0F, 0.0F};
        float[] spineAnglesZ = new float[] {0.0F, 0.0F, 0.25F, 1.75F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.75F, 1.25F};
        float[] spineOffsetsX = new float[] {0.0F, 0.0F, 8.0F, -8.0F, -8.0F, 8.0F, 8.0F, -8.0F, 0.0F, 0.0F, 8.0F, -8.0F};
        float[] spineOffsetsY = new float[] {-8.0F, -8.0F, -8.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F, 8.0F, 8.0F, 8.0F, 8.0F};
        float[] spineOffsetsZ = new float[] {8.0F, -8.0F, 0.0F, 0.0F, -8.0F, -8.0F, 8.0F, 8.0F, 8.0F, -8.0F, 0.0F, 0.0F};
        float spineRetraction = (1.0F - entityGuardian.getSpikesAnimation(partialTicks)) * 0.55F;

        for (int index = 0; index < 12; index++)
        {
            this.guardianSpines[index].rotateAngleX = (float) Math.PI * floats[index];
            this.guardianSpines[index].rotateAngleY = (float) Math.PI * spineAnglesY[index];
            this.guardianSpines[index].rotateAngleZ = (float) Math.PI * spineAnglesZ[index];
            this.guardianSpines[index].rotationPointX = spineOffsetsX[index] * (1.0F + MathHelper.cos(ageInTicks * 1.5F + index) * 0.01F - spineRetraction);
            this.guardianSpines[index].rotationPointY = 16.0F + spineOffsetsY[index] * (1.0F + MathHelper.cos(ageInTicks * 1.5F + index) * 0.01F - spineRetraction);
            this.guardianSpines[index].rotationPointZ = spineOffsetsZ[index] * (1.0F + MathHelper.cos(ageInTicks * 1.5F + index) * 0.01F - spineRetraction);
        }

        this.guardianEye.rotationPointZ = -8.25F;
        Entity renderViewEntity = Minecraft.getMinecraft().getRenderViewEntity();

        if (entityGuardian.hasTargetedEntity())
        {
            renderViewEntity = entityGuardian.getTargetedEntity();
        }

        if (renderViewEntity != null)
        {
            Vec3 vec3 = renderViewEntity.getPositionEyes(0.0F);
            Vec3 vec31 = entityIn.getPositionEyes(0.0F);
            double targetHeightDelta = vec3.yCoord - vec31.yCoord;

            if (targetHeightDelta > 0.0)
            {
                this.guardianEye.rotationPointY = 0.0F;
            }
            else
            {
                this.guardianEye.rotationPointY = 1.0F;
            }

            Vec3 vec32 = entityIn.getLook(0.0F);
            vec32 = new Vec3(vec32.xCoord, 0.0, vec32.zCoord);
            Vec3 vec33 = new Vec3(vec31.xCoord - vec3.xCoord, 0.0, vec31.zCoord - vec3.zCoord)
            .normalize()
            .rotateYaw((float)(Math.PI / 2));
            double targetSideOffset = vec32.dotProduct(vec33);
            this.guardianEye.rotationPointX = MathHelper.sqrt_float((float)Math.abs(targetSideOffset)) * 2.0F * (float)Math.signum(targetSideOffset);
        }

        this.guardianEye.showModel = true;
        float tailAnimation = entityGuardian.getTailAnimation(partialTicks);
        this.guardianTail[0].rotateAngleY = MathHelper.sin(tailAnimation) * (float) Math.PI * 0.05F;
        this.guardianTail[1].rotateAngleY = MathHelper.sin(tailAnimation) * (float) Math.PI * 0.1F;
        this.guardianTail[1].rotationPointX = -1.5F;
        this.guardianTail[1].rotationPointY = 0.5F;
        this.guardianTail[1].rotationPointZ = 14.0F;
        this.guardianTail[2].rotateAngleY = MathHelper.sin(tailAnimation) * (float) Math.PI * 0.15F;
        this.guardianTail[2].rotationPointX = 0.5F;
        this.guardianTail[2].rotationPointY = 0.5F;
        this.guardianTail[2].rotationPointZ = 6.0F;
    }
}
