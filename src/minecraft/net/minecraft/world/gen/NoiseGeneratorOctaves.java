package net.minecraft.world.gen;

import java.util.Random;
import net.minecraft.util.MathHelper;

public class NoiseGeneratorOctaves extends NoiseGenerator
{
    private NoiseGeneratorImproved[] generatorCollection;
    private int octaves;

    public NoiseGeneratorOctaves(Random seed, int octavesIn)
    {
        this.octaves = octavesIn;
        this.generatorCollection = new NoiseGeneratorImproved[octavesIn];

        for (int index = 0; index < octavesIn; index++)
        {
            this.generatorCollection[index] = new NoiseGeneratorImproved(seed);
        }
    }

    public double[] generateNoiseOctaves(
        double[] noiseArray,
        int xOffset,
        int yOffset,
        int zOffset,
        int xSize,
        int ySize,
        int zSize,
        double xScale,
        double yScale,
        double zScale
    )
    {
        if (noiseArray == null)
        {
            noiseArray = new double[xSize * ySize * zSize];
        }
        else
        {
            for (int index = 0; index < noiseArray.length; index++)
            {
                noiseArray[index] = 0.0;
            }
        }

        double noiseScale = 1.0;

        for (int octave = 0; octave < this.octaves; octave++)
        {
            double octaveX = xOffset * noiseScale * xScale;
            double octaveY = yOffset * noiseScale * yScale;
            double octaveZ = zOffset * noiseScale * zScale;
            long floorX = MathHelper.floor_double_long(octaveX);
            long floorZ = MathHelper.floor_double_long(octaveZ);
            octaveX -= floorX;
            octaveZ -= floorZ;
            floorX %= 16777216L;
            floorZ %= 16777216L;
            octaveX += floorX;
            octaveZ += floorZ;
            this.generatorCollection[octave]
            .populateNoiseArray(noiseArray, octaveX, octaveY, octaveZ, xSize, ySize, zSize, xScale * noiseScale, yScale * noiseScale, zScale * noiseScale, noiseScale);
            noiseScale /= 2.0;
        }

        return noiseArray;
    }

    public double[] generateNoiseOctaves(
        double[] noiseArray, int xOffset, int zOffset, int xSize, int zSize, double xScale, double zScale, double unusedScale
    )
    {
        return this.generateNoiseOctaves(noiseArray, xOffset, 10, zOffset, xSize, 1, zSize, xScale, 1.0, zScale);
    }
}
