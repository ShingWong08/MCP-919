package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenSpikes extends WorldGenerator
{
    private Block baseBlockRequired;

    public WorldGenSpikes(Block block)
    {
        this.baseBlockRequired = block;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        if (worldIn.isAirBlock(position) && worldIn.getBlockState(position.down()).getBlock() == this.baseBlockRequired)
        {
            int spikeHeight = rand.nextInt(32) + 6;
            int spikeRadius = rand.nextInt(4) + 1;
            BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

            for (int index = position.getX() - spikeRadius; index <= position.getX() + spikeRadius; index++)
            {
                for (int baseZ = position.getZ() - spikeRadius; baseZ <= position.getZ() + spikeRadius; baseZ++)
                {
                    int baseOffsetX = index - position.getX();
                    int baseOffsetZ = baseZ - position.getZ();

                    if (baseOffsetX * baseOffsetX + baseOffsetZ * baseOffsetZ <= spikeRadius * spikeRadius + 1
                            && worldIn.getBlockState(blockpos$mutableblockpos.set(index, position.getY() - 1, baseZ)).getBlock()
                            != this.baseBlockRequired)
                    {
                        return false;
                    }
                }
            }

            for (int columnY = position.getY(); columnY < position.getY() + spikeHeight && columnY < 256; columnY++)
            {
                for (int columnX = position.getX() - spikeRadius; columnX <= position.getX() + spikeRadius; columnX++)
                {
                    for (int columnZ = position.getZ() - spikeRadius; columnZ <= position.getZ() + spikeRadius; columnZ++)
                    {
                        int columnOffsetX = columnX - position.getX();
                        int columnOffsetZ = columnZ - position.getZ();

                        if (columnOffsetX * columnOffsetX + columnOffsetZ * columnOffsetZ <= spikeRadius * spikeRadius + 1)
                        {
                            worldIn.setBlockState(new BlockPos(columnX, columnY, columnZ), Blocks.obsidian.getDefaultState(), 2);
                        }
                    }
                }
            }

            Entity entity = new EntityEnderCrystal(worldIn);
            entity.setLocationAndAngles(
                position.getX() + 0.5F, position.getY() + spikeHeight, position.getZ() + 0.5F, rand.nextFloat() * 360.0F, 0.0F
            );
            worldIn.spawnEntityInWorld(entity);
            worldIn.setBlockState(position.up(spikeHeight), Blocks.bedrock.getDefaultState(), 2);
            return true;
        }
        else
        {
            return false;
        }
    }
}
