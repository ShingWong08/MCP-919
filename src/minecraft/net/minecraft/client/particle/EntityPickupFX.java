package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

public class EntityPickupFX extends EntityFX
{
    private Entity item;
    private Entity target;
    private int age;
    private int maxAge;
    private float yOffset;
    private RenderManager renderManager = Minecraft.getMinecraft().getRenderManager();

    public EntityPickupFX(World worldIn, Entity entity, Entity targetEntity, float yOffset)
    {
        super(
            worldIn,
            entity.posX,
            entity.posY,
            entity.posZ,
            entity.motionX,
            entity.motionY,
            entity.motionZ
        );
        this.item = entity;
        this.target = targetEntity;
        this.maxAge = 3;
        this.yOffset = yOffset;
    }

    @Override
    public void renderParticle(
        WorldRenderer worldRendererIn,
        Entity entityIn,
        float partialTicks,
        float rotationX,
        float rotationZ,
        float rotationYZ,
        float rotationXY,
        float rotationXZ
    )
    {
        float ageProgress = (this.age + partialTicks) / this.maxAge;
        ageProgress *= ageProgress;
        double posX = this.item.posX;
        double posY = this.item.posY;
        double posZ = this.item.posZ;
        double targetX = this.target.lastTickPosX + (this.target.posX - this.target.lastTickPosX) * partialTicks;
        double targetY = this.target.lastTickPosY
                    + (this.target.posY - this.target.lastTickPosY) * partialTicks
                    + this.yOffset;
        double targetZ = this.target.lastTickPosZ + (this.target.posZ - this.target.lastTickPosZ) * partialTicks;
        double renderX = posX + (targetX - posX) * ageProgress;
        double renderY = posY + (targetY - posY) * ageProgress;
        double renderZ = posZ + (targetZ - posZ) * ageProgress;
        int brightness = this.getBrightnessForRender(partialTicks);
        int blockLight = brightness % 65536;
        int skyLight = brightness / 65536;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, blockLight / 1.0F, skyLight / 1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        renderX -= interpPosX;
        renderY -= interpPosY;
        renderZ -= interpPosZ;
        this.renderManager.renderEntityWithPosYaw(this.item, (float)renderX, (float)renderY, (float)renderZ, this.item.rotationYaw, partialTicks);
    }

    @Override
    public void onUpdate()
    {
        this.age++;

        if (this.age == this.maxAge)
        {
            this.setDead();
        }
    }

    @Override
    public int getFXLayer()
    {
        return 3;
    }
}
