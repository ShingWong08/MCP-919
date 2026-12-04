package net.minecraft.client.resources.model;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import org.joml.Matrix4f;

public enum ModelRotation
{
    X0_Y0(0, 0),
    X0_Y90(0, 90),
    X0_Y180(0, 180),
    X0_Y270(0, 270),
    X90_Y0(90, 0),
    X90_Y90(90, 90),
    X90_Y180(90, 180),
    X90_Y270(90, 270),
    X180_Y0(180, 0),
    X180_Y90(180, 90),
    X180_Y180(180, 180),
    X180_Y270(180, 270),
    X270_Y0(270, 0),
    X270_Y90(270, 90),
    X270_Y180(270, 180),
    X270_Y270(270, 270);

    private static final Map<Integer, ModelRotation> mapRotations = Maps.newHashMap();
    private final int combinedXY;
    private final Matrix4f matrix4d;
    private final int quartersX;
    private final int quartersY;

    private static int combineXY(int x, int y)
    {
        return x * 360 + y;
    }

    ModelRotation(int x, int y)
    {
        this.combinedXY = combineXY(x, y);
        this.matrix4d = new Matrix4f().rotationY(-y * (float)(Math.PI / 180.0)).rotateX(-x * (float)(Math.PI / 180.0));
        this.quartersX = MathHelper.abs_int(x / 90);
        this.quartersY = MathHelper.abs_int(y / 90);
    }

    public Matrix4f getMatrix4d()
    {
        return this.matrix4d;
    }

    public EnumFacing rotateFace(EnumFacing facing)
    {
        EnumFacing rotatedFacing = facing;

        for (int index = 0; index < this.quartersX; index++)
        {
            rotatedFacing = rotatedFacing.rotateAround(EnumFacing.Axis.X);
        }

        if (rotatedFacing.getAxis() != EnumFacing.Axis.Y)
        {
            for (int quarterTurnY = 0; quarterTurnY < this.quartersY; quarterTurnY++)
            {
                rotatedFacing = rotatedFacing.rotateAround(EnumFacing.Axis.Y);
            }
        }

        return rotatedFacing;
    }

    public int rotateVertex(EnumFacing facing, int vertexIndex)
    {
        int rotatedVertexIndex = vertexIndex;

        if (facing.getAxis() == EnumFacing.Axis.X)
        {
            rotatedVertexIndex = (rotatedVertexIndex + this.quartersX) % 4;
        }

        EnumFacing rotatedFacing = facing;

        for (int index = 0; index < this.quartersX; index++)
        {
            rotatedFacing = rotatedFacing.rotateAround(EnumFacing.Axis.X);
        }

        if (rotatedFacing.getAxis() == EnumFacing.Axis.Y)
        {
            rotatedVertexIndex = (rotatedVertexIndex + this.quartersY) % 4;
        }

        return rotatedVertexIndex;
    }

    public static ModelRotation getModelRotation(int x, int y)
    {
        return mapRotations.get(combineXY(MathHelper.normalizeAngle(x, 360), MathHelper.normalizeAngle(y, 360)));
    }

    static {
        for (ModelRotation modelRotation : values())
        {
            mapRotations.put(modelRotation.combinedXY, modelRotation);
        }
    }
}
