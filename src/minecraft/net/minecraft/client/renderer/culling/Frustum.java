package net.minecraft.client.renderer.culling;

import net.minecraft.util.AxisAlignedBB;

public class Frustum implements ICamera
{
    private ClippingHelper clippingHelper;
    private double xPosition;
    private double yPosition;
    private double zPosition;

    public Frustum()
    {
        this(ClippingHelperImpl.getInstance());
    }

    public Frustum(ClippingHelper clippingHelperIn)
    {
        this.clippingHelper = clippingHelperIn;
    }

    @Override
    public void setPosition(double xIn, double yIn, double zIn)
    {
        this.xPosition = xIn;
        this.yPosition = yIn;
        this.zPosition = zIn;
    }

    public boolean isBoxInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)
    {
        return this.clippingHelper
               .isBoxInFrustum(
                   minX - this.xPosition,
                   minY - this.yPosition,
                   minZ - this.zPosition,
                   maxX - this.xPosition,
                   maxY - this.yPosition,
                   maxZ - this.zPosition
               );
    }

    @Override
    public boolean isBoundingBoxInFrustum(AxisAlignedBB axisAlignedBB)
    {
        return this.isBoxInFrustum(
                   axisAlignedBB.minX,
                   axisAlignedBB.minY,
                   axisAlignedBB.minZ,
                   axisAlignedBB.maxX,
                   axisAlignedBB.maxY,
                   axisAlignedBB.maxZ
               );
    }
}
