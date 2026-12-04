package net.minecraft.world.gen.layer;

public class GenLayerZoom extends GenLayer
{
    public GenLayerZoom(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed);
        super.parent = genLayer;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int parentAreaX = areaX >> 1;
        int parentAreaY = areaY >> 1;
        int parentAreaWidth = (areaWidth >> 1) + 2;
        int parentAreaHeight = (areaHeight >> 1) + 2;
        int[] ints = this.parent.getInts(parentAreaX, parentAreaY, parentAreaWidth, parentAreaHeight);
        int zoomedWidth = parentAreaWidth - 1 << 1;
        int zoomedHeight = parentAreaHeight - 1 << 1;
        int[] intCache = IntCache.getIntCache(zoomedWidth * zoomedHeight);

        for (int index = 0; index < parentAreaHeight - 1; index++)
        {
            int outputIndex = (index << 1) * zoomedWidth;
            int parentX = 0;
            int topLeft = ints[parentX + 0 + (index + 0) * parentAreaWidth];
            int bottomLeft = ints[parentX + 0 + (index + 1) * parentAreaWidth];

            while (parentX < parentAreaWidth - 1)
            {
                this.initChunkSeed(parentX + parentAreaX << 1, index + parentAreaY << 1);
                int topRight = ints[parentX + 1 + (index + 0) * parentAreaWidth];
                int bottomRight = ints[parentX + 1 + (index + 1) * parentAreaWidth];
                intCache[outputIndex] = topLeft;
                intCache[outputIndex++ + zoomedWidth] = this.selectRandom(topLeft, bottomLeft);
                intCache[outputIndex] = this.selectRandom(topLeft, topRight);
                intCache[outputIndex++ + zoomedWidth] = this.selectModeOrRandom(topLeft, topRight, bottomLeft, bottomRight);
                topLeft = topRight;
                bottomLeft = bottomRight;
                parentX++;
            }
        }

        int[] result = IntCache.getIntCache(areaWidth * areaHeight);

        for (int row = 0; row < areaHeight; row++)
        {
            System.arraycopy(intCache, (row + (areaY & 1)) * zoomedWidth + (areaX & 1), result, row * areaWidth, areaWidth);
        }

        return result;
    }

    public static GenLayer magnify(long baseLayerSeed, GenLayer genLayer, int zoomCount)
    {
        GenLayer zoomedLayer = genLayer;

        for (int index = 0; index < zoomCount; index++)
        {
            zoomedLayer = new GenLayerZoom(baseLayerSeed + index, zoomedLayer);
        }

        return zoomedLayer;
    }
}
