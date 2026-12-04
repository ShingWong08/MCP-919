package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenForest extends WorldGenAbstractTree
{
    private static final IBlockState LOG = Blocks.log
        .getDefaultState()
        .withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.BIRCH);
    private static final IBlockState LEAF = Blocks.leaves
        .getDefaultState()
        .withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.BIRCH)
        .withProperty(BlockOldLeaf.CHECK_DECAY, false);
    private boolean useExtraRandomHeight;

    public WorldGenForest(boolean notify, boolean useExtraRandomHeightIn)
    {
        super(notify);
        this.useExtraRandomHeight = useExtraRandomHeightIn;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int treeHeight = rand.nextInt(3) + 5;

        if (this.useExtraRandomHeight)
        {
            treeHeight += rand.nextInt(7);
        }

        boolean hasSpace = true;

        if (position.getY() >= 1 && position.getY() + treeHeight + 1 <= 256)
        {
            for (int index = position.getY(); index <= position.getY() + 1 + treeHeight; index++)
            {
                int checkRadius = 1;

                if (index == position.getY())
                {
                    checkRadius = 0;
                }

                if (index >= position.getY() + 1 + treeHeight - 2)
                {
                    checkRadius = 2;
                }

                BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                for (int checkX = position.getX() - checkRadius; checkX <= position.getX() + checkRadius && hasSpace; checkX++)
                {
                    for (int checkZ = position.getZ() - checkRadius; checkZ <= position.getZ() + checkRadius && hasSpace; checkZ++)
                    {
                        if (index < 0 || index >= 256)
                        {
                            hasSpace = false;
                        }
                        else if (!this.canGrowInto(worldIn.getBlockState(blockpos$mutableblockpos.set(checkX, index, checkZ)).getBlock()))
                        {
                            hasSpace = false;
                        }
                    }
                }
            }

            if (!hasSpace)
            {
                return false;
            }

            Block groundBlock = worldIn.getBlockState(position.down()).getBlock();

            if ((groundBlock == Blocks.grass || groundBlock == Blocks.dirt || groundBlock == Blocks.farmland)
                    && position.getY() < 256 - treeHeight - 1)
            {
                this.setDirtAt(worldIn, position.down());

                for (int leafY = position.getY() - 3 + treeHeight; leafY <= position.getY() + treeHeight; leafY++)
                {
                    int layerOffsetFromTop = leafY - (position.getY() + treeHeight);
                    int leafRadius = 1 - layerOffsetFromTop / 2;

                    for (int leafX = position.getX() - leafRadius; leafX <= position.getX() + leafRadius; leafX++)
                    {
                        int leafOffsetX = leafX - position.getX();

                        for (int leafZ = position.getZ() - leafRadius; leafZ <= position.getZ() + leafRadius; leafZ++)
                        {
                            int leafOffsetZ = leafZ - position.getZ();

                            if (Math.abs(leafOffsetX) != leafRadius || Math.abs(leafOffsetZ) != leafRadius || rand.nextInt(2) != 0 && layerOffsetFromTop != 0)
                            {
                                BlockPos blockPos = new BlockPos(leafX, leafY, leafZ);
                                Block block = worldIn.getBlockState(blockPos).getBlock();

                                if (block.getMaterial() == Material.air || block.getMaterial() == Material.leaves)
                                {
                                    this.setBlockAndNotifyAdequately(worldIn, blockPos, LEAF);
                                }
                            }
                        }
                    }
                }

                for (int trunkLevel = 0; trunkLevel < treeHeight; trunkLevel++)
                {
                    Block trunkBlock = worldIn.getBlockState(position.up(trunkLevel)).getBlock();

                    if (trunkBlock.getMaterial() == Material.air || trunkBlock.getMaterial() == Material.leaves)
                    {
                        this.setBlockAndNotifyAdequately(worldIn, position.up(trunkLevel), LOG);
                    }
                }

                return true;
            }
            else
            {
                return false;
            }
        }
        else
        {
            return false;
        }
    }
}
