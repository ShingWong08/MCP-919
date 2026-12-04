package net.minecraft.client.renderer;

import java.nio.FloatBuffer;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

public class ActiveRenderInfo
{
    /** Reused every frame, so reading the camera position allocates nothing. */
    private static final int[] VIEWPORT = new int[4];
    private static final FloatBuffer MATRIX_BUFFER = GLAllocation.createDirectFloatBuffer(16);
    private static final Matrix4f MODELVIEW = new Matrix4f();
    private static final Matrix4f MODELVIEW_PROJECTION = new Matrix4f();
    private static final Vector3f OBJECTCOORDS = new Vector3f();
    private static Vec3 position = new Vec3(0.0, 0.0, 0.0);
    private static float rotationX;
    private static float rotationXZ;
    private static float rotationZ;
    private static float rotationYZ;
    private static float rotationXY;

    public static void updateRenderInfo(EntityPlayer entityplayerIn, boolean isThirdPersonFront)
    {
        GlStateManager.getFloat(2982, MATRIX_BUFFER);
        MODELVIEW.set(MATRIX_BUFFER);
        GlStateManager.getFloat(2983, MATRIX_BUFFER);
        MODELVIEW_PROJECTION.set(MATRIX_BUFFER).mul(MODELVIEW);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, VIEWPORT);
        float viewportCenterX = (VIEWPORT[0] + VIEWPORT[2]) / 2;
        float viewportCenterY = (VIEWPORT[1] + VIEWPORT[3]) / 2;
        MODELVIEW_PROJECTION.unproject(viewportCenterX, viewportCenterY, 0.0F, VIEWPORT, OBJECTCOORDS);
        position = new Vec3(OBJECTCOORDS.x, OBJECTCOORDS.y, OBJECTCOORDS.z);
        int frontViewFlag = isThirdPersonFront ? 1 : 0;
        float rotationPitch = entityplayerIn.rotationPitch;
        float rotationYaw = entityplayerIn.rotationYaw;
        rotationX = MathHelper.cos(rotationYaw * (float) Math.PI / 180.0F) * (1 - frontViewFlag * 2);
        rotationZ = MathHelper.sin(rotationYaw * (float) Math.PI / 180.0F) * (1 - frontViewFlag * 2);
        rotationYZ = -rotationZ * MathHelper.sin(rotationPitch * (float) Math.PI / 180.0F) * (1 - frontViewFlag * 2);
        rotationXY = rotationX * MathHelper.sin(rotationPitch * (float) Math.PI / 180.0F) * (1 - frontViewFlag * 2);
        rotationXZ = MathHelper.cos(rotationPitch * (float) Math.PI / 180.0F);
    }

    public static Vec3 projectViewFromEntity(Entity entityIn, double partialTicks)
    {
        double entityX = entityIn.prevPosX + (entityIn.posX - entityIn.prevPosX) * partialTicks;
        double entityY = entityIn.prevPosY + (entityIn.posY - entityIn.prevPosY) * partialTicks;
        double entityZ = entityIn.prevPosZ + (entityIn.posZ - entityIn.prevPosZ) * partialTicks;
        double x = entityX + position.xCoord;
        double y = entityY + position.yCoord;
        double z = entityZ + position.zCoord;
        return new Vec3(x, y, z);
    }

    public static Block getBlockAtEntityViewpoint(World worldIn, Entity entity, float partialTicks)
    {
        Vec3 vec3 = projectViewFromEntity(entity, partialTicks);
        BlockPos blockPos = new BlockPos(vec3);
        IBlockState blockState = worldIn.getBlockState(blockPos);
        Block block = blockState.getBlock();

        if (block.getMaterial().isLiquid())
        {
            float surfaceGap = 0.0F;

            if (blockState.getBlock() instanceof BlockLiquid)
            {
                surfaceGap = BlockLiquid.getLiquidHeightPercent(blockState.getValue(BlockLiquid.LEVEL)) - 0.11111111F;
            }

            float surfaceY = blockPos.getY() + 1 - surfaceGap;

            if (vec3.yCoord >= surfaceY)
            {
                block = worldIn.getBlockState(blockPos.up()).getBlock();
            }
        }

        return block;
    }

    public static Vec3 getPosition()
    {
        return position;
    }

    public static float getRotationX()
    {
        return rotationX;
    }

    public static float getRotationXZ()
    {
        return rotationXZ;
    }

    public static float getRotationZ()
    {
        return rotationZ;
    }

    public static float getRotationYZ()
    {
        return rotationYZ;
    }

    public static float getRotationXY()
    {
        return rotationXY;
    }
}
