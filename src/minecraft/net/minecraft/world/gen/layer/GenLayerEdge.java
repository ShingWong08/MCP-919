package net.minecraft.world.gen.layer;

public class GenLayerEdge extends GenLayer
{
    private final GenLayerEdge.Mode mode;

    public GenLayerEdge(long layerSeed, GenLayer genLayer, GenLayerEdge.Mode mode)
    {
        super(layerSeed);
        this.parent = genLayer;
        this.mode = mode;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        switch (this.mode)
        {
            case COOL_WARM:
            default:
                return this.getIntsCoolWarm(areaX, areaY, areaWidth, areaHeight);

            case HEAT_ICE:
                return this.getIntsHeatIce(areaX, areaY, areaWidth, areaHeight);

            case SPECIAL:
                return this.getIntsSpecial(areaX, areaY, areaWidth, areaHeight);
        }
    }

    private int[] getIntsCoolWarm(int startX, int startY, int width, int height)
    {
        int areaX = startX - 1;
        int areaY = startY - 1;
        int areaWidth = 1 + width + 1;
        int areaHeight = 1 + height + 1;
        int[] ints = this.parent.getInts(areaX, areaY, areaWidth, areaHeight);
        int[] intCache = IntCache.getIntCache(width * height);

        for (int index = 0; index < height; index++)
        {
            for (int localX = 0; localX < width; localX++)
            {
                this.initChunkSeed(localX + startX, index + startY);
                int climate = ints[localX + 1 + (index + 1) * areaWidth];

                if (climate == 1)
                {
                    int northClimate = ints[localX + 1 + (index + 1 - 1) * areaWidth];
                    int eastClimate = ints[localX + 1 + 1 + (index + 1) * areaWidth];
                    int westClimate = ints[localX + 1 - 1 + (index + 1) * areaWidth];
                    int southClimate = ints[localX + 1 + (index + 1 + 1) * areaWidth];
                    boolean hasColdNeighbor = northClimate == 3 || eastClimate == 3 || westClimate == 3 || southClimate == 3;
                    boolean hasIcyNeighbor = northClimate == 4 || eastClimate == 4 || westClimate == 4 || southClimate == 4;

                    if (hasColdNeighbor || hasIcyNeighbor)
                    {
                        climate = 2;
                    }
                }

                intCache[localX + index * width] = climate;
            }
        }

        return intCache;
    }

    private int[] getIntsHeatIce(int startX, int startY, int width, int height)
    {
        int areaX = startX - 1;
        int areaY = startY - 1;
        int areaWidth = 1 + width + 1;
        int areaHeight = 1 + height + 1;
        int[] ints = this.parent.getInts(areaX, areaY, areaWidth, areaHeight);
        int[] intCache = IntCache.getIntCache(width * height);

        for (int index = 0; index < height; index++)
        {
            for (int localX = 0; localX < width; localX++)
            {
                int climate = ints[localX + 1 + (index + 1) * areaWidth];

                if (climate == 4)
                {
                    int northClimate = ints[localX + 1 + (index + 1 - 1) * areaWidth];
                    int eastClimate = ints[localX + 1 + 1 + (index + 1) * areaWidth];
                    int westClimate = ints[localX + 1 - 1 + (index + 1) * areaWidth];
                    int southClimate = ints[localX + 1 + (index + 1 + 1) * areaWidth];
                    boolean hasMediumNeighbor = northClimate == 2 || eastClimate == 2 || westClimate == 2 || southClimate == 2;
                    boolean hasWarmNeighbor = northClimate == 1 || eastClimate == 1 || westClimate == 1 || southClimate == 1;

                    if (hasWarmNeighbor || hasMediumNeighbor)
                    {
                        climate = 3;
                    }
                }

                intCache[localX + index * width] = climate;
            }
        }

        return intCache;
    }

    private int[] getIntsSpecial(int areaX, int areaY, int areaWidth, int areaHeight)
    {
        int[] ints = this.parent.getInts(areaX, areaY, areaWidth, areaHeight);
        int[] intCache = IntCache.getIntCache(areaWidth * areaHeight);

        for (int index = 0; index < areaHeight; index++)
        {
            for (int localX = 0; localX < areaWidth; localX++)
            {
                this.initChunkSeed(localX + areaX, index + areaY);
                int climate = ints[localX + index * areaWidth];

                if (climate != 0 && this.nextInt(13) == 0)
                {
                    climate |= 1 + this.nextInt(15) << 8 & 3840;
                }

                intCache[localX + index * areaWidth] = climate;
            }
        }

        return intCache;
    }

    public enum Mode
    {
        COOL_WARM,
        HEAT_ICE,
        SPECIAL;
    }
}
