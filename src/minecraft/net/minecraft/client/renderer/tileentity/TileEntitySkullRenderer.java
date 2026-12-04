package net.minecraft.client.renderer.tileentity;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelHumanoidHead;
import net.minecraft.client.model.ModelSkeletonHead;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;

public class TileEntitySkullRenderer extends TileEntitySpecialRenderer<TileEntitySkull>
{
    private static final ResourceLocation SKELETON_TEXTURES = new ResourceLocation("textures/entity/skeleton/skeleton.png");
    private static final ResourceLocation WITHER_SKELETON_TEXTURES = new ResourceLocation("textures/entity/skeleton/wither_skeleton.png");
    private static final ResourceLocation ZOMBIE_TEXTURES = new ResourceLocation("textures/entity/zombie/zombie.png");
    private static final ResourceLocation CREEPER_TEXTURES = new ResourceLocation("textures/entity/creeper/creeper.png");
    public static TileEntitySkullRenderer instance;
    private final ModelSkeletonHead skeletonHead = new ModelSkeletonHead(0, 0, 64, 32);
    private final ModelSkeletonHead humanoidHead = new ModelHumanoidHead();

    public void renderTileEntityAt(TileEntitySkull te, double x, double y, double z, float partialTicks, int destroyStage)
    {
        EnumFacing front = EnumFacing.getFront(te.getBlockMetadata() & 7);
        this.renderSkull(
            (float)x,
            (float)y,
            (float)z,
            front,
            te.getSkullRotation() * 360 / 16.0F,
            te.getSkullType(),
            te.getPlayerProfile(),
            destroyStage
        );
    }

    @Override
    public void setRendererDispatcher(TileEntityRendererDispatcher rendererDispatcherIn)
    {
        super.setRendererDispatcher(rendererDispatcherIn);
        instance = this;
    }

    public void renderSkull(
        float skullX,
        float y,
        float skullZ,
        EnumFacing facing,
        float netHeadYaw,
        int skullType,
        GameProfile gameProfile,
        int destroyStage
    )
    {
        ModelBase skeletonHead = this.skeletonHead;

        if (destroyStage >= 0)
        {
            this.bindTexture(DESTROY_STAGES[destroyStage]);
            GlStateManager.matrixMode(5890);
            GlStateManager.pushMatrix();
            GlStateManager.scale(4.0F, 2.0F, 1.0F);
            GlStateManager.translate(0.0625F, 0.0625F, 0.0625F);
            GlStateManager.matrixMode(5888);
        }
        else
        {
            switch (skullType)
            {
                case 0:
                default:
                    this.bindTexture(SKELETON_TEXTURES);
                    break;

                case 1:
                    this.bindTexture(WITHER_SKELETON_TEXTURES);
                    break;

                case 2:
                    this.bindTexture(ZOMBIE_TEXTURES);
                    skeletonHead = this.humanoidHead;
                    break;

                case 3:
                    skeletonHead = this.humanoidHead;
                    ResourceLocation defaultSkinLegacy = DefaultPlayerSkin.getDefaultSkinLegacy();

                    if (gameProfile != null)
                    {
                        Minecraft minecraft = Minecraft.getMinecraft();
                        MinecraftProfileTexture skin = minecraft.getSkinManager().loadSkinFromCache(gameProfile).skin();

                        if (skin != null)
                        {
                            defaultSkinLegacy = minecraft.getSkinManager().loadSkin(skin, Type.SKIN);
                        }
                        else
                        {
                            UUID uuid = EntityPlayer.getUUID(gameProfile);
                            defaultSkinLegacy = DefaultPlayerSkin.getDefaultSkin(uuid);
                        }
                    }

                    this.bindTexture(defaultSkinLegacy);
                    break;

                case 4:
                    this.bindTexture(CREEPER_TEXTURES);
            }
        }

        GlStateManager.pushMatrix();
        GlStateManager.disableCull();

        if (facing != EnumFacing.UP)
        {
            switch (facing)
            {
                case NORTH:
                    GlStateManager.translate(skullX + 0.5F, y + 0.25F, skullZ + 0.74F);
                    break;

                case SOUTH:
                    GlStateManager.translate(skullX + 0.5F, y + 0.25F, skullZ + 0.26F);
                    netHeadYaw = 180.0F;
                    break;

                case WEST:
                    GlStateManager.translate(skullX + 0.74F, y + 0.25F, skullZ + 0.5F);
                    netHeadYaw = 270.0F;
                    break;

                case EAST:
                default:
                    GlStateManager.translate(skullX + 0.26F, y + 0.25F, skullZ + 0.5F);
                    netHeadYaw = 90.0F;
            }
        }
        else
        {
            GlStateManager.translate(skullX + 0.5F, y, skullZ + 0.5F);
        }

        float scale = 0.0625F;
        GlStateManager.enableRescaleNormal();
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        GlStateManager.enableAlpha();
        skeletonHead.render(null, 0.0F, 0.0F, 0.0F, netHeadYaw, 0.0F, scale);
        GlStateManager.popMatrix();

        if (destroyStage >= 0)
        {
            GlStateManager.matrixMode(5890);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5888);
        }
    }
}
