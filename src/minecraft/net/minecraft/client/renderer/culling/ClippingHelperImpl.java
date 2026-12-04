package net.minecraft.client.renderer.culling;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.MathHelper;

public class ClippingHelperImpl extends ClippingHelper
{
    private static ClippingHelperImpl instance = new ClippingHelperImpl();
    private FloatBuffer projectionMatrixBuffer = GLAllocation.createDirectFloatBuffer(16);
    private FloatBuffer modelviewMatrixBuffer = GLAllocation.createDirectFloatBuffer(16);
    private FloatBuffer floatBuffer16 = GLAllocation.createDirectFloatBuffer(16);

    public static ClippingHelper getInstance()
    {
        instance.init();
        return instance;
    }

    private void normalize(float[] floats)
    {
        float normalLength = MathHelper.sqrt_float(floats[0] * floats[0] + floats[1] * floats[1] + floats[2] * floats[2]);
        floats[0] /= normalLength;
        floats[1] /= normalLength;
        floats[2] /= normalLength;
        floats[3] /= normalLength;
    }

    public void init()
    {
        ((Buffer)this.projectionMatrixBuffer).clear();
        ((Buffer)this.modelviewMatrixBuffer).clear();
        ((Buffer)this.floatBuffer16).clear();
        GlStateManager.getFloat(2983, this.projectionMatrixBuffer);
        GlStateManager.getFloat(2982, this.modelviewMatrixBuffer);
        float[] projectionMatrix = this.projectionMatrix;
        float[] modelviewMatrix = this.modelviewMatrix;
        ((Buffer)this.projectionMatrixBuffer).flip().limit(16);
        this.projectionMatrixBuffer.get(projectionMatrix);
        ((Buffer)this.modelviewMatrixBuffer).flip().limit(16);
        this.modelviewMatrixBuffer.get(modelviewMatrix);
        this.clippingMatrix[0] = modelviewMatrix[0] * projectionMatrix[0] + modelviewMatrix[1] * projectionMatrix[4] + modelviewMatrix[2] * projectionMatrix[8] + modelviewMatrix[3] * projectionMatrix[12];
        this.clippingMatrix[1] = modelviewMatrix[0] * projectionMatrix[1] + modelviewMatrix[1] * projectionMatrix[5] + modelviewMatrix[2] * projectionMatrix[9] + modelviewMatrix[3] * projectionMatrix[13];
        this.clippingMatrix[2] = modelviewMatrix[0] * projectionMatrix[2] + modelviewMatrix[1] * projectionMatrix[6] + modelviewMatrix[2] * projectionMatrix[10] + modelviewMatrix[3] * projectionMatrix[14];
        this.clippingMatrix[3] = modelviewMatrix[0] * projectionMatrix[3] + modelviewMatrix[1] * projectionMatrix[7] + modelviewMatrix[2] * projectionMatrix[11] + modelviewMatrix[3] * projectionMatrix[15];
        this.clippingMatrix[4] = modelviewMatrix[4] * projectionMatrix[0] + modelviewMatrix[5] * projectionMatrix[4] + modelviewMatrix[6] * projectionMatrix[8] + modelviewMatrix[7] * projectionMatrix[12];
        this.clippingMatrix[5] = modelviewMatrix[4] * projectionMatrix[1] + modelviewMatrix[5] * projectionMatrix[5] + modelviewMatrix[6] * projectionMatrix[9] + modelviewMatrix[7] * projectionMatrix[13];
        this.clippingMatrix[6] = modelviewMatrix[4] * projectionMatrix[2] + modelviewMatrix[5] * projectionMatrix[6] + modelviewMatrix[6] * projectionMatrix[10] + modelviewMatrix[7] * projectionMatrix[14];
        this.clippingMatrix[7] = modelviewMatrix[4] * projectionMatrix[3] + modelviewMatrix[5] * projectionMatrix[7] + modelviewMatrix[6] * projectionMatrix[11] + modelviewMatrix[7] * projectionMatrix[15];
        this.clippingMatrix[8] = modelviewMatrix[8] * projectionMatrix[0] + modelviewMatrix[9] * projectionMatrix[4] + modelviewMatrix[10] * projectionMatrix[8] + modelviewMatrix[11] * projectionMatrix[12];
        this.clippingMatrix[9] = modelviewMatrix[8] * projectionMatrix[1] + modelviewMatrix[9] * projectionMatrix[5] + modelviewMatrix[10] * projectionMatrix[9] + modelviewMatrix[11] * projectionMatrix[13];
        this.clippingMatrix[10] = modelviewMatrix[8] * projectionMatrix[2] + modelviewMatrix[9] * projectionMatrix[6] + modelviewMatrix[10] * projectionMatrix[10] + modelviewMatrix[11] * projectionMatrix[14];
        this.clippingMatrix[11] = modelviewMatrix[8] * projectionMatrix[3] + modelviewMatrix[9] * projectionMatrix[7] + modelviewMatrix[10] * projectionMatrix[11] + modelviewMatrix[11] * projectionMatrix[15];
        this.clippingMatrix[12] = modelviewMatrix[12] * projectionMatrix[0] + modelviewMatrix[13] * projectionMatrix[4] + modelviewMatrix[14] * projectionMatrix[8] + modelviewMatrix[15] * projectionMatrix[12];
        this.clippingMatrix[13] = modelviewMatrix[12] * projectionMatrix[1] + modelviewMatrix[13] * projectionMatrix[5] + modelviewMatrix[14] * projectionMatrix[9] + modelviewMatrix[15] * projectionMatrix[13];
        this.clippingMatrix[14] = modelviewMatrix[12] * projectionMatrix[2] + modelviewMatrix[13] * projectionMatrix[6] + modelviewMatrix[14] * projectionMatrix[10] + modelviewMatrix[15] * projectionMatrix[14];
        this.clippingMatrix[15] = modelviewMatrix[12] * projectionMatrix[3] + modelviewMatrix[13] * projectionMatrix[7] + modelviewMatrix[14] * projectionMatrix[11] + modelviewMatrix[15] * projectionMatrix[15];
        float[] floats = this.frustum[0];
        floats[0] = this.clippingMatrix[3] - this.clippingMatrix[0];
        floats[1] = this.clippingMatrix[7] - this.clippingMatrix[4];
        floats[2] = this.clippingMatrix[11] - this.clippingMatrix[8];
        floats[3] = this.clippingMatrix[15] - this.clippingMatrix[12];
        this.normalize(floats);
        float[] leftPlane = this.frustum[1];
        leftPlane[0] = this.clippingMatrix[3] + this.clippingMatrix[0];
        leftPlane[1] = this.clippingMatrix[7] + this.clippingMatrix[4];
        leftPlane[2] = this.clippingMatrix[11] + this.clippingMatrix[8];
        leftPlane[3] = this.clippingMatrix[15] + this.clippingMatrix[12];
        this.normalize(leftPlane);
        float[] bottomPlane = this.frustum[2];
        bottomPlane[0] = this.clippingMatrix[3] + this.clippingMatrix[1];
        bottomPlane[1] = this.clippingMatrix[7] + this.clippingMatrix[5];
        bottomPlane[2] = this.clippingMatrix[11] + this.clippingMatrix[9];
        bottomPlane[3] = this.clippingMatrix[15] + this.clippingMatrix[13];
        this.normalize(bottomPlane);
        float[] topPlane = this.frustum[3];
        topPlane[0] = this.clippingMatrix[3] - this.clippingMatrix[1];
        topPlane[1] = this.clippingMatrix[7] - this.clippingMatrix[5];
        topPlane[2] = this.clippingMatrix[11] - this.clippingMatrix[9];
        topPlane[3] = this.clippingMatrix[15] - this.clippingMatrix[13];
        this.normalize(topPlane);
        float[] farPlane = this.frustum[4];
        farPlane[0] = this.clippingMatrix[3] - this.clippingMatrix[2];
        farPlane[1] = this.clippingMatrix[7] - this.clippingMatrix[6];
        farPlane[2] = this.clippingMatrix[11] - this.clippingMatrix[10];
        farPlane[3] = this.clippingMatrix[15] - this.clippingMatrix[14];
        this.normalize(farPlane);
        float[] nearPlane = this.frustum[5];
        nearPlane[0] = this.clippingMatrix[3] + this.clippingMatrix[2];
        nearPlane[1] = this.clippingMatrix[7] + this.clippingMatrix[6];
        nearPlane[2] = this.clippingMatrix[11] + this.clippingMatrix[10];
        nearPlane[3] = this.clippingMatrix[15] + this.clippingMatrix[14];
        this.normalize(nearPlane);
    }
}
