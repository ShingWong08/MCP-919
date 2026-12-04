package net.minecraft.world.gen;

import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;

public class MapGenRavine extends MapGenBase
{
    private float[] rs = new float[1024];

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
        Random random = new Random(seed);
        double chunkCenterX = chunkX * 16 + 8;
        double chunkCenterZ = chunkZ * 16 + 8;
        float yawChange = 0.0F;
        float pitchChange = 0.0F;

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

        float layerWidthFactor = 1.0F;

        for (int index = 0; index < 256; index++)
        {
            if (index == 0 || random.nextInt(3) == 0)
            {
                layerWidthFactor = 1.0F + random.nextFloat() * random.nextFloat() * 1.0F;
            }

            this.rs[index] = layerWidthFactor * layerWidthFactor;
        }

        for (; currentStep < maxSteps; currentStep++)
        {
            double horizontalRadius = 1.5 + MathHelper.sin(currentStep * (float) Math.PI / maxSteps) * width * 1.0F;
            double verticalRadius = horizontalRadius * verticalScale;
            horizontalRadius *= random.nextFloat() * 0.25 + 0.75;
            verticalRadius *= random.nextFloat() * 0.25 + 0.75;
            float pitchCos = MathHelper.cos(pitch);
            float pitchSin = MathHelper.sin(pitch);
            posX += MathHelper.cos(yaw) * pitchCos;
            posY += pitchSin;
            posZ += MathHelper.sin(yaw) * pitchCos;
            pitch *= 0.7F;
            pitch += pitchChange * 0.05F;
            yaw += yawChange * 0.05F;
            pitchChange *= 0.8F;
            yawChange *= 0.5F;
            pitchChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            yawChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;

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

                    if (maxY > 248)
                    {
                        maxY = 248;
                    }

                    if (minLocalZ < 0)
                    {
                        minLocalZ = 0;
                    }

                    if (maxLocalZ > 16)
                    {
                        maxLocalZ = 16;
                    }

                    boolean hasWater = false;

                    for (int waterCheckX = minLocalX; !hasWater && waterCheckX < maxLocalX; waterCheckX++)
                    {
                        for (int waterCheckZ = minLocalZ; !hasWater && waterCheckZ < maxLocalZ; waterCheckZ++)
                        {
                            for (int waterCheckY = maxY + 1; !hasWater && waterCheckY >= minY - 1; waterCheckY--)
                            {
                                if (waterCheckY >= 0 && waterCheckY < 256)
                                {
                                    IBlockState blockState = chunkPrimer.getBlockState(waterCheckX, waterCheckY, waterCheckZ);

                                    if (blockState.getBlock() == Blocks.flowing_water || blockState.getBlock() == Blocks.water)
                                    {
                                        hasWater = true;
                                    }

                                    if (waterCheckY != minY - 1 && waterCheckX != minLocalX && waterCheckX != maxLocalX - 1 && waterCheckZ != minLocalZ && waterCheckZ != maxLocalZ - 1)
                                    {
                                        waterCheckY = minY;
                                    }
                                }
                            }
                        }
                    }

                    if (!hasWater)
                    {
                        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                        for (int carveX = minLocalX; carveX < maxLocalX; carveX++)
                        {
                            double scaledOffsetX = (carveX + chunkX * 16 + 0.5 - posX) / horizontalRadius;

                            for (int carveZ = minLocalZ; carveZ < maxLocalZ; carveZ++)
                            {
                                double scaledOffsetZ = (carveZ + chunkZ * 16 + 0.5 - posZ) / horizontalRadius;
                                boolean foundGrass = false;

                                if (scaledOffsetX * scaledOffsetX + scaledOffsetZ * scaledOffsetZ < 1.0)
                                {
                                    for (int carveY = maxY; carveY > minY; carveY--)
                                    {
                                        double scaledOffsetY = (carveY - 1 + 0.5 - posY) / verticalRadius;

                                        if ((scaledOffsetX * scaledOffsetX + scaledOffsetZ * scaledOffsetZ) * this.rs[carveY - 1] + scaledOffsetY * scaledOffsetY / 6.0 < 1.0)
                                        {
                                            IBlockState currentState = chunkPrimer.getBlockState(carveX, carveY, carveZ);

                                            if (currentState.getBlock() == Blocks.grass)
                                            {
                                                foundGrass = true;
                                            }

                                            if (currentState.getBlock() == Blocks.stone
                                                    || currentState.getBlock() == Blocks.dirt
                                                    || currentState.getBlock() == Blocks.grass)
                                            {
                                                if (carveY - 1 < 10)
                                                {
                                                    chunkPrimer.setBlockState(carveX, carveY, carveZ, Blocks.flowing_lava.getDefaultState());
                                                }
                                                else
                                                {
                                                    chunkPrimer.setBlockState(carveX, carveY, carveZ, Blocks.air.getDefaultState());

                                                    if (foundGrass && chunkPrimer.getBlockState(carveX, carveY - 1, carveZ).getBlock() == Blocks.dirt)
                                                    {
                                                        blockpos$mutableblockpos.set(carveX + chunkX * 16, 0, carveZ + chunkZ * 16);
                                                        chunkPrimer.setBlockState(carveX, carveY - 1, carveZ, this.worldObj.getBiomeGenForCoords(blockpos$mutableblockpos).topBlock);
                                                    }
                                                }
                                            }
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
        }
    }

    @Override
    protected void recursiveGenerate(World worldIn, int chunkX, int chunkZ, int originalX, int originalZ, ChunkPrimer chunkPrimerIn)
    {
        if (this.rand.nextInt(50) == 0)
        {
            double startX = chunkX * 16 + this.rand.nextInt(16);
            double startY = this.rand.nextInt(this.rand.nextInt(40) + 8) + 20;
            double startZ = chunkZ * 16 + this.rand.nextInt(16);
            int ravineCount = 1;

            for (int index = 0; index < ravineCount; index++)
            {
                float yaw = this.rand.nextFloat() * (float) Math.PI * 2.0F;
                float pitch = (this.rand.nextFloat() - 0.5F) * 2.0F / 8.0F;
                float ravineWidth = (this.rand.nextFloat() * 2.0F + this.rand.nextFloat()) * 2.0F;
                this.addTunnel(this.rand.nextLong(), originalX, originalZ, chunkPrimerIn, startX, startY, startZ, ravineWidth, yaw, pitch, 0, 0, 3.0);
            }
        }
    }
}
