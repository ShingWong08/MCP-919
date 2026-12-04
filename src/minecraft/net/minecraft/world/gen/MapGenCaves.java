package net.minecraft.world.gen;

import com.google.common.base.MoreObjects;
import java.util.Random;
import net.minecraft.block.BlockSand;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;

public class MapGenCaves extends MapGenBase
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

            if (!isRoom && currentStep == branchStep && width > 1.0F && maxSteps > 0)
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

                    for (int index = minLocalX; !hasWater && index < maxLocalX; index++)
                    {
                        for (int waterCheckZ = minLocalZ; !hasWater && waterCheckZ < maxLocalZ; waterCheckZ++)
                        {
                            for (int waterCheckY = maxY + 1; !hasWater && waterCheckY >= minY - 1; waterCheckY--)
                            {
                                if (waterCheckY >= 0 && waterCheckY < 256)
                                {
                                    IBlockState blockState = chunkPrimer.getBlockState(index, waterCheckY, waterCheckZ);

                                    if (blockState.getBlock() == Blocks.flowing_water || blockState.getBlock() == Blocks.water)
                                    {
                                        hasWater = true;
                                    }

                                    if (waterCheckY != minY - 1 && index != minLocalX && index != maxLocalX - 1 && waterCheckZ != minLocalZ && waterCheckZ != maxLocalZ - 1)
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
                                boolean foundTopBlock = false;

                                if (scaledOffsetX * scaledOffsetX + scaledOffsetZ * scaledOffsetZ < 1.0)
                                {
                                    for (int carveY = maxY; carveY > minY; carveY--)
                                    {
                                        double scaledOffsetY = (carveY - 1 + 0.5 - posY) / verticalRadius;

                                        if (scaledOffsetY > -0.7 && scaledOffsetX * scaledOffsetX + scaledOffsetY * scaledOffsetY + scaledOffsetZ * scaledOffsetZ < 1.0)
                                        {
                                            IBlockState currentState = chunkPrimer.getBlockState(carveX, carveY, carveZ);
                                            IBlockState stateAbove = MoreObjects.firstNonNull(
                                                                           chunkPrimer.getBlockState(carveX, carveY + 1, carveZ), Blocks.air.getDefaultState()
                                                                       );

                                            if (currentState.getBlock() == Blocks.grass || currentState.getBlock() == Blocks.mycelium)
                                            {
                                                foundTopBlock = true;
                                            }

                                            if (this.canReplaceBlock(currentState, stateAbove))
                                            {
                                                if (carveY - 1 < 10)
                                                {
                                                    chunkPrimer.setBlockState(carveX, carveY, carveZ, Blocks.lava.getDefaultState());
                                                }
                                                else
                                                {
                                                    chunkPrimer.setBlockState(carveX, carveY, carveZ, Blocks.air.getDefaultState());

                                                    if (stateAbove.getBlock() == Blocks.sand)
                                                    {
                                                        chunkPrimer.setBlockState(
                                                            carveX,
                                                            carveY + 1,
                                                            carveZ,
                                                            stateAbove.getValue(BlockSand.VARIANT) == BlockSand.EnumType.RED_SAND
                                                            ? Blocks.red_sandstone.getDefaultState()
                                                            : Blocks.sandstone.getDefaultState()
                                                        );
                                                    }

                                                    if (foundTopBlock && chunkPrimer.getBlockState(carveX, carveY - 1, carveZ).getBlock() == Blocks.dirt)
                                                    {
                                                        blockpos$mutableblockpos.set(carveX + chunkX * 16, 0, carveZ + chunkZ * 16);
                                                        chunkPrimer.setBlockState(
                                                            carveX,
                                                            carveY - 1,
                                                            carveZ,
                                                            this.worldObj.getBiomeGenForCoords(blockpos$mutableblockpos).topBlock.getBlock().getDefaultState()
                                                        );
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

            currentStep++;
        }
    }

    protected boolean canReplaceBlock(IBlockState blockState, IBlockState stateAbove)
    {
        if (blockState.getBlock() == Blocks.stone)
        {
            return true;
        }
        else if (blockState.getBlock() == Blocks.dirt)
        {
            return true;
        }
        else if (blockState.getBlock() == Blocks.grass)
        {
            return true;
        }
        else if (blockState.getBlock() == Blocks.hardened_clay)
        {
            return true;
        }
        else if (blockState.getBlock() == Blocks.stained_hardened_clay)
        {
            return true;
        }
        else if (blockState.getBlock() == Blocks.sandstone)
        {
            return true;
        }
        else if (blockState.getBlock() == Blocks.red_sandstone)
        {
            return true;
        }
        else if (blockState.getBlock() == Blocks.mycelium)
        {
            return true;
        }
        else
        {
            return blockState.getBlock() == Blocks.snow_layer
                   ? true
                   : (blockState.getBlock() == Blocks.sand || blockState.getBlock() == Blocks.gravel)
                   && stateAbove.getBlock().getMaterial() != Material.water;
        }
    }

    @Override
    protected void recursiveGenerate(World worldIn, int chunkX, int chunkZ, int originalX, int originalZ, ChunkPrimer chunkPrimerIn)
    {
        int caveCount = this.rand.nextInt(this.rand.nextInt(this.rand.nextInt(15) + 1) + 1);

        if (this.rand.nextInt(7) != 0)
        {
            caveCount = 0;
        }

        for (int index = 0; index < caveCount; index++)
        {
            double startX = chunkX * 16 + this.rand.nextInt(16);
            double startY = this.rand.nextInt(this.rand.nextInt(120) + 8);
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

                if (this.rand.nextInt(10) == 0)
                {
                    tunnelWidth *= this.rand.nextFloat() * this.rand.nextFloat() * 3.0F + 1.0F;
                }

                this.addTunnel(this.rand.nextLong(), originalX, originalZ, chunkPrimerIn, startX, startY, startZ, tunnelWidth, yaw, pitch, 0, 0, 1.0);
            }
        }
    }
}
