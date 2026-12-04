package net.minecraft.world.gen.layer;

public class GenLayerVoronoiZoom extends GenLayer
{
    public GenLayerVoronoiZoom(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed);
        super.parent = genLayer;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        areaX -= 2;
        areaY -= 2;
        int parentAreaX = areaX >> 2;
        int parentAreaY = areaY >> 2;
        int parentAreaWidth = (areaWidth >> 2) + 2;
        int parentAreaHeight = (areaHeight >> 2) + 2;
        int[] ints = this.parent.getInts(parentAreaX, parentAreaY, parentAreaWidth, parentAreaHeight);
        int zoomedWidth = parentAreaWidth - 1 << 2;
        int zoomedHeight = parentAreaHeight - 1 << 2;
        int[] intCache = IntCache.getIntCache(zoomedWidth * zoomedHeight);

        for (int index = 0; index < parentAreaHeight - 1; index++)
        {
            int parentX = 0;
            int topLeft = ints[parentX + 0 + (index + 0) * parentAreaWidth];
            int bottomLeft = ints[parentX + 0 + (index + 1) * parentAreaWidth];

            while (parentX < parentAreaWidth - 1)
            {
                double jitterScale = 3.6;
                this.initChunkSeed(parentX + parentAreaX << 2, index + parentAreaY << 2);
                double topLeftOffsetX = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                double topLeftOffsetZ = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                this.initChunkSeed(parentX + parentAreaX + 1 << 2, index + parentAreaY << 2);
                double topRightOffsetX = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                double topRightOffsetZ = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                this.initChunkSeed(parentX + parentAreaX << 2, index + parentAreaY + 1 << 2);
                double bottomLeftOffsetX = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                double bottomLeftOffsetZ = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                this.initChunkSeed(parentX + parentAreaX + 1 << 2, index + parentAreaY + 1 << 2);
                double bottomRightOffsetX = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                double bottomRightOffsetZ = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                int topRight = ints[parentX + 1 + (index + 0) * parentAreaWidth] & 0xFF;
                int bottomRight = ints[parentX + 1 + (index + 1) * parentAreaWidth] & 0xFF;

                for (int cellZ = 0; cellZ < 4; cellZ++)
                {
                    int outputIndex = ((index << 2) + cellZ) * zoomedWidth + (parentX << 2);

                    for (int cellX = 0; cellX < 4; cellX++)
                    {
                        double topLeftDistanceSq = (cellZ - topLeftOffsetZ) * (cellZ - topLeftOffsetZ) + (cellX - topLeftOffsetX) * (cellX - topLeftOffsetX);
                        double topRightDistanceSq = (cellZ - topRightOffsetZ) * (cellZ - topRightOffsetZ) + (cellX - topRightOffsetX) * (cellX - topRightOffsetX);
                        double bottomLeftDistanceSq = (cellZ - bottomLeftOffsetZ) * (cellZ - bottomLeftOffsetZ) + (cellX - bottomLeftOffsetX) * (cellX - bottomLeftOffsetX);
                        double bottomRightDistanceSq = (cellZ - bottomRightOffsetZ) * (cellZ - bottomRightOffsetZ) + (cellX - bottomRightOffsetX) * (cellX - bottomRightOffsetX);

                        if (topLeftDistanceSq < topRightDistanceSq && topLeftDistanceSq < bottomLeftDistanceSq && topLeftDistanceSq < bottomRightDistanceSq)
                        {
                            intCache[outputIndex++] = topLeft;
                        }
                        else if (topRightDistanceSq < topLeftDistanceSq && topRightDistanceSq < bottomLeftDistanceSq && topRightDistanceSq < bottomRightDistanceSq)
                        {
                            intCache[outputIndex++] = topRight;
                        }
                        else if (bottomLeftDistanceSq < topLeftDistanceSq && bottomLeftDistanceSq < topRightDistanceSq && bottomLeftDistanceSq < bottomRightDistanceSq)
                        {
                            intCache[outputIndex++] = bottomLeft;
                        }
                        else
                        {
                            intCache[outputIndex++] = bottomRight;
                        }
                    }
                }

                topLeft = topRight;
                bottomLeft = bottomRight;
                parentX++;
            }
        }

        int[] result = IntCache.getIntCache(areaWidth * areaHeight);

        for (int row = 0; row < areaHeight; row++)
        {
            System.arraycopy(intCache, (row + (areaY & 3)) * zoomedWidth + (areaX & 3), result, row * areaWidth, areaWidth);
        }

        return result;
    }
}
