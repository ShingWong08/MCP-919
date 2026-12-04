package net.minecraft.world.gen;

import java.util.Random;

public class NoiseGeneratorSimplex
{
    private static int[][] grad3 = new int[][]
    {
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1}, {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}
    };
    public static final double SQRT_3 = Math.sqrt(3.0);
    private int[] p = new int[512];
    public double xo;
    public double yo;
    public double zo;
    private static final double F2 = 0.5 * (SQRT_3 - 1.0);
    private static final double G2 = (3.0 - SQRT_3) / 6.0;

    public NoiseGeneratorSimplex()
    {
        this(new Random());
    }

    public NoiseGeneratorSimplex(Random seed)
    {
        this.xo = seed.nextDouble() * 256.0;
        this.yo = seed.nextDouble() * 256.0;
        this.zo = seed.nextDouble() * 256.0;
        int permIndex = 0;

        while (permIndex < 256)
        {
            this.p[permIndex] = permIndex++;
        }

        for (int index = 0; index < 256; index++)
        {
            int swapIndex = seed.nextInt(256 - index) + index;
            int swappedValue = this.p[index];
            this.p[index] = this.p[swapIndex];
            this.p[swapIndex] = swappedValue;
            this.p[index + 256] = this.p[index];
        }
    }

    private static int fastFloor(double value)
    {
        return value > 0.0 ? (int)value : (int)value - 1;
    }

    private static double dot(int[] ints, double deltaX, double deltaY)
    {
        return ints[0] * deltaX + ints[1] * deltaY;
    }

    public double getValue(double x, double y)
    {
        double skewFactor = 0.5 * (SQRT_3 - 1.0);
        double skew = (x + y) * skewFactor;
        int cellX = fastFloor(x + skew);
        int cellY = fastFloor(y + skew);
        double unskewFactor = (3.0 - SQRT_3) / 6.0;
        double unskew = (cellX + cellY) * unskewFactor;
        double cellOriginX = cellX - unskew;
        double cellOriginY = cellY - unskew;
        double originOffsetX = x - cellOriginX;
        double originOffsetY = y - cellOriginY;
        int middleCornerX;
        int middleCornerY;

        if (originOffsetX > originOffsetY)
        {
            middleCornerX = 1;
            middleCornerY = 0;
        }
        else
        {
            middleCornerX = 0;
            middleCornerY = 1;
        }

        double middleOffsetX = originOffsetX - middleCornerX + unskewFactor;
        double middleOffsetY = originOffsetY - middleCornerY + unskewFactor;
        double farOffsetX = originOffsetX - 1.0 + 2.0 * unskewFactor;
        double farOffsetY = originOffsetY - 1.0 + 2.0 * unskewFactor;
        int wrappedCellX = cellX & 0xFF;
        int wrappedCellY = cellY & 0xFF;
        int originGradientIndex = this.p[wrappedCellX + this.p[wrappedCellY]] % 12;
        int middleGradientIndex = this.p[wrappedCellX + middleCornerX + this.p[wrappedCellY + middleCornerY]] % 12;
        int farGradientIndex = this.p[wrappedCellX + 1 + this.p[wrappedCellY + 1]] % 12;
        double originFalloff = 0.5 - originOffsetX * originOffsetX - originOffsetY * originOffsetY;
        double originContribution;

        if (originFalloff < 0.0)
        {
            originContribution = 0.0;
        }
        else
        {
            originFalloff *= originFalloff;
            originContribution = originFalloff * originFalloff * dot(grad3[originGradientIndex], originOffsetX, originOffsetY);
        }

        double middleFalloff = 0.5 - middleOffsetX * middleOffsetX - middleOffsetY * middleOffsetY;
        double middleContribution;

        if (middleFalloff < 0.0)
        {
            middleContribution = 0.0;
        }
        else
        {
            middleFalloff *= middleFalloff;
            middleContribution = middleFalloff * middleFalloff * dot(grad3[middleGradientIndex], middleOffsetX, middleOffsetY);
        }

        double farFalloff = 0.5 - farOffsetX * farOffsetX - farOffsetY * farOffsetY;
        double farContribution;

        if (farFalloff < 0.0)
        {
            farContribution = 0.0;
        }
        else
        {
            farFalloff *= farFalloff;
            farContribution = farFalloff * farFalloff * dot(grad3[farGradientIndex], farOffsetX, farOffsetY);
        }

        return 70.0 * (originContribution + middleContribution + farContribution);
    }

    public void add(
        double[] doubles,
        double startX,
        double startY,
        int sizeX,
        int sizeY,
        double scaleX,
        double scaleY,
        double amplitude
    )
    {
        int outputIndex = 0;

        for (int index = 0; index < sizeY; index++)
        {
            double sampleY = (startY + index) * scaleY + this.yo;

            for (int xIndex = 0; xIndex < sizeX; xIndex++)
            {
                double sampleX = (startX + xIndex) * scaleX + this.xo;
                double skew = (sampleX + sampleY) * F2;
                int cellX = fastFloor(sampleX + skew);
                int cellY = fastFloor(sampleY + skew);
                double unskew = (cellX + cellY) * G2;
                double cellOriginX = cellX - unskew;
                double cellOriginY = cellY - unskew;
                double originOffsetX = sampleX - cellOriginX;
                double originOffsetY = sampleY - cellOriginY;
                int middleCornerX;
                int middleCornerY;

                if (originOffsetX > originOffsetY)
                {
                    middleCornerX = 1;
                    middleCornerY = 0;
                }
                else
                {
                    middleCornerX = 0;
                    middleCornerY = 1;
                }

                double middleOffsetX = originOffsetX - middleCornerX + G2;
                double middleOffsetY = originOffsetY - middleCornerY + G2;
                double farOffsetX = originOffsetX - 1.0 + 2.0 * G2;
                double farOffsetY = originOffsetY - 1.0 + 2.0 * G2;
                int wrappedCellX = cellX & 0xFF;
                int wrappedCellY = cellY & 0xFF;
                int originGradientIndex = this.p[wrappedCellX + this.p[wrappedCellY]] % 12;
                int middleGradientIndex = this.p[wrappedCellX + middleCornerX + this.p[wrappedCellY + middleCornerY]] % 12;
                int farGradientIndex = this.p[wrappedCellX + 1 + this.p[wrappedCellY + 1]] % 12;
                double originFalloff = 0.5 - originOffsetX * originOffsetX - originOffsetY * originOffsetY;
                double originContribution;

                if (originFalloff < 0.0)
                {
                    originContribution = 0.0;
                }
                else
                {
                    originFalloff *= originFalloff;
                    originContribution = originFalloff * originFalloff * dot(grad3[originGradientIndex], originOffsetX, originOffsetY);
                }

                double middleFalloff = 0.5 - middleOffsetX * middleOffsetX - middleOffsetY * middleOffsetY;
                double middleContribution;

                if (middleFalloff < 0.0)
                {
                    middleContribution = 0.0;
                }
                else
                {
                    middleFalloff *= middleFalloff;
                    middleContribution = middleFalloff * middleFalloff * dot(grad3[middleGradientIndex], middleOffsetX, middleOffsetY);
                }

                double farFalloff = 0.5 - farOffsetX * farOffsetX - farOffsetY * farOffsetY;
                double farContribution;

                if (farFalloff < 0.0)
                {
                    farContribution = 0.0;
                }
                else
                {
                    farFalloff *= farFalloff;
                    farContribution = farFalloff * farFalloff * dot(grad3[farGradientIndex], farOffsetX, farOffsetY);
                }

                doubles[outputIndex++] += 70.0 * (originContribution + middleContribution + farContribution) * amplitude;
            }
        }
    }
}
