package net.minecraft.pathfinding;

import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.pathfinder.NodeProcessor;

public class PathFinder
{
    private Path path = new Path();
    private PathPoint[] pathOptions = new PathPoint[32];
    private NodeProcessor nodeProcessor;

    public PathFinder(NodeProcessor nodeProcessorIn)
    {
        this.nodeProcessor = nodeProcessorIn;
    }

    public PathEntity createEntityPathTo(IBlockAccess blockaccess, Entity entityFrom, Entity entityTo, float dist)
    {
        return this.createEntityPathTo(
                   blockaccess, entityFrom, entityTo.posX, entityTo.getEntityBoundingBox().minY, entityTo.posZ, dist
               );
    }

    public PathEntity createEntityPathTo(IBlockAccess blockaccess, Entity entityIn, BlockPos targetPos, float dist)
    {
        return this.createEntityPathTo(
                   blockaccess, entityIn, targetPos.getX() + 0.5F, targetPos.getY() + 0.5F, targetPos.getZ() + 0.5F, dist
               );
    }

    private PathEntity createEntityPathTo(IBlockAccess blockaccess, Entity entityIn, double x, double y, double z, float distance)
    {
        this.path.clearPath();
        this.nodeProcessor.initProcessor(blockaccess, entityIn);
        PathPoint pathPointTo = this.nodeProcessor.getPathPointTo(entityIn);
        PathPoint pathPointToCoords = this.nodeProcessor.getPathPointToCoords(entityIn, x, y, z);
        PathEntity pathEntity = this.addToPath(entityIn, pathPointTo, pathPointToCoords, distance);
        this.nodeProcessor.postProcess();
        return pathEntity;
    }

    private PathEntity addToPath(Entity entityIn, PathPoint pathpointStart, PathPoint pathpointEnd, float maxDistance)
    {
        pathpointStart.totalPathDistance = 0.0F;
        pathpointStart.distanceToNext = pathpointStart.distanceToSquared(pathpointEnd);
        pathpointStart.distanceToTarget = pathpointStart.distanceToNext;
        this.path.clearPath();
        this.path.addPoint(pathpointStart);
        PathPoint pathPoint = pathpointStart;

        while (!this.path.isPathEmpty())
        {
            PathPoint currentPoint = this.path.dequeue();

            if (currentPoint.equals(pathpointEnd))
            {
                return this.createEntityPath(pathpointStart, pathpointEnd);
            }

            if (currentPoint.distanceToSquared(pathpointEnd) < pathPoint.distanceToSquared(pathpointEnd))
            {
                pathPoint = currentPoint;
            }

            currentPoint.visited = true;
            int optionCount = this.nodeProcessor.findPathOptions(this.pathOptions, entityIn, currentPoint, pathpointEnd, maxDistance);

            for (int index = 0; index < optionCount; index++)
            {
                PathPoint optionPoint = this.pathOptions[index];
                float totalPathDistance = currentPoint.totalPathDistance + currentPoint.distanceToSquared(optionPoint);

                if (totalPathDistance < maxDistance * 2.0F && (!optionPoint.isAssigned() || totalPathDistance < optionPoint.totalPathDistance))
                {
                    optionPoint.previous = currentPoint;
                    optionPoint.totalPathDistance = totalPathDistance;
                    optionPoint.distanceToNext = optionPoint.distanceToSquared(pathpointEnd);

                    if (optionPoint.isAssigned())
                    {
                        this.path.changeDistance(optionPoint, optionPoint.totalPathDistance + optionPoint.distanceToNext);
                    }
                    else
                    {
                        optionPoint.distanceToTarget = optionPoint.totalPathDistance + optionPoint.distanceToNext;
                        this.path.addPoint(optionPoint);
                    }
                }
            }
        }

        return pathPoint == pathpointStart ? null : this.createEntityPath(pathpointStart, pathPoint);
    }

    private PathEntity createEntityPath(PathPoint start, PathPoint end)
    {
        int pointCount = 1;

        for (PathPoint pathPoint = end; pathPoint.previous != null; pathPoint = pathPoint.previous)
        {
            pointCount++;
        }

        PathPoint[] pathPoints = new PathPoint[pointCount];
        PathPoint currentPoint = end;

        for (pathPoints[--pointCount] = currentPoint; currentPoint.previous != null; pathPoints[--pointCount] = currentPoint)
        {
            currentPoint = currentPoint.previous;
        }

        return new PathEntity(pathPoints);
    }
}
