package net.minecraft.client.renderer.tileentity;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBanner;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.LayeredColorMaskTexture;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class TileEntityBannerRenderer extends TileEntitySpecialRenderer<TileEntityBanner>
{
    private static final Map<String, TileEntityBannerRenderer.TimedBannerTexture> DESIGNS = Maps.newHashMap();
    private static final ResourceLocation BANNERTEXTURES = new ResourceLocation("textures/entity/banner_base.png");
    private ModelBanner bannerModel = new ModelBanner();

    public void renderTileEntityAt(TileEntityBanner te, double x, double y, double z, float partialTicks, int destroyStage)
    {
        boolean hasWorld = te.getWorld() != null;
        boolean isStanding = !hasWorld || te.getBlockType() == Blocks.standing_banner;
        int blockMeta = hasWorld ? te.getBlockMetadata() : 0;
        long worldTime = hasWorld ? te.getWorld().getTotalWorldTime() : 0L;
        GlStateManager.pushMatrix();
        float bannerScale = 0.6666667F;

        if (isStanding)
        {
            GlStateManager.translate((float)x + 0.5F, (float)y + 0.75F * bannerScale, (float)z + 0.5F);
            float standingRotation = blockMeta * 360 / 16.0F;
            GlStateManager.rotate(-standingRotation, 0.0F, 1.0F, 0.0F);
            this.bannerModel.bannerStand.showModel = true;
        }
        else
        {
            int wallFacing = blockMeta;
            float wallRotation = 0.0F;

            if (wallFacing == 2)
            {
                wallRotation = 180.0F;
            }

            if (wallFacing == 4)
            {
                wallRotation = 90.0F;
            }

            if (wallFacing == 5)
            {
                wallRotation = -90.0F;
            }

            GlStateManager.translate((float)x + 0.5F, (float)y - 0.25F * bannerScale, (float)z + 0.5F);
            GlStateManager.rotate(-wallRotation, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(0.0F, -0.3125F, -0.4375F);
            this.bannerModel.bannerStand.showModel = false;
        }

        BlockPos pos = te.getPos();
        float swayTime = pos.getX() * 7 + pos.getY() * 9 + pos.getZ() * 13 + (float)worldTime + partialTicks;
        this.bannerModel.bannerSlate.rotateAngleX = (-0.0125F + 0.01F * MathHelper.cos(swayTime * (float) Math.PI * 0.02F)) * (float) Math.PI;
        GlStateManager.enableRescaleNormal();
        ResourceLocation bannerResourceLocation = this.getBannerResourceLocation(te);

        if (bannerResourceLocation != null)
        {
            this.bindTexture(bannerResourceLocation);
            GlStateManager.pushMatrix();
            GlStateManager.scale(bannerScale, -bannerScale, -bannerScale);
            this.bannerModel.renderBanner();
            GlStateManager.popMatrix();
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private ResourceLocation getBannerResourceLocation(TileEntityBanner bannerObj)
    {
        String patternResourceLocation = bannerObj.getPatternResourceLocation();

        if (patternResourceLocation.isEmpty())
        {
            return null;
        }

        TileEntityBannerRenderer.TimedBannerTexture tileentitybannerrenderer$timedbannertexture = DESIGNS.get(patternResourceLocation);

        if (tileentitybannerrenderer$timedbannertexture == null)
        {
            if (DESIGNS.size() >= 256)
            {
                long currentTime = System.currentTimeMillis();
                Iterator<String> iterator = DESIGNS.keySet().iterator();

                while (iterator.hasNext())
                {
                    String string = iterator.next();
                    TileEntityBannerRenderer.TimedBannerTexture tileentitybannerrenderer$timedbannertexture1 = DESIGNS.get(string);

                    if (currentTime - tileentitybannerrenderer$timedbannertexture1.systemTime > 60000L)
                    {
                        Minecraft.getMinecraft().getTextureManager().deleteTexture(tileentitybannerrenderer$timedbannertexture1.bannerTexture);
                        iterator.remove();
                    }
                }

                if (DESIGNS.size() >= 256)
                {
                    return null;
                }
            }

            List<TileEntityBanner.EnumBannerPattern> patternList = bannerObj.getPatternList();
            List<EnumDyeColor> colorList = bannerObj.getColorList();
            List<String> patternTexturePaths = Lists.newArrayList();

            for (TileEntityBanner.EnumBannerPattern tileentitybanner$enumbannerpattern : patternList)
            {
                patternTexturePaths.add("textures/entity/banner/" + tileentitybanner$enumbannerpattern.getPatternName() + ".png");
            }

            tileentitybannerrenderer$timedbannertexture = new TileEntityBannerRenderer.TimedBannerTexture();
            tileentitybannerrenderer$timedbannertexture.bannerTexture = new ResourceLocation(patternResourceLocation);
            Minecraft.getMinecraft()
            .getTextureManager()
            .loadTexture(tileentitybannerrenderer$timedbannertexture.bannerTexture, new LayeredColorMaskTexture(BANNERTEXTURES, patternTexturePaths, colorList));
            DESIGNS.put(patternResourceLocation, tileentitybannerrenderer$timedbannertexture);
        }

        tileentitybannerrenderer$timedbannertexture.systemTime = System.currentTimeMillis();
        return tileentitybannerrenderer$timedbannertexture.bannerTexture;
    }

    static class TimedBannerTexture
    {
        public long systemTime;
        public ResourceLocation bannerTexture;

        private TimedBannerTexture()
        {
        }
    }
}
