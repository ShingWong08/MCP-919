package net.minecraft.pathfinding;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;

public class PathEntity
{
    private final PathPoint[] points;
    private int currentPathIndex;
    private int pathLength;

    public PathEntity(PathPoint[] pathpoints)
    {
        this.points = pathpoints;
        this.pathLength = pathpoints.length;
    }

    public void incrementPathIndex()
    {
        this.currentPathIndex++;
    }

    public boolean isFinished()
    {
        return this.currentPathIndex >= this.pathLength;
    }

    public PathPoint getFinalPathPoint()
    {
        return this.pathLength > 0 ? this.points[this.pathLength - 1] : null;
    }

    public PathPoint getPathPointFromIndex(int index)
    {
        return this.points[index];
    }

    public int getCurrentPathLength()
    {
        return this.pathLength;
    }

    public void setCurrentPathLength(int length)
    {
        this.pathLength = length;
    }

    public int getCurrentPathIndex()
    {
        return this.currentPathIndex;
    }

    public void setCurrentPathIndex(int currentPathIndexIn)
    {
        this.currentPathIndex = currentPathIndexIn;
    }

    public Vec3 getVectorFromIndex(Entity entityIn, int index)
    {
        double x = this.points[index].xCoord + (int)(entityIn.width + 1.0F) * 0.5;
        double yCoord = this.points[index].yCoord;
        double z = this.points[index].zCoord + (int)(entityIn.width + 1.0F) * 0.5;
        return new Vec3(x, yCoord, z);
    }

    public Vec3 getPosition(Entity entityIn)
    {
        return this.getVectorFromIndex(entityIn, this.currentPathIndex);
    }

    public boolean isSamePath(PathEntity pathentityIn)
    {
        if (pathentityIn == null)
        {
            return false;
        }

        if (pathentityIn.points.length != this.points.length)
        {
            return false;
        }

        for (int index = 0; index < this.points.length; index++)
        {
            if (this.points[index].xCoord != pathentityIn.points[index].xCoord
                    || this.points[index].yCoord != pathentityIn.points[index].yCoord
                    || this.points[index].zCoord != pathentityIn.points[index].zCoord)
            {
                return false;
            }
        }

        return true;
    }

    public boolean isDestinationSame(Vec3 vec)
    {
        PathPoint finalPathPoint = this.getFinalPathPoint();
        return finalPathPoint == null ? false : finalPathPoint.xCoord == (int)vec.xCoord && finalPathPoint.zCoord == (int)vec.zCoord;
    }
}
