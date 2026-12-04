package net.minecraft.world.gen;

import java.util.Random;

public class NoiseGeneratorPerlin extends NoiseGenerator
{
    private NoiseGeneratorSimplex[] noiseLevels;
    private int levels;

    public NoiseGeneratorPerlin(Random seed, int levelsIn)
    {
        this.levels = levelsIn;
        this.noiseLevels = new NoiseGeneratorSimplex[levelsIn];

        for (int index = 0; index < levelsIn; index++)
        {
            this.noiseLevels[index] = new NoiseGeneratorSimplex(seed);
        }
    }

    public double getValue(double noiseX, double noiseZ)
    {
        double noiseSum = 0.0;
        double frequency = 1.0;

        for (int index = 0; index < this.levels; index++)
        {
            noiseSum += this.noiseLevels[index].getValue(noiseX * frequency, noiseZ * frequency) / frequency;
            frequency /= 2.0;
        }

        return noiseSum;
    }

    /**
     * Fills (or allocates) an array with layered simplex noise over a 2D region, using the default octave scale factor
     * of 0.5.
     */
    public double[] getRegion(
        double[] doubles,
        double startX,
        double startZ,
        int sizeX,
        int sizeZ,
        double scaleX,
        double scaleZ,
        double scaleFactor
    )
    {
        return this.getRegionWithOctaveFactor(doubles, startX, startZ, sizeX, sizeZ, scaleX, scaleZ, scaleFactor, 0.5);
    }

    /**
     * Fills (or allocates) an array with layered simplex noise over a 2D region, scaling coordinates and amplitude per
     * level by the given factors.
     */
    public double[] getRegionWithOctaveFactor(
        double[] doubles,
        double startX,
        double startZ,
        int sizeX,
        int sizeZ,
        double scaleX,
        double scaleZ,
        double scaleFactor,
        double octaveFactor
    )
    {
        if (doubles != null && doubles.length >= sizeX * sizeZ)
        {
            for (int index = 0; index < doubles.length; index++)
            {
                doubles[index] = 0.0;
            }
        }
        else
        {
            doubles = new double[sizeX * sizeZ];
        }

        double octaveScale = 1.0;
        double accumulatedScaleFactor = 1.0;

        for (int level = 0; level < this.levels; level++)
        {
            this.noiseLevels[level]
            .add(doubles, startX, startZ, sizeX, sizeZ, scaleX * accumulatedScaleFactor * octaveScale, scaleZ * accumulatedScaleFactor * octaveScale, 0.55 / octaveScale);
            accumulatedScaleFactor *= scaleFactor;
            octaveScale *= octaveFactor;
        }

        return doubles;
    }
}
