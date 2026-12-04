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

public class WorldGenCanopyTree extends WorldGenAbstractTree
{
    private static final IBlockState DARK_OAK_LOG = Blocks.log2
        .getDefaultState()
        .withProperty(BlockNewLog.VARIANT, BlockPlanks.EnumType.DARK_OAK);
    private static final IBlockState DARK_OAK_LEAVES = Blocks.leaves2
        .getDefaultState()
        .withProperty(BlockNewLeaf.VARIANT, BlockPlanks.EnumType.DARK_OAK)
        .withProperty(BlockLeaves.CHECK_DECAY, false);

    public WorldGenCanopyTree(boolean notify)
    {
        super(notify);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int height = rand.nextInt(3) + rand.nextInt(2) + 6;
        int x = position.getX();
        int y = position.getY();
        int z = position.getZ();

        if (y >= 1 && y + height + 1 < 256)
        {
            BlockPos blockPos = position.down();
            Block block = worldIn.getBlockState(blockPos).getBlock();

            if (block != Blocks.grass && block != Blocks.dirt)
            {
                return false;
            }

            if (!this.placeTreeOfHeight(worldIn, position, height))
            {
                return false;
            }

            this.setDirtAt(worldIn, blockPos);
            this.setDirtAt(worldIn, blockPos.east());
            this.setDirtAt(worldIn, blockPos.south());
            this.setDirtAt(worldIn, blockPos.south().east());
            EnumFacing facing = EnumFacing.Plane.HORIZONTAL.random(rand);
            int bendStartHeight = height - rand.nextInt(4);
            int remainingBendSteps = 2 - rand.nextInt(3);
            int trunkX = x;
            int trunkZ = z;
            int canopyY = y + height - 1;

            for (int index = 0; index < height; index++)
            {
                if (index >= bendStartHeight && remainingBendSteps > 0)
                {
                    trunkX += facing.getFrontOffsetX();
                    trunkZ += facing.getFrontOffsetZ();
                    remainingBendSteps--;
                }

                int logY = y + index;
                BlockPos logPos = new BlockPos(trunkX, logY, trunkZ);
                Material material = worldIn.getBlockState(logPos).getBlock().getMaterial();

                if (material == Material.air || material == Material.leaves)
                {
                    this.placeLogAt(worldIn, logPos);
                    this.placeLogAt(worldIn, logPos.east());
                    this.placeLogAt(worldIn, logPos.south());
                    this.placeLogAt(worldIn, logPos.east().south());
                }
            }

            for (int leafOffsetX = -2; leafOffsetX <= 0; leafOffsetX++)
            {
                for (int leafOffsetZ = -2; leafOffsetZ <= 0; leafOffsetZ++)
                {
                    int belowCanopyOffset = -1;
                    this.placeLeafAt(worldIn, trunkX + leafOffsetX, canopyY + belowCanopyOffset, trunkZ + leafOffsetZ);
                    this.placeLeafAt(worldIn, 1 + trunkX - leafOffsetX, canopyY + belowCanopyOffset, trunkZ + leafOffsetZ);
                    this.placeLeafAt(worldIn, trunkX + leafOffsetX, canopyY + belowCanopyOffset, 1 + trunkZ - leafOffsetZ);
                    this.placeLeafAt(worldIn, 1 + trunkX - leafOffsetX, canopyY + belowCanopyOffset, 1 + trunkZ - leafOffsetZ);

                    if ((leafOffsetX > -2 || leafOffsetZ > -1) && (leafOffsetX != -1 || leafOffsetZ != -2))
                    {
                        int aboveCanopyOffset = 1;
                        this.placeLeafAt(worldIn, trunkX + leafOffsetX, canopyY + aboveCanopyOffset, trunkZ + leafOffsetZ);
                        this.placeLeafAt(worldIn, 1 + trunkX - leafOffsetX, canopyY + aboveCanopyOffset, trunkZ + leafOffsetZ);
                        this.placeLeafAt(worldIn, trunkX + leafOffsetX, canopyY + aboveCanopyOffset, 1 + trunkZ - leafOffsetZ);
                        this.placeLeafAt(worldIn, 1 + trunkX - leafOffsetX, canopyY + aboveCanopyOffset, 1 + trunkZ - leafOffsetZ);
                    }
                }
            }

            if (rand.nextBoolean())
            {
                this.placeLeafAt(worldIn, trunkX, canopyY + 2, trunkZ);
                this.placeLeafAt(worldIn, trunkX + 1, canopyY + 2, trunkZ);
                this.placeLeafAt(worldIn, trunkX + 1, canopyY + 2, trunkZ + 1);
                this.placeLeafAt(worldIn, trunkX, canopyY + 2, trunkZ + 1);
            }

            for (int canopyOffsetX = -3; canopyOffsetX <= 4; canopyOffsetX++)
            {
                for (int canopyOffsetZ = -3; canopyOffsetZ <= 4; canopyOffsetZ++)
                {
                    if ((canopyOffsetX != -3 || canopyOffsetZ != -3) && (canopyOffsetX != -3 || canopyOffsetZ != 4) && (canopyOffsetX != 4 || canopyOffsetZ != -3) && (canopyOffsetX != 4 || canopyOffsetZ != 4) && (Math.abs(canopyOffsetX) < 3 || Math.abs(canopyOffsetZ) < 3))
                    {
                        this.placeLeafAt(worldIn, trunkX + canopyOffsetX, canopyY, trunkZ + canopyOffsetZ);
                    }
                }
            }

            for (int branchOffsetX = -1; branchOffsetX <= 2; branchOffsetX++)
            {
                for (int branchOffsetZ = -1; branchOffsetZ <= 2; branchOffsetZ++)
                {
                    if ((branchOffsetX < 0 || branchOffsetX > 1 || branchOffsetZ < 0 || branchOffsetZ > 1) && rand.nextInt(3) <= 0)
                    {
                        int hangingLogLength = rand.nextInt(3) + 2;

                        for (int hangingLogIndex = 0; hangingLogIndex < hangingLogLength; hangingLogIndex++)
                        {
                            this.placeLogAt(worldIn, new BlockPos(x + branchOffsetX, canopyY - hangingLogIndex - 1, z + branchOffsetZ));
                        }

                        for (int smallLeafOffsetX = -1; smallLeafOffsetX <= 1; smallLeafOffsetX++)
                        {
                            for (int smallLeafOffsetZ = -1; smallLeafOffsetZ <= 1; smallLeafOffsetZ++)
                            {
                                this.placeLeafAt(worldIn, trunkX + branchOffsetX + smallLeafOffsetX, canopyY, trunkZ + branchOffsetZ + smallLeafOffsetZ);
                            }
                        }

                        for (int wideLeafOffsetX = -2; wideLeafOffsetX <= 2; wideLeafOffsetX++)
                        {
                            for (int wideLeafOffsetZ = -2; wideLeafOffsetZ <= 2; wideLeafOffsetZ++)
                            {
                                if (Math.abs(wideLeafOffsetX) != 2 || Math.abs(wideLeafOffsetZ) != 2)
                                {
                                    this.placeLeafAt(worldIn, trunkX + branchOffsetX + wideLeafOffsetX, canopyY - 1, trunkZ + branchOffsetZ + wideLeafOffsetZ);
                                }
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

    private boolean placeTreeOfHeight(World worldIn, BlockPos pos, int height)
    {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = 0; index <= height + 1; index++)
        {
            int checkRadius = 1;

            if (index == 0)
            {
                checkRadius = 0;
            }

            if (index >= height - 1)
            {
                checkRadius = 2;
            }

            for (int checkOffsetX = -checkRadius; checkOffsetX <= checkRadius; checkOffsetX++)
            {
                for (int checkOffsetZ = -checkRadius; checkOffsetZ <= checkRadius; checkOffsetZ++)
                {
                    if (!this.canGrowInto(worldIn.getBlockState(blockpos$mutableblockpos.set(x + checkOffsetX, y + index, z + checkOffsetZ)).getBlock()))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private void placeLogAt(World worldIn, BlockPos pos)
    {
        if (this.canGrowInto(worldIn.getBlockState(pos).getBlock()))
        {
            this.setBlockAndNotifyAdequately(worldIn, pos, DARK_OAK_LOG);
        }
    }

    private void placeLeafAt(World worldIn, int x, int y, int z)
    {
        BlockPos blockPos = new BlockPos(x, y, z);
        Block block = worldIn.getBlockState(blockPos).getBlock();

        if (block.getMaterial() == Material.air)
        {
            this.setBlockAndNotifyAdequately(worldIn, blockPos, DARK_OAK_LEAVES);
        }
    }
}
