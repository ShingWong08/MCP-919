package net.minecraft.world.gen.layer;

public class GenLayerAddIsland extends GenLayer
{
    public GenLayerAddIsland(long layerSeed, GenLayer genLayer)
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
                int northWestValue = ints[localX + 0 + (index + 0) * parentAreaWidth];
                int northEastValue = ints[localX + 2 + (index + 0) * parentAreaWidth];
                int southWestValue = ints[localX + 0 + (index + 2) * parentAreaWidth];
                int southEastValue = ints[localX + 2 + (index + 2) * parentAreaWidth];
                int centerValue = ints[localX + 1 + (index + 1) * parentAreaWidth];
                this.initChunkSeed(localX + areaX, index + areaY);

                if (centerValue != 0 || northWestValue == 0 && northEastValue == 0 && southWestValue == 0 && southEastValue == 0)
                {
                    if (centerValue > 0 && (northWestValue == 0 || northEastValue == 0 || southWestValue == 0 || southEastValue == 0))
                    {
                        if (this.nextInt(5) == 0)
                        {
                            if (centerValue == 4)
                            {
                                intCache[localX + index * areaWidth] = 4;
                            }
                            else
                            {
                                intCache[localX + index * areaWidth] = 0;
                            }
                        }
                        else
                        {
                            intCache[localX + index * areaWidth] = centerValue;
                        }
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = centerValue;
                    }
                }
                else
                {
                    int candidateCount = 1;
                    int chosenValue = 1;

                    if (northWestValue != 0 && this.nextInt(candidateCount++) == 0)
                    {
                        chosenValue = northWestValue;
                    }

                    if (northEastValue != 0 && this.nextInt(candidateCount++) == 0)
                    {
                        chosenValue = northEastValue;
                    }

                    if (southWestValue != 0 && this.nextInt(candidateCount++) == 0)
                    {
                        chosenValue = southWestValue;
                    }

                    if (southEastValue != 0 && this.nextInt(candidateCount++) == 0)
                    {
                        chosenValue = southEastValue;
                    }

                    if (this.nextInt(3) == 0)
                    {
                        intCache[localX + index * areaWidth] = chosenValue;
                    }
                    else if (chosenValue == 4)
                    {
                        intCache[localX + index * areaWidth] = 4;
                    }
                    else
                    {
                        intCache[localX + index * areaWidth] = 0;
                    }
                }
            }
        }

        return intCache;
    }
}
