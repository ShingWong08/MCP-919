package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.BlockVine;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class WorldGenMegaJungle extends WorldGenHugeTrees
{
    public WorldGenMegaJungle(boolean notify, int baseHeightIn, int extraRandomHeightIn, IBlockState woodMetadataIn, IBlockState blockState)
    {
        super(notify, baseHeightIn, extraRandomHeightIn, woodMetadataIn, blockState);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int height = this.getHeight(rand);

        if (!this.ensureGrowable(worldIn, rand, position, height))
        {
            return false;
        }

        this.createCrown(worldIn, position.up(height), 2);

        for (int index = position.getY() + height - 2 - rand.nextInt(4); index > position.getY() + height / 2; index -= 2 + rand.nextInt(4))
        {
            float branchAngle = rand.nextFloat() * (float) Math.PI * 2.0F;
            int x = position.getX() + (int)(0.5F + MathHelper.cos(branchAngle) * 4.0F);
            int z = position.getZ() + (int)(0.5F + MathHelper.sin(branchAngle) * 4.0F);

            for (int branchStep = 0; branchStep < 5; branchStep++)
            {
                x = position.getX() + (int)(1.5F + MathHelper.cos(branchAngle) * branchStep);
                z = position.getZ() + (int)(1.5F + MathHelper.sin(branchAngle) * branchStep);
                this.setBlockAndNotifyAdequately(worldIn, new BlockPos(x, index - 3 + branchStep / 2, z), this.woodMetadata);
            }

            int leafLayerCount = 1 + rand.nextInt(2);
            int branchTipY = index;

            for (int leafY = branchTipY - leafLayerCount; leafY <= branchTipY; leafY++)
            {
                int layerOffset = leafY - branchTipY;
                this.growLeavesLayer(worldIn, new BlockPos(x, leafY, z), 1 - layerOffset);
            }
        }

        for (int trunkLevel = 0; trunkLevel < height; trunkLevel++)
        {
            BlockPos blockPos = position.up(trunkLevel);

            if (this.canGrowInto(worldIn.getBlockState(blockPos).getBlock()))
            {
                this.setBlockAndNotifyAdequately(worldIn, blockPos, this.woodMetadata);

                if (trunkLevel > 0)
                {
                    this.placeVine(worldIn, rand, blockPos.west(), BlockVine.EAST);
                    this.placeVine(worldIn, rand, blockPos.north(), BlockVine.SOUTH);
                }
            }

            if (trunkLevel < height - 1)
            {
                BlockPos eastLogPos = blockPos.east();

                if (this.canGrowInto(worldIn.getBlockState(eastLogPos).getBlock()))
                {
                    this.setBlockAndNotifyAdequately(worldIn, eastLogPos, this.woodMetadata);

                    if (trunkLevel > 0)
                    {
                        this.placeVine(worldIn, rand, eastLogPos.east(), BlockVine.WEST);
                        this.placeVine(worldIn, rand, eastLogPos.north(), BlockVine.SOUTH);
                    }
                }

                BlockPos southEastLogPos = blockPos.south().east();

                if (this.canGrowInto(worldIn.getBlockState(southEastLogPos).getBlock()))
                {
                    this.setBlockAndNotifyAdequately(worldIn, southEastLogPos, this.woodMetadata);

                    if (trunkLevel > 0)
                    {
                        this.placeVine(worldIn, rand, southEastLogPos.east(), BlockVine.WEST);
                        this.placeVine(worldIn, rand, southEastLogPos.south(), BlockVine.NORTH);
                    }
                }

                BlockPos southLogPos = blockPos.south();

                if (this.canGrowInto(worldIn.getBlockState(southLogPos).getBlock()))
                {
                    this.setBlockAndNotifyAdequately(worldIn, southLogPos, this.woodMetadata);

                    if (trunkLevel > 0)
                    {
                        this.placeVine(worldIn, rand, southLogPos.west(), BlockVine.EAST);
                        this.placeVine(worldIn, rand, southLogPos.south(), BlockVine.NORTH);
                    }
                }
            }
        }

        return true;
    }

    private void placeVine(World world, Random random, BlockPos blockPos, PropertyBool propertyBool)
    {
        if (random.nextInt(3) > 0 && world.isAirBlock(blockPos))
        {
            this.setBlockAndNotifyAdequately(world, blockPos, Blocks.vine.getDefaultState().withProperty(propertyBool, true));
        }
    }

    private void createCrown(World worldIn, BlockPos blockPos, int crownWidth)
    {
        int crownDepth = 2;

        for (int index = -crownDepth; index <= 0; index++)
        {
            this.growLeavesLayerStrict(worldIn, blockPos.up(index), crownWidth + 1 - index);
        }
    }
}
