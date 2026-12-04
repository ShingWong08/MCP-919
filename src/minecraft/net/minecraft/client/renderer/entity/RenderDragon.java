package net.minecraft.client.renderer.entity;

import net.minecraft.client.model.ModelDragon;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.layers.LayerEnderDragonDeath;
import net.minecraft.client.renderer.entity.layers.LayerEnderDragonEyes;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class RenderDragon extends RenderLiving<EntityDragon>
{
    private static final ResourceLocation enderDragonCrystalBeamTextures = new ResourceLocation("textures/entity/endercrystal/endercrystal_beam.png");
    private static final ResourceLocation enderDragonExplodingTextures = new ResourceLocation("textures/entity/enderdragon/dragon_exploding.png");
    private static final ResourceLocation enderDragonTextures = new ResourceLocation("textures/entity/enderdragon/dragon.png");
    protected ModelDragon modelDragon = (ModelDragon)this.mainModel;

    public RenderDragon(RenderManager renderManagerIn)
    {
        super(renderManagerIn, new ModelDragon(0.0F), 0.5F);
        this.addLayer(new LayerEnderDragonEyes(this));
        this.addLayer(new LayerEnderDragonDeath());
    }

    protected void rotateCorpse(EntityDragon bat, float ageInTicks, float rotationYaw, float partialTicks)
    {
        float movementYaw = (float)bat.getMovementOffsets(7, partialTicks)[0];
        float heightDelta = (float)(bat.getMovementOffsets(5, partialTicks)[1] - bat.getMovementOffsets(10, partialTicks)[1]);
        GlStateManager.rotate(-movementYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(heightDelta * 10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(0.0F, 0.0F, 1.0F);

        if (bat.deathTime > 0)
        {
            float deathProgress = (bat.deathTime + partialTicks - 1.0F) / 20.0F * 1.6F;
            deathProgress = MathHelper.sqrt_float(deathProgress);

            if (deathProgress > 1.0F)
            {
                deathProgress = 1.0F;
            }

            GlStateManager.rotate(deathProgress * this.getDeathMaxRotation(bat), 0.0F, 0.0F, 1.0F);
        }
    }

    protected void renderModel(
        EntityDragon entitylivingbaseIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor
    )
    {
        if (entitylivingbaseIn.deathTicks > 0)
        {
            float ref = entitylivingbaseIn.deathTicks / 200.0F;
            GlStateManager.depthFunc(515);
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(516, ref);
            this.bindTexture(enderDragonExplodingTextures);
            this.mainModel.render(entitylivingbaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor);
            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.depthFunc(514);
        }

        this.bindEntityTexture(entitylivingbaseIn);
        this.mainModel.render(entitylivingbaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor);

        if (entitylivingbaseIn.hurtTime > 0)
        {
            GlStateManager.depthFunc(514);
            GlStateManager.disableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(770, 771);
            GlStateManager.color(1.0F, 0.0F, 0.0F, 0.5F);
            this.mainModel.render(entitylivingbaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor);
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GlStateManager.depthFunc(515);
        }
    }

    public void doRender(EntityDragon entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        BossStatus.setBossStatus(entity, false);
        super.doRender(entity, x, y, z, entityYaw, partialTicks);

        if (entity.healingEnderCrystal != null)
        {
            this.drawRechargeRay(entity, x, y, z, partialTicks);
        }
    }

    protected void drawRechargeRay(EntityDragon dragon, double renderX, double renderY, double renderZ, float partialTicks)
    {
        float crystalRotation = dragon.healingEnderCrystal.innerRotation + partialTicks;
        float crystalBobOffset = MathHelper.sin(crystalRotation * 0.2F) / 2.0F + 0.5F;
        crystalBobOffset = (crystalBobOffset * crystalBobOffset + crystalBobOffset) * 0.2F;
        float deltaX = (float)(
                       dragon.healingEnderCrystal.posX - dragon.posX - (dragon.prevPosX - dragon.posX) * (1.0F - partialTicks)
                   );
        float deltaY = (float)(
                       crystalBobOffset
                       + dragon.healingEnderCrystal.posY
                       - 1.0
                       - dragon.posY
                       - (dragon.prevPosY - dragon.posY) * (1.0F - partialTicks)
                   );
        float deltaZ = (float)(
                       dragon.healingEnderCrystal.posZ - dragon.posZ - (dragon.prevPosZ - dragon.posZ) * (1.0F - partialTicks)
                   );
        float horizontalDistance = MathHelper.sqrt_float(deltaX * deltaX + deltaZ * deltaZ);
        float z = MathHelper.sqrt_float(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)renderX, (float)renderY + 2.0F, (float)renderZ);
        GlStateManager.rotate((float)(-Math.atan2(deltaZ, deltaX)) * 180.0F / (float) Math.PI - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate((float)(-Math.atan2(horizontalDistance, deltaY)) * 180.0F / (float) Math.PI - 90.0F, 1.0F, 0.0F, 0.0F);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableCull();
        this.bindTexture(enderDragonCrystalBeamTextures);
        GlStateManager.shadeModel(7425);
        float crystalEndV = 0.0F - (dragon.ticksExisted + partialTicks) * 0.01F;
        float dragonEndV = MathHelper.sqrt_float(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ) / 32.0F - (dragon.ticksExisted + partialTicks) * 0.01F;
        worldRenderer.begin(5, DefaultVertexFormats.POSITION_TEX_COLOR);
        int segmentCount = 8;

        for (int index = 0; index <= 8; index++)
        {
            float x = MathHelper.sin(index % 8 * (float) Math.PI * 2.0F / 8.0F) * 0.75F;
            float y = MathHelper.cos(index % 8 * (float) Math.PI * 2.0F / 8.0F) * 0.75F;
            float textureU = index % 8 * 1.0F / 8.0F;
            worldRenderer.pos(x * 0.2F, y * 0.2F, 0.0).tex(textureU, dragonEndV).color(0, 0, 0, 255).endVertex();
            worldRenderer.pos(x, y, z).tex(textureU, crystalEndV).color(255, 255, 255, 255).endVertex();
        }

        instance.draw();
        GlStateManager.enableCull();
        GlStateManager.shadeModel(7424);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    protected ResourceLocation getEntityTexture(EntityDragon entity)
    {
        return enderDragonTextures;
    }
}
