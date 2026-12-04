package net.minecraft.world.gen;

import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;

public class MapGenCavesHell extends MapGenBase
{
    protected void addRoom(
        long seed, int chunkX, int chunkZ, ChunkPrimer chunkPrimer, double roomX, double roomY, double roomZ
    )
    {
        this.addTunnel(
            seed,
            chunkX,
            chunkZ,
            chunkPrimer,
            roomX,
            roomY,
            roomZ,
            1.0F + this.rand.nextFloat() * 6.0F,
            0.0F,
            0.0F,
            -1,
            -1,
            0.5
        );
    }

    protected void addTunnel(
        long seed,
        int chunkX,
        int chunkZ,
        ChunkPrimer chunkPrimer,
        double posX,
        double posY,
        double posZ,
        float width,
        float yaw,
        float pitch,
        int currentStep,
        int maxSteps,
        double verticalScale
    )
    {
        double chunkCenterX = chunkX * 16 + 8;
        double chunkCenterZ = chunkZ * 16 + 8;
        float yawChange = 0.0F;
        float pitchChange = 0.0F;
        Random random = new Random(seed);

        if (maxSteps <= 0)
        {
            int maxLength = this.range * 16 - 16;
            maxSteps = maxLength - random.nextInt(maxLength / 4);
        }

        boolean isRoom = false;

        if (currentStep == -1)
        {
            currentStep = maxSteps / 2;
            isRoom = true;
        }

        int branchStep = random.nextInt(maxSteps / 2) + maxSteps / 4;
        boolean keepsPitch = random.nextInt(6) == 0;

        while (currentStep < maxSteps)
        {
            double horizontalRadius = 1.5 + MathHelper.sin(currentStep * (float) Math.PI / maxSteps) * width * 1.0F;
            double verticalRadius = horizontalRadius * verticalScale;
            float pitchCos = MathHelper.cos(pitch);
            float pitchSin = MathHelper.sin(pitch);
            posX += MathHelper.cos(yaw) * pitchCos;
            posY += pitchSin;
            posZ += MathHelper.sin(yaw) * pitchCos;

            if (keepsPitch)
            {
                pitch *= 0.92F;
            }
            else
            {
                pitch *= 0.7F;
            }

            pitch += pitchChange * 0.1F;
            yaw += yawChange * 0.1F;
            pitchChange *= 0.9F;
            yawChange *= 0.75F;
            pitchChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            yawChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;

            if (!isRoom && currentStep == branchStep && width > 1.0F)
            {
                this.addTunnel(
                    random.nextLong(),
                    chunkX,
                    chunkZ,
                    chunkPrimer,
                    posX,
                    posY,
                    posZ,
                    random.nextFloat() * 0.5F + 0.5F,
                    yaw - (float)(Math.PI / 2),
                    pitch / 3.0F,
                    currentStep,
                    maxSteps,
                    1.0
                );
                this.addTunnel(
                    random.nextLong(),
                    chunkX,
                    chunkZ,
                    chunkPrimer,
                    posX,
                    posY,
                    posZ,
                    random.nextFloat() * 0.5F + 0.5F,
                    yaw + (float)(Math.PI / 2),
                    pitch / 3.0F,
                    currentStep,
                    maxSteps,
                    1.0
                );
                return;
            }

            if (isRoom || random.nextInt(4) != 0)
            {
                double distanceX = posX - chunkCenterX;
                double distanceZ = posZ - chunkCenterZ;
                double remainingSteps = maxSteps - currentStep;
                double maxDistance = width + 2.0F + 16.0F;

                if (distanceX * distanceX + distanceZ * distanceZ - remainingSteps * remainingSteps > maxDistance * maxDistance)
                {
                    return;
                }

                if (!(posX < chunkCenterX - 16.0 - horizontalRadius * 2.0)
                        && !(posZ < chunkCenterZ - 16.0 - horizontalRadius * 2.0)
                        && !(posX > chunkCenterX + 16.0 + horizontalRadius * 2.0)
                        && !(posZ > chunkCenterZ + 16.0 + horizontalRadius * 2.0))
                {
                    int minLocalX = MathHelper.floor_double(posX - horizontalRadius) - chunkX * 16 - 1;
                    int maxLocalX = MathHelper.floor_double(posX + horizontalRadius) - chunkX * 16 + 1;
                    int minY = MathHelper.floor_double(posY - verticalRadius) - 1;
                    int maxY = MathHelper.floor_double(posY + verticalRadius) + 1;
                    int minLocalZ = MathHelper.floor_double(posZ - horizontalRadius) - chunkZ * 16 - 1;
                    int maxLocalZ = MathHelper.floor_double(posZ + horizontalRadius) - chunkZ * 16 + 1;

                    if (minLocalX < 0)
                    {
                        minLocalX = 0;
                    }

                    if (maxLocalX > 16)
                    {
                        maxLocalX = 16;
                    }

                    if (minY < 1)
                    {
                        minY = 1;
                    }

                    if (maxY > 120)
                    {
                        maxY = 120;
                    }

                    if (minLocalZ < 0)
                    {
                        minLocalZ = 0;
                    }

                    if (maxLocalZ > 16)
                    {
                        maxLocalZ = 16;
                    }

                    boolean hasLava = false;

                    for (int index = minLocalX; !hasLava && index < maxLocalX; index++)
                    {
                        for (int lavaCheckZ = minLocalZ; !hasLava && lavaCheckZ < maxLocalZ; lavaCheckZ++)
                        {
                            for (int lavaCheckY = maxY + 1; !hasLava && lavaCheckY >= minY - 1; lavaCheckY--)
                            {
                                if (lavaCheckY >= 0 && lavaCheckY < 128)
                                {
                                    IBlockState blockState = chunkPrimer.getBlockState(index, lavaCheckY, lavaCheckZ);

                                    if (blockState.getBlock() == Blocks.flowing_lava || blockState.getBlock() == Blocks.lava)
                                    {
                                        hasLava = true;
                                    }

                                    if (lavaCheckY != minY - 1 && index != minLocalX && index != maxLocalX - 1 && lavaCheckZ != minLocalZ && lavaCheckZ != maxLocalZ - 1)
                                    {
                                        lavaCheckY = minY;
                                    }
                                }
                            }
                        }
                    }

                    if (!hasLava)
                    {
                        for (int carveX = minLocalX; carveX < maxLocalX; carveX++)
                        {
                            double scaledOffsetX = (carveX + chunkX * 16 + 0.5 - posX) / horizontalRadius;

                            for (int carveZ = minLocalZ; carveZ < maxLocalZ; carveZ++)
                            {
                                double scaledOffsetZ = (carveZ + chunkZ * 16 + 0.5 - posZ) / horizontalRadius;

                                for (int carveY = maxY; carveY > minY; carveY--)
                                {
                                    double scaledOffsetY = (carveY - 1 + 0.5 - posY) / verticalRadius;

                                    if (scaledOffsetY > -0.7 && scaledOffsetX * scaledOffsetX + scaledOffsetY * scaledOffsetY + scaledOffsetZ * scaledOffsetZ < 1.0)
                                    {
                                        IBlockState currentState = chunkPrimer.getBlockState(carveX, carveY, carveZ);

                                        if (currentState.getBlock() == Blocks.netherrack
                                                || currentState.getBlock() == Blocks.dirt
                                                || currentState.getBlock() == Blocks.grass)
                                        {
                                            chunkPrimer.setBlockState(carveX, carveY, carveZ, Blocks.air.getDefaultState());
                                        }
                                    }
                                }
                            }
                        }

                        if (isRoom)
                        {
                            break;
                        }
                    }
                }
            }

            currentStep++;
        }
    }

    @Override
    protected void recursiveGenerate(World worldIn, int chunkX, int chunkZ, int originalX, int originalZ, ChunkPrimer chunkPrimerIn)
    {
        int caveCount = this.rand.nextInt(this.rand.nextInt(this.rand.nextInt(10) + 1) + 1);

        if (this.rand.nextInt(5) != 0)
        {
            caveCount = 0;
        }

        for (int index = 0; index < caveCount; index++)
        {
            double startX = chunkX * 16 + this.rand.nextInt(16);
            double startY = this.rand.nextInt(128);
            double startZ = chunkZ * 16 + this.rand.nextInt(16);
            int tunnelCount = 1;

            if (this.rand.nextInt(4) == 0)
            {
                this.addRoom(this.rand.nextLong(), originalX, originalZ, chunkPrimerIn, startX, startY, startZ);
                tunnelCount += this.rand.nextInt(4);
            }

            for (int tunnelIndex = 0; tunnelIndex < tunnelCount; tunnelIndex++)
            {
                float yaw = this.rand.nextFloat() * (float) Math.PI * 2.0F;
                float pitch = (this.rand.nextFloat() - 0.5F) * 2.0F / 8.0F;
                float tunnelWidth = this.rand.nextFloat() * 2.0F + this.rand.nextFloat();
                this.addTunnel(this.rand.nextLong(), originalX, originalZ, chunkPrimerIn, startX, startY, startZ, tunnelWidth * 2.0F, yaw, pitch, 0, 0, 0.5);
            }
        }
    }
}
