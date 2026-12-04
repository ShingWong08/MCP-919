package net.minecraft.world.gen.layer;

public class GenLayerAddSnow extends GenLayer
{
    public GenLayerAddSnow(long layerSeed, GenLayer genLayer)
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
                int centerValue = ints[localX + 1 + (index + 1) * parentAreaWidth];
                this.initChunkSeed(localX + areaX, index + areaY);

                if (centerValue == 0)
                {
                    intCache[localX + index * areaWidth] = 0;
                }
                else
                {
                    int climateRoll = this.nextInt(6);
                    byte climate;

                    if (climateRoll == 0)
                    {
                        climate = 4;
                    }
                    else if (climateRoll <= 1)
                    {
                        climate = 3;
                    }
                    else
                    {
                        climate = 1;
                    }

                    intCache[localX + index * areaWidth] = climate;
                }
            }
        }

        return intCache;
    }
}
