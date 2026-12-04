package net.minecraft.client.renderer.entity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelMinecart;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

public class RenderMinecart<T extends EntityMinecart> extends Render<T>
{
    private static final ResourceLocation minecartTextures = new ResourceLocation("textures/entity/minecart.png");
    protected ModelBase modelMinecart = new ModelMinecart();

    public RenderMinecart(RenderManager renderManagerIn)
    {
        super(renderManagerIn);
        this.shadowSize = 0.5F;
    }

    public void doRender(T entity, double x, double y, double z, float entityYaw, float partialTicks)
    {
        GlStateManager.pushMatrix();
        this.bindEntityTexture(entity);
        long idHash = entity.getEntityId() * 493286711L;
        idHash = idHash * idHash * 4392167121L + idHash * 98761L;
        float jitterX = (((float)(idHash >> 16 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
        float jitterY = (((float)(idHash >> 20 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
        float jitterZ = (((float)(idHash >> 24 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
        GlStateManager.translate(jitterX, jitterY, jitterZ);
        double interpolatedX = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
        double interpolatedY = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks;
        double interpolatedZ = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;
        double railOffset = 0.3F;
        Vec3 vec3 = entity.getPos(interpolatedX, interpolatedY, interpolatedZ);
        float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks;

        if (vec3 != null)
        {
            Vec3 vec31 = entity.getPosOffset(interpolatedX, interpolatedY, interpolatedZ, railOffset);
            Vec3 vec32 = entity.getPosOffset(interpolatedX, interpolatedY, interpolatedZ, -railOffset);

            if (vec31 == null)
            {
                vec31 = vec3;
            }

            if (vec32 == null)
            {
                vec32 = vec3;
            }

            x += vec3.xCoord - interpolatedX;
            y += (vec31.yCoord + vec32.yCoord) / 2.0 - interpolatedY;
            z += vec3.zCoord - interpolatedZ;
            Vec3 vec33 = vec32.addVector(-vec31.xCoord, -vec31.yCoord, -vec31.zCoord);

            if (vec33.lengthVector() != 0.0)
            {
                vec33 = vec33.normalize();
                entityYaw = (float)(Math.atan2(vec33.zCoord, vec33.xCoord) * 180.0 / Math.PI);
                pitch = (float)(Math.atan(vec33.yCoord) * 73.0);
            }
        }

        GlStateManager.translate((float)x, (float)y + 0.375F, (float)z);
        GlStateManager.rotate(180.0F - entityYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-pitch, 0.0F, 0.0F, 1.0F);
        float rollingAmplitude = entity.getRollingAmplitude() - partialTicks;
        float damage = entity.getDamage() - partialTicks;

        if (damage < 0.0F)
        {
            damage = 0.0F;
        }

        if (rollingAmplitude > 0.0F)
        {
            GlStateManager.rotate(MathHelper.sin(rollingAmplitude) * rollingAmplitude * damage / 10.0F * entity.getRollingDirection(), 1.0F, 0.0F, 0.0F);
        }

        int displayTileOffset = entity.getDisplayTileOffset();
        IBlockState displayTile = entity.getDisplayTile();

        if (displayTile.getBlock().getRenderType() != -1)
        {
            GlStateManager.pushMatrix();
            this.bindTexture(TextureMap.locationBlocksTexture);
            float blockScale = 0.75F;
            GlStateManager.scale(blockScale, blockScale, blockScale);
            GlStateManager.translate(-0.5F, (displayTileOffset - 8) / 16.0F, 0.5F);
            this.renderCartContents(entity, partialTicks, displayTile);
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            this.bindEntityTexture(entity);
        }

        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        this.modelMinecart.render(entity, 0.0F, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    protected ResourceLocation getEntityTexture(T entity)
    {
        return minecartTextures;
    }

    /**
     * Renders the block shown inside the minecart (its display tile) at the cart's current brightness.
     */
    protected void renderCartContents(T minecart, float partialTicks, IBlockState state)
    {
        GlStateManager.pushMatrix();
        Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlockBrightness(state, minecart.getBrightness(partialTicks));
        GlStateManager.popMatrix();
    }
}
