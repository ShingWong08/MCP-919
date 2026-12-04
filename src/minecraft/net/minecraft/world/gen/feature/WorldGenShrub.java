package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenShrub extends WorldGenTrees
{
    private final IBlockState leavesMetadata;
    private final IBlockState woodMetadata;

    public WorldGenShrub(IBlockState blockState, IBlockState leavesState)
    {
        super(false);
        this.woodMetadata = blockState;
        this.leavesMetadata = leavesState;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        Block block;

        while (
            (
                (block = worldIn.getBlockState(position).getBlock()).getMaterial() == Material.air
                || block.getMaterial() == Material.leaves
            )
            && position.getY() > 0
        )
        {
            position = position.down();
        }

        Block groundBlock = worldIn.getBlockState(position).getBlock();

        if (groundBlock == Blocks.dirt || groundBlock == Blocks.grass)
        {
            position = position.up();
            this.setBlockAndNotifyAdequately(worldIn, position, this.woodMetadata);

            for (int index = position.getY(); index <= position.getY() + 2; index++)
            {
                int layerHeight = index - position.getY();
                int layerRadius = 2 - layerHeight;

                for (int leafX = position.getX() - layerRadius; leafX <= position.getX() + layerRadius; leafX++)
                {
                    int leafOffsetX = leafX - position.getX();

                    for (int leafZ = position.getZ() - layerRadius; leafZ <= position.getZ() + layerRadius; leafZ++)
                    {
                        int leafOffsetZ = leafZ - position.getZ();

                        if (Math.abs(leafOffsetX) != layerRadius || Math.abs(leafOffsetZ) != layerRadius || rand.nextInt(2) != 0)
                        {
                            BlockPos blockPos = new BlockPos(leafX, index, leafZ);

                            if (!worldIn.getBlockState(blockPos).getBlock().isFullBlock())
                            {
                                this.setBlockAndNotifyAdequately(worldIn, blockPos, this.leavesMetadata);
                            }
                        }
                    }
                }
            }
        }

        return true;
    }
}
