package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockNewLeaf;
import net.minecraft.block.BlockNewLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class WorldGenSavannaTree extends WorldGenAbstractTree
{
    private static final IBlockState TRUNK = Blocks.log2
        .getDefaultState()
        .withProperty(BlockNewLog.VARIANT, BlockPlanks.EnumType.ACACIA);
    private static final IBlockState LEAF = Blocks.leaves2
        .getDefaultState()
        .withProperty(BlockNewLeaf.VARIANT, BlockPlanks.EnumType.ACACIA)
        .withProperty(BlockLeaves.CHECK_DECAY, false);

    public WorldGenSavannaTree(boolean doBlockNotify)
    {
        super(doBlockNotify);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int treeHeight = rand.nextInt(3) + rand.nextInt(3) + 5;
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

            Block block = worldIn.getBlockState(position.down()).getBlock();

            if ((block == Blocks.grass || block == Blocks.dirt) && position.getY() < 256 - treeHeight - 1)
            {
                this.setDirtAt(worldIn, position.down());
                EnumFacing facing = EnumFacing.Plane.HORIZONTAL.random(rand);
                int bendStartHeight = treeHeight - rand.nextInt(4) - 1;
                int remainingBendSteps = 3 - rand.nextInt(3);
                int x = position.getX();
                int z = position.getZ();
                int y = 0;

                for (int trunkLevel = 0; trunkLevel < treeHeight; trunkLevel++)
                {
                    int logY = position.getY() + trunkLevel;

                    if (trunkLevel >= bendStartHeight && remainingBendSteps > 0)
                    {
                        x += facing.getFrontOffsetX();
                        z += facing.getFrontOffsetZ();
                        remainingBendSteps--;
                    }

                    BlockPos blockPos = new BlockPos(x, logY, z);
                    Material material = worldIn.getBlockState(blockPos).getBlock().getMaterial();

                    if (material == Material.air || material == Material.leaves)
                    {
                        this.placeLogAt(worldIn, blockPos);
                        y = logY;
                    }
                }

                BlockPos canopyCenter = new BlockPos(x, y, z);

                for (int canopyOffsetX = -3; canopyOffsetX <= 3; canopyOffsetX++)
                {
                    for (int canopyOffsetZ = -3; canopyOffsetZ <= 3; canopyOffsetZ++)
                    {
                        if (Math.abs(canopyOffsetX) != 3 || Math.abs(canopyOffsetZ) != 3)
                        {
                            this.placeLeafAt(worldIn, canopyCenter.add(canopyOffsetX, 0, canopyOffsetZ));
                        }
                    }
                }

                canopyCenter = canopyCenter.up();

                for (int topLeafOffsetX = -1; topLeafOffsetX <= 1; topLeafOffsetX++)
                {
                    for (int topLeafOffsetZ = -1; topLeafOffsetZ <= 1; topLeafOffsetZ++)
                    {
                        this.placeLeafAt(worldIn, canopyCenter.add(topLeafOffsetX, 0, topLeafOffsetZ));
                    }
                }

                this.placeLeafAt(worldIn, canopyCenter.east(2));
                this.placeLeafAt(worldIn, canopyCenter.west(2));
                this.placeLeafAt(worldIn, canopyCenter.south(2));
                this.placeLeafAt(worldIn, canopyCenter.north(2));
                x = position.getX();
                z = position.getZ();
                EnumFacing branchFacing = EnumFacing.Plane.HORIZONTAL.random(rand);

                if (branchFacing != facing)
                {
                    int branchStartHeight = bendStartHeight - rand.nextInt(2) - 1;
                    int remainingBranchLength = 1 + rand.nextInt(3);
                    y = 0;

                    for (int branchLevel = branchStartHeight; branchLevel < treeHeight && remainingBranchLength > 0; remainingBranchLength--)
                    {
                        if (branchLevel >= 1)
                        {
                            int branchLogY = position.getY() + branchLevel;
                            x += branchFacing.getFrontOffsetX();
                            z += branchFacing.getFrontOffsetZ();
                            BlockPos branchLogPos = new BlockPos(x, branchLogY, z);
                            Material branchMaterial = worldIn.getBlockState(branchLogPos).getBlock().getMaterial();

                            if (branchMaterial == Material.air || branchMaterial == Material.leaves)
                            {
                                this.placeLogAt(worldIn, branchLogPos);
                                y = branchLogY;
                            }
                        }

                        branchLevel++;
                    }

                    if (y > 0)
                    {
                        BlockPos branchCanopyCenter = new BlockPos(x, y, z);

                        for (int branchCanopyOffsetX = -2; branchCanopyOffsetX <= 2; branchCanopyOffsetX++)
                        {
                            for (int branchCanopyOffsetZ = -2; branchCanopyOffsetZ <= 2; branchCanopyOffsetZ++)
                            {
                                if (Math.abs(branchCanopyOffsetX) != 2 || Math.abs(branchCanopyOffsetZ) != 2)
                                {
                                    this.placeLeafAt(worldIn, branchCanopyCenter.add(branchCanopyOffsetX, 0, branchCanopyOffsetZ));
                                }
                            }
                        }

                        branchCanopyCenter = branchCanopyCenter.up();

                        for (int branchTopLeafOffsetX = -1; branchTopLeafOffsetX <= 1; branchTopLeafOffsetX++)
                        {
                            for (int branchTopLeafOffsetZ = -1; branchTopLeafOffsetZ <= 1; branchTopLeafOffsetZ++)
                            {
                                this.placeLeafAt(worldIn, branchCanopyCenter.add(branchTopLeafOffsetX, 0, branchTopLeafOffsetZ));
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

    private void placeLogAt(World worldIn, BlockPos pos)
    {
        this.setBlockAndNotifyAdequately(worldIn, pos, TRUNK);
    }

    private void placeLeafAt(World worldIn, BlockPos pos)
    {
        Material material = worldIn.getBlockState(pos).getBlock().getMaterial();

        if (material == Material.air || material == Material.leaves)
        {
            this.setBlockAndNotifyAdequately(worldIn, pos, LEAF);
        }
    }
}
