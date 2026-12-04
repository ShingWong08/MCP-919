package net.minecraft.world.gen.feature;

import com.google.common.base.Predicate;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockHelper;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class WorldGenMinable extends WorldGenerator
{
    private final IBlockState oreBlock;
    private final int numberOfBlocks;
    private final Predicate<IBlockState> predicate;

    public WorldGenMinable(IBlockState state, int blockCount)
    {
        this(state, blockCount, BlockHelper.forBlock(Blocks.stone));
    }

    public WorldGenMinable(IBlockState state, int blockCount, Predicate<IBlockState> predicate)
    {
        this.oreBlock = state;
        this.numberOfBlocks = blockCount;
        this.predicate = predicate;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        float veinAngle = rand.nextFloat() * (float) Math.PI;
        double startX = position.getX() + 8 + MathHelper.sin(veinAngle) * this.numberOfBlocks / 8.0F;
        double endX = position.getX() + 8 - MathHelper.sin(veinAngle) * this.numberOfBlocks / 8.0F;
        double startZ = position.getZ() + 8 + MathHelper.cos(veinAngle) * this.numberOfBlocks / 8.0F;
        double endZ = position.getZ() + 8 - MathHelper.cos(veinAngle) * this.numberOfBlocks / 8.0F;
        double startY = position.getY() + rand.nextInt(3) - 2;
        double endY = position.getY() + rand.nextInt(3) - 2;

        for (int index = 0; index < this.numberOfBlocks; index++)
        {
            float progress = (float)index / this.numberOfBlocks;
            double centerX = startX + (endX - startX) * progress;
            double centerY = startY + (endY - startY) * progress;
            double centerZ = startZ + (endZ - startZ) * progress;
            double sizeFactor = rand.nextDouble() * this.numberOfBlocks / 16.0;
            double horizontalDiameter = (MathHelper.sin((float) Math.PI * progress) + 1.0F) * sizeFactor + 1.0;
            double verticalDiameter = (MathHelper.sin((float) Math.PI * progress) + 1.0F) * sizeFactor + 1.0;
            int minX = MathHelper.floor_double(centerX - horizontalDiameter / 2.0);
            int minY = MathHelper.floor_double(centerY - verticalDiameter / 2.0);
            int minZ = MathHelper.floor_double(centerZ - horizontalDiameter / 2.0);
            int maxX = MathHelper.floor_double(centerX + horizontalDiameter / 2.0);
            int maxY = MathHelper.floor_double(centerY + verticalDiameter / 2.0);
            int maxZ = MathHelper.floor_double(centerZ + horizontalDiameter / 2.0);

            for (int blockX = minX; blockX <= maxX; blockX++)
            {
                double normalizedX = (blockX + 0.5 - centerX) / (horizontalDiameter / 2.0);

                if (normalizedX * normalizedX < 1.0)
                {
                    for (int blockY = minY; blockY <= maxY; blockY++)
                    {
                        double normalizedY = (blockY + 0.5 - centerY) / (verticalDiameter / 2.0);

                        if (normalizedX * normalizedX + normalizedY * normalizedY < 1.0)
                        {
                            for (int blockZ = minZ; blockZ <= maxZ; blockZ++)
                            {
                                double normalizedZ = (blockZ + 0.5 - centerZ) / (horizontalDiameter / 2.0);

                                if (normalizedX * normalizedX + normalizedY * normalizedY + normalizedZ * normalizedZ < 1.0)
                                {
                                    BlockPos blockPos = new BlockPos(blockX, blockY, blockZ);

                                    if (this.predicate.apply(worldIn.getBlockState(blockPos)))
                                    {
                                        worldIn.setBlockState(blockPos, this.oreBlock, 2);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return true;
    }
}
