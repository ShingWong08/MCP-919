package net.minecraft.pathfinding;

public class Path
{
    private PathPoint[] pathPoints = new PathPoint[1024];
    private int count;

    public PathPoint addPoint(PathPoint point)
    {
        if (point.index >= 0)
        {
            throw new IllegalStateException("OW KNOWS!");
        }

        if (this.count == this.pathPoints.length)
        {
            PathPoint[] pathPoints = new PathPoint[this.count << 1];
            System.arraycopy(this.pathPoints, 0, pathPoints, 0, this.count);
            this.pathPoints = pathPoints;
        }

        this.pathPoints[this.count] = point;
        point.index = this.count;
        this.sortBack(this.count++);
        return point;
    }

    public void clearPath()
    {
        this.count = 0;
    }

    public PathPoint dequeue()
    {
        PathPoint pathPoint = this.pathPoints[0];
        this.pathPoints[0] = this.pathPoints[--this.count];
        this.pathPoints[this.count] = null;

        if (this.count > 0)
        {
            this.sortForward(0);
        }

        pathPoint.index = -1;
        return pathPoint;
    }

    public void changeDistance(PathPoint point, float distance)
    {
        float distanceToTarget = point.distanceToTarget;
        point.distanceToTarget = distance;

        if (distance < distanceToTarget)
        {
            this.sortBack(point.index);
        }
        else
        {
            this.sortForward(point.index);
        }
    }

    private void sortBack(int index)
    {
        PathPoint pathPoint = this.pathPoints[index];
        float distanceToTarget = pathPoint.distanceToTarget;

        while (index > 0)
        {
            int parentIndex = index - 1 >> 1;
            PathPoint parentPoint = this.pathPoints[parentIndex];

            if (!(distanceToTarget < parentPoint.distanceToTarget))
            {
                break;
            }

            this.pathPoints[index] = parentPoint;
            parentPoint.index = index;
            index = parentIndex;
        }

        this.pathPoints[index] = pathPoint;
        pathPoint.index = index;
    }

    private void sortForward(int index)
    {
        PathPoint pathPoint = this.pathPoints[index];
        float distanceToTarget = pathPoint.distanceToTarget;

        while (true)
        {
            int leftIndex = 1 + (index << 1);
            int rightIndex = leftIndex + 1;

            if (leftIndex >= this.count)
            {
                break;
            }

            PathPoint leftChild = this.pathPoints[leftIndex];
            float leftDistance = leftChild.distanceToTarget;
            PathPoint rightChild;
            float rightDistance;

            if (rightIndex >= this.count)
            {
                rightChild = null;
                rightDistance = Float.POSITIVE_INFINITY;
            }
            else
            {
                rightChild = this.pathPoints[rightIndex];
                rightDistance = rightChild.distanceToTarget;
            }

            if (leftDistance < rightDistance)
            {
                if (!(leftDistance < distanceToTarget))
                {
                    break;
                }

                this.pathPoints[index] = leftChild;
                leftChild.index = index;
                index = leftIndex;
            }
            else
            {
                if (!(rightDistance < distanceToTarget))
                {
                    break;
                }

                this.pathPoints[index] = rightChild;
                rightChild.index = index;
                index = rightIndex;
            }
        }

        this.pathPoints[index] = pathPoint;
        pathPoint.index = index;
    }

    public boolean isPathEmpty()
    {
        return this.count == 0;
    }
}
