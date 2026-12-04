package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class WorldGenIceSpike extends WorldGenerator
{
    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        while (worldIn.isAirBlock(position) && position.getY() > 2)
        {
            position = position.down();
        }

        if (worldIn.getBlockState(position).getBlock() != Blocks.snow)
        {
            return false;
        }

        position = position.up(rand.nextInt(4));
        int spikeHeight = rand.nextInt(4) + 7;
        int spikeRadius = spikeHeight / 4 + rand.nextInt(2);

        if (spikeRadius > 1 && rand.nextInt(60) == 0)
        {
            position = position.up(10 + rand.nextInt(30));
        }

        for (int index = 0; index < spikeHeight; index++)
        {
            float layerRadius = (1.0F - (float)index / spikeHeight) * spikeRadius;
            int layerExtent = MathHelper.ceiling_float_int(layerRadius);

            for (int offsetX = -layerExtent; offsetX <= layerExtent; offsetX++)
            {
                float distanceX = MathHelper.abs_int(offsetX) - 0.25F;

                for (int offsetZ = -layerExtent; offsetZ <= layerExtent; offsetZ++)
                {
                    float distanceZ = MathHelper.abs_int(offsetZ) - 0.25F;

                    if ((offsetX == 0 && offsetZ == 0 || !(distanceX * distanceX + distanceZ * distanceZ > layerRadius * layerRadius)) && (offsetX != -layerExtent && offsetX != layerExtent && offsetZ != -layerExtent && offsetZ != layerExtent || !(rand.nextFloat() > 0.75F)))
                    {
                        Block block = worldIn.getBlockState(position.add(offsetX, index, offsetZ)).getBlock();

                        if (block.getMaterial() == Material.air
                                || block == Blocks.dirt
                                || block == Blocks.snow
                                || block == Blocks.ice)
                        {
                            this.setBlockAndNotifyAdequately(worldIn, position.add(offsetX, index, offsetZ), Blocks.packed_ice.getDefaultState());
                        }

                        if (index != 0 && layerExtent > 1)
                        {
                            block = worldIn.getBlockState(position.add(offsetX, -index, offsetZ)).getBlock();

                            if (block.getMaterial() == Material.air
                                    || block == Blocks.dirt
                                    || block == Blocks.snow
                                    || block == Blocks.ice)
                            {
                                this.setBlockAndNotifyAdequately(worldIn, position.add(offsetX, -index, offsetZ), Blocks.packed_ice.getDefaultState());
                            }
                        }
                    }
                }
            }
        }

        int pillarRadius = spikeRadius - 1;

        if (pillarRadius < 0)
        {
            pillarRadius = 0;
        }
        else if (pillarRadius > 1)
        {
            pillarRadius = 1;
        }

        for (int pillarOffsetX = -pillarRadius; pillarOffsetX <= pillarRadius; pillarOffsetX++)
        {
            for (int pillarOffsetZ = -pillarRadius; pillarOffsetZ <= pillarRadius; pillarOffsetZ++)
            {
                BlockPos blockPos = position.add(pillarOffsetX, -1, pillarOffsetZ);
                int blocksUntilSkip = 50;

                if (Math.abs(pillarOffsetX) == 1 && Math.abs(pillarOffsetZ) == 1)
                {
                    blocksUntilSkip = rand.nextInt(5);
                }

                while (blockPos.getY() > 50)
                {
                    Block pillarBlock = worldIn.getBlockState(blockPos).getBlock();

                    if (pillarBlock.getMaterial() != Material.air
                            && pillarBlock != Blocks.dirt
                            && pillarBlock != Blocks.snow
                            && pillarBlock != Blocks.ice
                            && pillarBlock != Blocks.packed_ice)
                    {
                        break;
                    }

                    this.setBlockAndNotifyAdequately(worldIn, blockPos, Blocks.packed_ice.getDefaultState());
                    blockPos = blockPos.down();

                    if (--blocksUntilSkip <= 0)
                    {
                        blockPos = blockPos.down(rand.nextInt(5) + 1);
                        blocksUntilSkip = rand.nextInt(5);
                    }
                }
            }
        }

        return true;
    }
}
