package net.minecraft.client.renderer.culling;

public class ClippingHelper
{
    public float[][] frustum = new float[6][4];
    public float[] projectionMatrix = new float[16];
    public float[] modelviewMatrix = new float[16];
    public float[] clippingMatrix = new float[16];

    private double dot(float[] floats, double x, double y, double z)
    {
        return floats[0] * x + floats[1] * y + floats[2] * z + floats[3];
    }

    public boolean isBoxInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)
    {
        for (int index = 0; index < 6; index++)
        {
            float[] floats = this.frustum[index];

            if (!(this.dot(floats, minX, minY, minZ) > 0.0)
                    && !(this.dot(floats, maxX, minY, minZ) > 0.0)
                    && !(this.dot(floats, minX, maxY, minZ) > 0.0)
                    && !(this.dot(floats, maxX, maxY, minZ) > 0.0)
                    && !(this.dot(floats, minX, minY, maxZ) > 0.0)
                    && !(this.dot(floats, maxX, minY, maxZ) > 0.0)
                    && !(this.dot(floats, minX, maxY, maxZ) > 0.0)
                    && !(this.dot(floats, maxX, maxY, maxZ) > 0.0))
            {
                return false;
            }
        }

        return true;
    }
}
