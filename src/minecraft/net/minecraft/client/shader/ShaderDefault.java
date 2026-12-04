package net.minecraft.client.shader;

import org.joml.Matrix4f;

public class ShaderDefault extends ShaderUniform
{
    public ShaderDefault()
    {
        super("dummy", 4, 1, null);
    }

    @Override
    public void set(float value)
    {
    }

    @Override
    public void set(float componentX, float componentY)
    {
    }

    @Override
    public void set(float componentX, float componentY, float componentZ)
    {
    }

    @Override
    public void set(float componentX, float componentY, float componentZ, float componentW)
    {
    }

    @Override
    public void setSafe(float componentX, float componentY, float componentZ, float componentW)
    {
    }

    @Override
    public void set(int componentX, int componentY, int componentZ, int componentW)
    {
    }

    @Override
    public void set(float[] floats)
    {
    }

    @Override
    public void set(
        float m00,
        float m01,
        float m02,
        float m03,
        float m10,
        float m11,
        float m12,
        float m13,
        float m20,
        float m21,
        float m22,
        float m23,
        float m30,
        float m31,
        float m32,
        float m33
    )
    {
    }

    @Override
    public void set(Matrix4f matrix)
    {
    }
}
