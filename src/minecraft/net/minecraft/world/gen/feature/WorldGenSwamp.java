package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockVine;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenSwamp extends WorldGenAbstractTree
{
    private static final IBlockState TRUNK = Blocks.log.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.OAK);
    private static final IBlockState LEAF = Blocks.leaves
        .getDefaultState()
        .withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.OAK)
        .withProperty(BlockOldLeaf.CHECK_DECAY, false);

    public WorldGenSwamp()
    {
        super(false);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int treeHeight = rand.nextInt(4) + 5;

        while (worldIn.getBlockState(position.down()).getBlock().getMaterial() == Material.water)
        {
            position = position.down();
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
                    checkRadius = 3;
                }

                BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                for (int checkX = position.getX() - checkRadius; checkX <= position.getX() + checkRadius && hasSpace; checkX++)
                {
                    for (int checkZ = position.getZ() - checkRadius; checkZ <= position.getZ() + checkRadius && hasSpace; checkZ++)
                    {
                        if (index >= 0 && index < 256)
                        {
                            Block block = worldIn.getBlockState(blockpos$mutableblockpos.set(checkX, index, checkZ)).getBlock();

                            if (block.getMaterial() != Material.air && block.getMaterial() != Material.leaves)
                            {
                                if (block != Blocks.water && block != Blocks.flowing_water)
                                {
                                    hasSpace = false;
                                }
                                else if (index > position.getY())
                                {
                                    hasSpace = false;
                                }
                            }
                        }
                        else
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

            if ((groundBlock == Blocks.grass || groundBlock == Blocks.dirt) && position.getY() < 256 - treeHeight - 1)
            {
                this.setDirtAt(worldIn, position.down());

                for (int leafY = position.getY() - 3 + treeHeight; leafY <= position.getY() + treeHeight; leafY++)
                {
                    int layerOffsetFromTop = leafY - (position.getY() + treeHeight);
                    int leafRadius = 2 - layerOffsetFromTop / 2;

                    for (int leafX = position.getX() - leafRadius; leafX <= position.getX() + leafRadius; leafX++)
                    {
                        int leafOffsetX = leafX - position.getX();

                        for (int leafZ = position.getZ() - leafRadius; leafZ <= position.getZ() + leafRadius; leafZ++)
                        {
                            int leafOffsetZ = leafZ - position.getZ();

                            if (Math.abs(leafOffsetX) != leafRadius || Math.abs(leafOffsetZ) != leafRadius || rand.nextInt(2) != 0 && layerOffsetFromTop != 0)
                            {
                                BlockPos blockPos = new BlockPos(leafX, leafY, leafZ);

                                if (!worldIn.getBlockState(blockPos).getBlock().isFullBlock())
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

                    if (trunkBlock.getMaterial() == Material.air
                            || trunkBlock.getMaterial() == Material.leaves
                            || trunkBlock == Blocks.flowing_water
                            || trunkBlock == Blocks.water)
                    {
                        this.setBlockAndNotifyAdequately(worldIn, position.up(trunkLevel), TRUNK);
                    }
                }

                for (int vineLayerY = position.getY() - 3 + treeHeight; vineLayerY <= position.getY() + treeHeight; vineLayerY++)
                {
                    int vineLayerOffsetFromTop = vineLayerY - (position.getY() + treeHeight);
                    int vineLayerRadius = 2 - vineLayerOffsetFromTop / 2;
                    BlockPos.MutableBlockPos blockpos$mutableblockpos1 = new BlockPos.MutableBlockPos();

                    for (int vineCheckX = position.getX() - vineLayerRadius; vineCheckX <= position.getX() + vineLayerRadius; vineCheckX++)
                    {
                        for (int vineCheckZ = position.getZ() - vineLayerRadius; vineCheckZ <= position.getZ() + vineLayerRadius; vineCheckZ++)
                        {
                            blockpos$mutableblockpos1.set(vineCheckX, vineLayerY, vineCheckZ);

                            if (worldIn.getBlockState(blockpos$mutableblockpos1).getBlock().getMaterial() == Material.leaves)
                            {
                                BlockPos westPos = blockpos$mutableblockpos1.west();
                                BlockPos eastPos = blockpos$mutableblockpos1.east();
                                BlockPos northPos = blockpos$mutableblockpos1.north();
                                BlockPos southPos = blockpos$mutableblockpos1.south();

                                if (rand.nextInt(4) == 0 && worldIn.getBlockState(westPos).getBlock().getMaterial() == Material.air)
                                {
                                    this.addVine(worldIn, westPos, BlockVine.EAST);
                                }

                                if (rand.nextInt(4) == 0 && worldIn.getBlockState(eastPos).getBlock().getMaterial() == Material.air)
                                {
                                    this.addVine(worldIn, eastPos, BlockVine.WEST);
                                }

                                if (rand.nextInt(4) == 0 && worldIn.getBlockState(northPos).getBlock().getMaterial() == Material.air)
                                {
                                    this.addVine(worldIn, northPos, BlockVine.SOUTH);
                                }

                                if (rand.nextInt(4) == 0 && worldIn.getBlockState(southPos).getBlock().getMaterial() == Material.air)
                                {
                                    this.addVine(worldIn, southPos, BlockVine.NORTH);
                                }
                            }
                        }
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

    private void addVine(World worldIn, BlockPos pos, PropertyBool prop)
    {
        IBlockState blockState = Blocks.vine.getDefaultState().withProperty(prop, true);
        this.setBlockAndNotifyAdequately(worldIn, pos, blockState);
        int remainingLength = 4;

        for (BlockPos blockPos = pos.down();
                worldIn.getBlockState(blockPos).getBlock().getMaterial() == Material.air && remainingLength > 0;
                remainingLength--
            )
        {
            this.setBlockAndNotifyAdequately(worldIn, blockPos, blockState);
            blockPos = blockPos.down();
        }
    }
}
