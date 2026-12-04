package net.minecraft.world.gen;

import java.util.Random;

public class NoiseGeneratorImproved extends NoiseGenerator
{
    private int[] permutations = new int[512];
    public double xCoord;
    public double yCoord;
    public double zCoord;
    private static final double[] GRAD_X = new double[] {1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, -1.0, 0.0};
    private static final double[] GRAD_Y = new double[] {1.0, 1.0, -1.0, -1.0, 0.0, 0.0, 0.0, 0.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0};
    private static final double[] GRAD_Z = new double[] {0.0, 0.0, 0.0, 0.0, 1.0, 1.0, -1.0, -1.0, 1.0, 1.0, -1.0, -1.0, 0.0, 1.0, 0.0, -1.0};
    private static final double[] GRAD_2X = new double[] {1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, -1.0, 0.0};
    private static final double[] GRAD_2Z = new double[] {0.0, 0.0, 0.0, 0.0, 1.0, 1.0, -1.0, -1.0, 1.0, 1.0, -1.0, -1.0, 0.0, 1.0, 0.0, -1.0};

    public NoiseGeneratorImproved()
    {
        this(new Random());
    }

    public NoiseGeneratorImproved(Random rand)
    {
        this.xCoord = rand.nextDouble() * 256.0;
        this.yCoord = rand.nextDouble() * 256.0;
        this.zCoord = rand.nextDouble() * 256.0;
        int permIndex = 0;

        while (permIndex < 256)
        {
            this.permutations[permIndex] = permIndex++;
        }

        for (int index = 0; index < 256; index++)
        {
            int swapIndex = rand.nextInt(256 - index) + index;
            int swappedValue = this.permutations[index];
            this.permutations[index] = this.permutations[swapIndex];
            this.permutations[swapIndex] = swappedValue;
            this.permutations[index + 256] = this.permutations[index];
        }
    }

    public final double lerp(double delta, double start, double end)
    {
        return start + delta * (end - start);
    }

    public final double grad2(int hash, double offsetX, double offsetZ)
    {
        int gradientIndex = hash & 15;
        return GRAD_2X[gradientIndex] * offsetX + GRAD_2Z[gradientIndex] * offsetZ;
    }

    public final double grad(int hash, double offsetX, double offsetY, double offsetZ)
    {
        int gradientIndex = hash & 15;
        return GRAD_X[gradientIndex] * offsetX + GRAD_Y[gradientIndex] * offsetY + GRAD_Z[gradientIndex] * offsetZ;
    }

    public void populateNoiseArray(
        double[] noiseArray,
        double xOffset,
        double yOffset,
        double zOffset,
        int xSize,
        int ySize,
        int zSize,
        double xScale,
        double yScale,
        double zScale,
        double noiseScale
    )
    {
        if (ySize == 1)
        {
            int hashLowX = 0;
            int hashLowXZ = 0;
            int hashHighX = 0;
            int hashHighXZ = 0;
            double noiseLowZ = 0.0;
            double noiseHighZ = 0.0;
            int outputIndex = 0;
            double amplitude = 1.0 / noiseScale;

            for (int index = 0; index < xSize; index++)
            {
                double sampleX = xOffset + index * xScale + this.xCoord;
                int floorX = (int)sampleX;

                if (sampleX < floorX)
                {
                    floorX--;
                }

                int latticeX = floorX & 0xFF;
                sampleX -= floorX;
                double fadeX = sampleX * sampleX * sampleX * (sampleX * (sampleX * 6.0 - 15.0) + 10.0);

                for (int columnZ = 0; columnZ < zSize; columnZ++)
                {
                    double sampleZ = zOffset + columnZ * zScale + this.zCoord;
                    int floorZ = (int)sampleZ;

                    if (sampleZ < floorZ)
                    {
                        floorZ--;
                    }

                    int latticeZ = floorZ & 0xFF;
                    sampleZ -= floorZ;
                    double fadeZ = sampleZ * sampleZ * sampleZ * (sampleZ * (sampleZ * 6.0 - 15.0) + 10.0);
                    hashLowX = this.permutations[latticeX] + 0;
                    hashLowXZ = this.permutations[hashLowX] + latticeZ;
                    hashHighX = this.permutations[latticeX + 1] + 0;
                    hashHighXZ = this.permutations[hashHighX] + latticeZ;
                    noiseLowZ = this.lerp(fadeX, this.grad2(this.permutations[hashLowXZ], sampleX, sampleZ), this.grad(this.permutations[hashHighXZ], sampleX - 1.0, 0.0, sampleZ));
                    noiseHighZ = this.lerp(
                              fadeX,
                              this.grad(this.permutations[hashLowXZ + 1], sampleX, 0.0, sampleZ - 1.0),
                              this.grad(this.permutations[hashHighXZ + 1], sampleX - 1.0, 0.0, sampleZ - 1.0)
                          );
                    double planeNoise = this.lerp(fadeZ, noiseLowZ, noiseHighZ);
                    noiseArray[outputIndex++] += planeNoise * amplitude;
                }
            }
        }
        else
        {
            int arrayIndex = 0;
            double noiseAmplitude = 1.0 / noiseScale;
            int lastLatticeY = -1;
            int lowXHash = 0;
            int lowXLowYHash = 0;
            int lowXHighYHash = 0;
            int highXHash = 0;
            int highXLowYHash = 0;
            int highXHighYHash = 0;
            double lerpLowYLowZ = 0.0;
            double lerpHighYLowZ = 0.0;
            double lerpLowYHighZ = 0.0;
            double lerpHighYHighZ = 0.0;

            for (int xIndex = 0; xIndex < xSize; xIndex++)
            {
                double noiseX = xOffset + xIndex * xScale + this.xCoord;
                int noiseFloorX = (int)noiseX;

                if (noiseX < noiseFloorX)
                {
                    noiseFloorX--;
                }

                int noiseLatticeX = noiseFloorX & 0xFF;
                noiseX -= noiseFloorX;
                double noiseFadeX = noiseX * noiseX * noiseX * (noiseX * (noiseX * 6.0 - 15.0) + 10.0);

                for (int zIndex = 0; zIndex < zSize; zIndex++)
                {
                    double noiseZ = zOffset + zIndex * zScale + this.zCoord;
                    int noiseFloorZ = (int)noiseZ;

                    if (noiseZ < noiseFloorZ)
                    {
                        noiseFloorZ--;
                    }

                    int noiseLatticeZ = noiseFloorZ & 0xFF;
                    noiseZ -= noiseFloorZ;
                    double noiseFadeZ = noiseZ * noiseZ * noiseZ * (noiseZ * (noiseZ * 6.0 - 15.0) + 10.0);

                    for (int yIndex = 0; yIndex < ySize; yIndex++)
                    {
                        double noiseY = yOffset + yIndex * yScale + this.yCoord;
                        int noiseFloorY = (int)noiseY;

                        if (noiseY < noiseFloorY)
                        {
                            noiseFloorY--;
                        }

                        int noiseLatticeY = noiseFloorY & 0xFF;
                        noiseY -= noiseFloorY;
                        double noiseFadeY = noiseY * noiseY * noiseY * (noiseY * (noiseY * 6.0 - 15.0) + 10.0);

                        if (yIndex == 0 || noiseLatticeY != lastLatticeY)
                        {
                            lastLatticeY = noiseLatticeY;
                            lowXHash = this.permutations[noiseLatticeX] + noiseLatticeY;
                            lowXLowYHash = this.permutations[lowXHash] + noiseLatticeZ;
                            lowXHighYHash = this.permutations[lowXHash + 1] + noiseLatticeZ;
                            highXHash = this.permutations[noiseLatticeX + 1] + noiseLatticeY;
                            highXLowYHash = this.permutations[highXHash] + noiseLatticeZ;
                            highXHighYHash = this.permutations[highXHash + 1] + noiseLatticeZ;
                            lerpLowYLowZ = this.lerp(
                                     noiseFadeX, this.grad(this.permutations[lowXLowYHash], noiseX, noiseY, noiseZ), this.grad(this.permutations[highXLowYHash], noiseX - 1.0, noiseY, noiseZ)
                                 );
                            lerpHighYLowZ = this.lerp(
                                     noiseFadeX, this.grad(this.permutations[lowXHighYHash], noiseX, noiseY - 1.0, noiseZ), this.grad(this.permutations[highXHighYHash], noiseX - 1.0, noiseY - 1.0, noiseZ)
                                 );
                            lerpLowYHighZ = this.lerp(
                                     noiseFadeX,
                                     this.grad(this.permutations[lowXLowYHash + 1], noiseX, noiseY, noiseZ - 1.0),
                                     this.grad(this.permutations[highXLowYHash + 1], noiseX - 1.0, noiseY, noiseZ - 1.0)
                                 );
                            lerpHighYHighZ = this.lerp(
                                     noiseFadeX,
                                     this.grad(this.permutations[lowXHighYHash + 1], noiseX, noiseY - 1.0, noiseZ - 1.0),
                                     this.grad(this.permutations[highXHighYHash + 1], noiseX - 1.0, noiseY - 1.0, noiseZ - 1.0)
                                 );
                        }

                        double lerpLowZ = this.lerp(noiseFadeY, lerpLowYLowZ, lerpHighYLowZ);
                        double lerpHighZ = this.lerp(noiseFadeY, lerpLowYHighZ, lerpHighYHighZ);
                        double noiseValue = this.lerp(noiseFadeZ, lerpLowZ, lerpHighZ);
                        noiseArray[arrayIndex++] += noiseValue * noiseAmplitude;
                    }
                }
            }
        }
    }
}
