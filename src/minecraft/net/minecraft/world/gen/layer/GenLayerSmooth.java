package net.minecraft.world.gen.layer;

public class GenLayerSmooth extends GenLayer
{
    public GenLayerSmooth(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed);
        super.parent = genLayer;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int parentAreaX = areaX - 1;
        int parentAreaY = areaY - 1;
        int parentAreaWidth = areaWidth + 2;
        int parentAreaHeight = areaHeight + 2;
        int[] ints = this.parent.getInts(parentAreaX, parentAreaY, parentAreaWidth, parentAreaHeight);
        int[] intCache = IntCache.getIntCache(areaWidth * areaHeight);

        for (int index = 0; index < areaHeight; index++)
        {
            for (int localX = 0; localX < areaWidth; localX++)
            {
                int westValue = ints[localX + 0 + (index + 1) * parentAreaWidth];
                int eastValue = ints[localX + 2 + (index + 1) * parentAreaWidth];
                int northValue = ints[localX + 1 + (index + 0) * parentAreaWidth];
                int southValue = ints[localX + 1 + (index + 2) * parentAreaWidth];
                int centerValue = ints[localX + 1 + (index + 1) * parentAreaWidth];

                if (westValue == eastValue && northValue == southValue)
                {
                    this.initChunkSeed(localX + areaX, index + areaY);

                    if (this.nextInt(2) == 0)
                    {
                        centerValue = westValue;
                    }
                    else
                    {
                        centerValue = northValue;
                    }
                }
                else
                {
                    if (westValue == eastValue)
                    {
                        centerValue = westValue;
                    }

                    if (northValue == southValue)
                    {
                        centerValue = northValue;
                    }
                }

                intCache[localX + index * areaWidth] = centerValue;
            }
        }

        return intCache;
    }
}
