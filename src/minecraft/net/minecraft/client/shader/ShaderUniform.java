package net.minecraft.client.shader;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.renderer.OpenGlHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.BufferUtils;
import org.joml.Matrix4f;

public class ShaderUniform
{
    private static final Logger logger = LogManager.getLogger();
    private int uniformLocation;
    private final int uniformCount;
    private final int uniformType;
    private final IntBuffer uniformIntBuffer;
    private final FloatBuffer uniformFloatBuffer;
    private final String shaderName;
    private boolean dirty;
    private final ShaderManager shaderManager;

    public ShaderUniform(String name, int type, int count, ShaderManager manager)
    {
        this.shaderName = name;
        this.uniformCount = count;
        this.uniformType = type;
        this.shaderManager = manager;

        if (type <= 3)
        {
            this.uniformIntBuffer = BufferUtils.createIntBuffer(count);
            this.uniformFloatBuffer = null;
        }
        else
        {
            this.uniformIntBuffer = null;
            this.uniformFloatBuffer = BufferUtils.createFloatBuffer(count);
        }

        this.uniformLocation = -1;
        this.markDirty();
    }

    private void markDirty()
    {
        this.dirty = true;

        if (this.shaderManager != null)
        {
            this.shaderManager.markDirty();
        }
    }

    public static int parseType(String typeName)
    {
        int parsedType = -1;

        if (typeName.equals("int"))
        {
            parsedType = 0;
        }
        else if (typeName.equals("float"))
        {
            parsedType = 4;
        }
        else if (typeName.startsWith("matrix"))
        {
            if (typeName.endsWith("2x2"))
            {
                parsedType = 8;
            }
            else if (typeName.endsWith("3x3"))
            {
                parsedType = 9;
            }
            else if (typeName.endsWith("4x4"))
            {
                parsedType = 10;
            }
        }

        return parsedType;
    }

    public void setUniformLocation(int uniformLocationIn)
    {
        this.uniformLocation = uniformLocationIn;
    }

    public String getShaderName()
    {
        return this.shaderName;
    }

    public void set(float value)
    {
        ((Buffer)this.uniformFloatBuffer).position(0);
        this.uniformFloatBuffer.put(0, value);
        this.markDirty();
    }

    public void set(float componentX, float componentY)
    {
        ((Buffer)this.uniformFloatBuffer).position(0);
        this.uniformFloatBuffer.put(0, componentX);
        this.uniformFloatBuffer.put(1, componentY);
        this.markDirty();
    }

    public void set(float componentX, float componentY, float componentZ)
    {
        ((Buffer)this.uniformFloatBuffer).position(0);
        this.uniformFloatBuffer.put(0, componentX);
        this.uniformFloatBuffer.put(1, componentY);
        this.uniformFloatBuffer.put(2, componentZ);
        this.markDirty();
    }

    public void set(float componentX, float componentY, float componentZ, float componentW)
    {
        ((Buffer)this.uniformFloatBuffer).position(0);
        this.uniformFloatBuffer.put(componentX);
        this.uniformFloatBuffer.put(componentY);
        this.uniformFloatBuffer.put(componentZ);
        this.uniformFloatBuffer.put(componentW);
        ((Buffer)this.uniformFloatBuffer).flip();
        this.markDirty();
    }

    public void setSafe(float componentX, float componentY, float componentZ, float componentW)
    {
        ((Buffer)this.uniformFloatBuffer).position(0);

        if (this.uniformType >= 4)
        {
            this.uniformFloatBuffer.put(0, componentX);
        }

        if (this.uniformType >= 5)
        {
            this.uniformFloatBuffer.put(1, componentY);
        }

        if (this.uniformType >= 6)
        {
            this.uniformFloatBuffer.put(2, componentZ);
        }

        if (this.uniformType >= 7)
        {
            this.uniformFloatBuffer.put(3, componentW);
        }

        this.markDirty();
    }

    public void set(int componentX, int componentY, int componentZ, int componentW)
    {
        ((Buffer)this.uniformIntBuffer).position(0);

        if (this.uniformType >= 0)
        {
            this.uniformIntBuffer.put(0, componentX);
        }

        if (this.uniformType >= 1)
        {
            this.uniformIntBuffer.put(1, componentY);
        }

        if (this.uniformType >= 2)
        {
            this.uniformIntBuffer.put(2, componentZ);
        }

        if (this.uniformType >= 3)
        {
            this.uniformIntBuffer.put(3, componentW);
        }

        this.markDirty();
    }

    public void set(float[] floats)
    {
        if (floats.length < this.uniformCount)
        {
            logger.warn(
                "Uniform.set called with a too-small value array (expected " + this.uniformCount + ", got " + floats.length + "). Ignoring."
            );
        }
        else
        {
            ((Buffer)this.uniformFloatBuffer).position(0);
            this.uniformFloatBuffer.put(floats);
            ((Buffer)this.uniformFloatBuffer).position(0);
            this.markDirty();
        }
    }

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
        ((Buffer)this.uniformFloatBuffer).position(0);
        this.uniformFloatBuffer.put(0, m00);
        this.uniformFloatBuffer.put(1, m01);
        this.uniformFloatBuffer.put(2, m02);
        this.uniformFloatBuffer.put(3, m03);
        this.uniformFloatBuffer.put(4, m10);
        this.uniformFloatBuffer.put(5, m11);
        this.uniformFloatBuffer.put(6, m12);
        this.uniformFloatBuffer.put(7, m13);
        this.uniformFloatBuffer.put(8, m20);
        this.uniformFloatBuffer.put(9, m21);
        this.uniformFloatBuffer.put(10, m22);
        this.uniformFloatBuffer.put(11, m23);
        this.uniformFloatBuffer.put(12, m30);
        this.uniformFloatBuffer.put(13, m31);
        this.uniformFloatBuffer.put(14, m32);
        this.uniformFloatBuffer.put(15, m33);
        this.markDirty();
    }

    public void set(Matrix4f matrix)
    {
        this.set(
            matrix.m00(),
            matrix.m01(),
            matrix.m02(),
            matrix.m03(),
            matrix.m10(),
            matrix.m11(),
            matrix.m12(),
            matrix.m13(),
            matrix.m20(),
            matrix.m21(),
            matrix.m22(),
            matrix.m23(),
            matrix.m30(),
            matrix.m31(),
            matrix.m32(),
            matrix.m33()
        );
    }

    public void upload()
    {
        if (!this.dirty)
        {
        }

        this.dirty = false;

        if (this.uniformType <= 3)
        {
            this.uploadInt();
        }
        else if (this.uniformType <= 7)
        {
            this.uploadFloat();
        }
        else
        {
            if (this.uniformType > 10)
            {
                logger.warn("Uniform.upload called, but type value (" + this.uniformType + ") is not " + "a valid type. Ignoring.");
                return;
            }

            this.uploadFloatMatrix();
        }
    }

    private void uploadInt()
    {
        switch (this.uniformType)
        {
            case 0:
                OpenGlHelper.glUniform1(this.uniformLocation, this.uniformIntBuffer);
                break;

            case 1:
                OpenGlHelper.glUniform2(this.uniformLocation, this.uniformIntBuffer);
                break;

            case 2:
                OpenGlHelper.glUniform3(this.uniformLocation, this.uniformIntBuffer);
                break;

            case 3:
                OpenGlHelper.glUniform4(this.uniformLocation, this.uniformIntBuffer);
                break;

            default:
                logger.warn("Uniform.upload called, but count value (" + this.uniformCount + ") is " + " not in the range of 1 to 4. Ignoring.");
        }
    }

    private void uploadFloat()
    {
        switch (this.uniformType)
        {
            case 4:
                OpenGlHelper.glUniform1(this.uniformLocation, this.uniformFloatBuffer);
                break;

            case 5:
                OpenGlHelper.glUniform2(this.uniformLocation, this.uniformFloatBuffer);
                break;

            case 6:
                OpenGlHelper.glUniform3(this.uniformLocation, this.uniformFloatBuffer);
                break;

            case 7:
                OpenGlHelper.glUniform4(this.uniformLocation, this.uniformFloatBuffer);
                break;

            default:
                logger.warn("Uniform.upload called, but count value (" + this.uniformCount + ") is " + "not in the range of 1 to 4. Ignoring.");
        }
    }

    private void uploadFloatMatrix()
    {
        switch (this.uniformType)
        {
            case 8:
                OpenGlHelper.glUniformMatrix2(this.uniformLocation, true, this.uniformFloatBuffer);
                break;

            case 9:
                OpenGlHelper.glUniformMatrix3(this.uniformLocation, true, this.uniformFloatBuffer);
                break;

            case 10:
                OpenGlHelper.glUniformMatrix4(this.uniformLocation, true, this.uniformFloatBuffer);
        }
    }
}
