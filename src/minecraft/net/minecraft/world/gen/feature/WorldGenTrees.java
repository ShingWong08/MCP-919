package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockVine;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class WorldGenTrees extends WorldGenAbstractTree
{
    private static final IBlockState DEFAULT_TRUNK = Blocks.log.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.OAK);
    private static final IBlockState DEFAULT_LEAF = Blocks.leaves
        .getDefaultState()
        .withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.OAK)
        .withProperty(BlockLeaves.CHECK_DECAY, false);
    private final int minTreeHeight;
    private final boolean vinesGrow;
    private final IBlockState metaWood;
    private final IBlockState metaLeaves;

    public WorldGenTrees(boolean notify)
    {
        this(notify, 4, DEFAULT_TRUNK, DEFAULT_LEAF, false);
    }

    public WorldGenTrees(boolean notify, int minTreeHeightIn, IBlockState woodMeta, IBlockState blockState, boolean growVines)
    {
        super(notify);
        this.minTreeHeight = minTreeHeightIn;
        this.metaWood = woodMeta;
        this.metaLeaves = blockState;
        this.vinesGrow = growVines;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int treeHeight = rand.nextInt(3) + this.minTreeHeight;
        boolean canGrow = true;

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

                for (int checkX = position.getX() - checkRadius; checkX <= position.getX() + checkRadius && canGrow; checkX++)
                {
                    for (int checkZ = position.getZ() - checkRadius; checkZ <= position.getZ() + checkRadius && canGrow; checkZ++)
                    {
                        if (index < 0 || index >= 256)
                        {
                            canGrow = false;
                        }
                        else if (!this.canGrowInto(worldIn.getBlockState(blockpos$mutableblockpos.set(checkX, index, checkZ)).getBlock()))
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
                int canopyDepth = 3;
                int baseLeafRadius = 0;

                for (int leafY = position.getY() - canopyDepth + treeHeight; leafY <= position.getY() + treeHeight; leafY++)
                {
                    int layerOffsetFromTop = leafY - (position.getY() + treeHeight);
                    int leafRadius = baseLeafRadius + 1 - layerOffsetFromTop / 2;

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

                                if (block.getMaterial() == Material.air
                                        || block.getMaterial() == Material.leaves
                                        || block.getMaterial() == Material.vine)
                                {
                                    this.setBlockAndNotifyAdequately(worldIn, blockPos, this.metaLeaves);
                                }
                            }
                        }
                    }
                }

                for (int trunkLayer = 0; trunkLayer < treeHeight; trunkLayer++)
                {
                    Block existingBlock = worldIn.getBlockState(position.up(trunkLayer)).getBlock();

                    if (existingBlock.getMaterial() == Material.air
                            || existingBlock.getMaterial() == Material.leaves
                            || existingBlock.getMaterial() == Material.vine)
                    {
                        this.setBlockAndNotifyAdequately(worldIn, position.up(trunkLayer), this.metaWood);

                        if (this.vinesGrow && trunkLayer > 0)
                        {
                            if (rand.nextInt(3) > 0 && worldIn.isAirBlock(position.add(-1, trunkLayer, 0)))
                            {
                                this.addVine(worldIn, position.add(-1, trunkLayer, 0), BlockVine.EAST);
                            }

                            if (rand.nextInt(3) > 0 && worldIn.isAirBlock(position.add(1, trunkLayer, 0)))
                            {
                                this.addVine(worldIn, position.add(1, trunkLayer, 0), BlockVine.WEST);
                            }

                            if (rand.nextInt(3) > 0 && worldIn.isAirBlock(position.add(0, trunkLayer, -1)))
                            {
                                this.addVine(worldIn, position.add(0, trunkLayer, -1), BlockVine.SOUTH);
                            }

                            if (rand.nextInt(3) > 0 && worldIn.isAirBlock(position.add(0, trunkLayer, 1)))
                            {
                                this.addVine(worldIn, position.add(0, trunkLayer, 1), BlockVine.NORTH);
                            }
                        }
                    }
                }

                if (this.vinesGrow)
                {
                    for (int vineLeafY = position.getY() - 3 + treeHeight; vineLeafY <= position.getY() + treeHeight; vineLeafY++)
                    {
                        int vineLayerOffsetFromTop = vineLeafY - (position.getY() + treeHeight);
                        int vineSearchRadius = 2 - vineLayerOffsetFromTop / 2;
                        BlockPos.MutableBlockPos blockpos$mutableblockpos1 = new BlockPos.MutableBlockPos();

                        for (int vineLeafX = position.getX() - vineSearchRadius; vineLeafX <= position.getX() + vineSearchRadius; vineLeafX++)
                        {
                            for (int vineLeafZ = position.getZ() - vineSearchRadius; vineLeafZ <= position.getZ() + vineSearchRadius; vineLeafZ++)
                            {
                                blockpos$mutableblockpos1.set(vineLeafX, vineLeafY, vineLeafZ);

                                if (worldIn.getBlockState(blockpos$mutableblockpos1).getBlock().getMaterial() == Material.leaves)
                                {
                                    BlockPos westPos = blockpos$mutableblockpos1.west();
                                    BlockPos eastPos = blockpos$mutableblockpos1.east();
                                    BlockPos northPos = blockpos$mutableblockpos1.north();
                                    BlockPos southPos = blockpos$mutableblockpos1.south();

                                    if (rand.nextInt(4) == 0 && worldIn.getBlockState(westPos).getBlock().getMaterial() == Material.air)
                                    {
                                        this.addHangingVine(worldIn, westPos, BlockVine.EAST);
                                    }

                                    if (rand.nextInt(4) == 0 && worldIn.getBlockState(eastPos).getBlock().getMaterial() == Material.air)
                                    {
                                        this.addHangingVine(worldIn, eastPos, BlockVine.WEST);
                                    }

                                    if (rand.nextInt(4) == 0 && worldIn.getBlockState(northPos).getBlock().getMaterial() == Material.air)
                                    {
                                        this.addHangingVine(worldIn, northPos, BlockVine.SOUTH);
                                    }

                                    if (rand.nextInt(4) == 0 && worldIn.getBlockState(southPos).getBlock().getMaterial() == Material.air)
                                    {
                                        this.addHangingVine(worldIn, southPos, BlockVine.NORTH);
                                    }
                                }
                            }
                        }
                    }

                    if (rand.nextInt(5) == 0 && treeHeight > 5)
                    {
                        for (int cocoaLayer = 0; cocoaLayer < 2; cocoaLayer++)
                        {
                            for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
                            {
                                if (rand.nextInt(4 - cocoaLayer) == 0)
                                {
                                    EnumFacing opposite = facing.getOpposite();
                                    this.placeCocoa(
                                        worldIn,
                                        rand.nextInt(3),
                                        position.add(opposite.getFrontOffsetX(), treeHeight - 5 + cocoaLayer, opposite.getFrontOffsetZ()),
                                        facing
                                    );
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

    private void placeCocoa(World worldIn, int value, BlockPos pos, EnumFacing side)
    {
        this.setBlockAndNotifyAdequately(
            worldIn,
            pos,
            Blocks.cocoa.getDefaultState().withProperty(BlockCocoa.AGE, value).withProperty(BlockCocoa.FACING, side)
        );
    }

    private void addVine(World worldIn, BlockPos pos, PropertyBool prop)
    {
        this.setBlockAndNotifyAdequately(worldIn, pos, Blocks.vine.getDefaultState().withProperty(prop, true));
    }

    private void addHangingVine(World worldIn, BlockPos pos, PropertyBool prop)
    {
        this.addVine(worldIn, pos, prop);
        int remainingLength = 4;

        for (BlockPos blockPos = pos.down();
                worldIn.getBlockState(blockPos).getBlock().getMaterial() == Material.air && remainingLength > 0;
                remainingLength--
            )
        {
            this.addVine(worldIn, blockPos, prop);
            blockPos = blockPos.down();
        }
    }
}
