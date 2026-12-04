package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenTaiga2 extends WorldGenAbstractTree
{
    private static final IBlockState TRUNK = Blocks.log
        .getDefaultState()
        .withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.SPRUCE);
    private static final IBlockState LEAF = Blocks.leaves
        .getDefaultState()
        .withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.SPRUCE)
        .withProperty(BlockLeaves.CHECK_DECAY, false);

    public WorldGenTaiga2(boolean notify)
    {
        super(notify);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int treeHeight = rand.nextInt(4) + 6;
        int bareTrunkHeight = 1 + rand.nextInt(2);
        int leafSectionHeight = treeHeight - bareTrunkHeight;
        int maxLeafRadius = 2 + rand.nextInt(2);
        boolean canGrow = true;

        if (position.getY() >= 1 && position.getY() + treeHeight + 1 <= 256)
        {
            for (int index = position.getY(); index <= position.getY() + 1 + treeHeight && canGrow; index++)
            {
                int checkRadius = 1;

                if (index - position.getY() < bareTrunkHeight)
                {
                    checkRadius = 0;
                }
                else
                {
                    checkRadius = maxLeafRadius;
                }

                BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                for (int checkX = position.getX() - checkRadius; checkX <= position.getX() + checkRadius && canGrow; checkX++)
                {
                    for (int checkZ = position.getZ() - checkRadius; checkZ <= position.getZ() + checkRadius && canGrow; checkZ++)
                    {
                        if (index >= 0 && index < 256)
                        {
                            Block block = worldIn.getBlockState(blockpos$mutableblockpos.set(checkX, index, checkZ)).getBlock();

                            if (block.getMaterial() != Material.air && block.getMaterial() != Material.leaves)
                            {
                                canGrow = false;
                            }
                        }
                        else
                        {
                            canGrow = false;
                        }
                    }
                }
            }

            if (!canGrow)
            {
                return false;
            }

            Block groundBlock = worldIn.getBlockState(position.down()).getBlock();

            if ((groundBlock == Blocks.grass || groundBlock == Blocks.dirt || groundBlock == Blocks.farmland)
                    && position.getY() < 256 - treeHeight - 1)
            {
                this.setDirtAt(worldIn, position.down());
                int leafRadius = rand.nextInt(2);
                int layerMaxRadius = 1;
                int resetLeafRadius = 0;

                for (int leafLayer = 0; leafLayer <= leafSectionHeight; leafLayer++)
                {
                    int y = position.getY() + treeHeight - leafLayer;

                    for (int leafX = position.getX() - leafRadius; leafX <= position.getX() + leafRadius; leafX++)
                    {
                        int leafOffsetX = leafX - position.getX();

                        for (int leafZ = position.getZ() - leafRadius; leafZ <= position.getZ() + leafRadius; leafZ++)
                        {
                            int leafOffsetZ = leafZ - position.getZ();

                            if (Math.abs(leafOffsetX) != leafRadius || Math.abs(leafOffsetZ) != leafRadius || leafRadius <= 0)
                            {
                                BlockPos blockPos = new BlockPos(leafX, y, leafZ);

                                if (!worldIn.getBlockState(blockPos).getBlock().isFullBlock())
                                {
                                    this.setBlockAndNotifyAdequately(worldIn, blockPos, LEAF);
                                }
                            }
                        }
                    }

                    if (leafRadius >= layerMaxRadius)
                    {
                        leafRadius = resetLeafRadius;
                        resetLeafRadius = 1;

                        if (++layerMaxRadius > maxLeafRadius)
                        {
                            layerMaxRadius = maxLeafRadius;
                        }
                    }
                    else
                    {
                        leafRadius++;
                    }
                }

                int trunkTopGap = rand.nextInt(3);

                for (int trunkLayer = 0; trunkLayer < treeHeight - trunkTopGap; trunkLayer++)
                {
                    Block existingBlock = worldIn.getBlockState(position.up(trunkLayer)).getBlock();

                    if (existingBlock.getMaterial() == Material.air || existingBlock.getMaterial() == Material.leaves)
                    {
                        this.setBlockAndNotifyAdequately(worldIn, position.up(trunkLayer), TRUNK);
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
