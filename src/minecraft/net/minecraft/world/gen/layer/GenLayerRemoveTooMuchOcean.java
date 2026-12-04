package net.minecraft.world.gen.layer;

public class GenLayerRemoveTooMuchOcean extends GenLayer
{
    public GenLayerRemoveTooMuchOcean(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed);
        this.parent = genLayer;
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
                int northValue = ints[localX + 1 + (index + 1 - 1) * (areaWidth + 2)];
                int eastValue = ints[localX + 1 + 1 + (index + 1) * (areaWidth + 2)];
                int westValue = ints[localX + 1 - 1 + (index + 1) * (areaWidth + 2)];
                int southValue = ints[localX + 1 + (index + 1 + 1) * (areaWidth + 2)];
                int centerValue = ints[localX + 1 + (index + 1) * parentAreaWidth];
                intCache[localX + index * areaWidth] = centerValue;
                this.initChunkSeed(localX + areaX, index + areaY);

                if (centerValue == 0 && northValue == 0 && eastValue == 0 && westValue == 0 && southValue == 0 && this.nextInt(2) == 0)
                {
                    intCache[localX + index * areaWidth] = 1;
                }
            }
        }

        return intCache;
    }
}
