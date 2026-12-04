package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class WorldGenMegaPineTree extends WorldGenHugeTrees
{
    private static final IBlockState TRUNK = Blocks.log
        .getDefaultState()
        .withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.SPRUCE);
    private static final IBlockState LEAF = Blocks.leaves
        .getDefaultState()
        .withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.SPRUCE)
        .withProperty(BlockLeaves.CHECK_DECAY, false);
    private static final IBlockState PODZOL = Blocks.dirt.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.PODZOL);
    private boolean useBaseHeight;

    public WorldGenMegaPineTree(boolean notify, boolean useBaseHeight)
    {
        super(notify, 13, 15, TRUNK, LEAF);
        this.useBaseHeight = useBaseHeight;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int height = this.getHeight(rand);

        if (!this.ensureGrowable(worldIn, rand, position, height))
        {
            return false;
        }

        this.createCrown(worldIn, position.getX(), position.getZ(), position.getY() + height, 0, rand);

        for (int index = 0; index < height; index++)
        {
            Block block = worldIn.getBlockState(position.up(index)).getBlock();

            if (block.getMaterial() == Material.air || block.getMaterial() == Material.leaves)
            {
                this.setBlockAndNotifyAdequately(worldIn, position.up(index), this.woodMetadata);
            }

            if (index < height - 1)
            {
                block = worldIn.getBlockState(position.add(1, index, 0)).getBlock();

                if (block.getMaterial() == Material.air || block.getMaterial() == Material.leaves)
                {
                    this.setBlockAndNotifyAdequately(worldIn, position.add(1, index, 0), this.woodMetadata);
                }

                block = worldIn.getBlockState(position.add(1, index, 1)).getBlock();

                if (block.getMaterial() == Material.air || block.getMaterial() == Material.leaves)
                {
                    this.setBlockAndNotifyAdequately(worldIn, position.add(1, index, 1), this.woodMetadata);
                }

                block = worldIn.getBlockState(position.add(0, index, 1)).getBlock();

                if (block.getMaterial() == Material.air || block.getMaterial() == Material.leaves)
                {
                    this.setBlockAndNotifyAdequately(worldIn, position.add(0, index, 1), this.woodMetadata);
                }
            }
        }

        return true;
    }

    private void createCrown(World worldIn, int x, int z, int y, int baseRadius, Random rand)
    {
        int crownHeight = rand.nextInt(5) + (this.useBaseHeight ? this.baseHeight : 3);
        int previousRadius = 0;

        for (int index = y - crownHeight; index <= y; index++)
        {
            int distanceFromTop = y - index;
            int layerRadius = baseRadius + MathHelper.floor_float((float)distanceFromTop / crownHeight * 3.5F);
            this.growLeavesLayerStrict(worldIn, new BlockPos(x, index, z), layerRadius + (distanceFromTop > 0 && layerRadius == previousRadius && (index & 1) == 0 ? 1 : 0));
            previousRadius = layerRadius;
        }
    }

    @Override
    public void generateSaplings(World worldIn, Random random, BlockPos pos)
    {
        this.placePodzolCircle(worldIn, pos.west().north());
        this.placePodzolCircle(worldIn, pos.east(2).north());
        this.placePodzolCircle(worldIn, pos.west().south(2));
        this.placePodzolCircle(worldIn, pos.east(2).south(2));

        for (int index = 0; index < 5; index++)
        {
            int cellIndex = random.nextInt(64);
            int gridX = cellIndex % 8;
            int gridZ = cellIndex / 8;

            if (gridX == 0 || gridX == 7 || gridZ == 0 || gridZ == 7)
            {
                this.placePodzolCircle(worldIn, pos.add(-3 + gridX, 0, -3 + gridZ));
            }
        }
    }

    private void placePodzolCircle(World worldIn, BlockPos center)
    {
        for (int index = -2; index <= 2; index++)
        {
            for (int offsetZ = -2; offsetZ <= 2; offsetZ++)
            {
                if (Math.abs(index) != 2 || Math.abs(offsetZ) != 2)
                {
                    this.placePodzolAt(worldIn, center.add(index, 0, offsetZ));
                }
            }
        }
    }

    private void placePodzolAt(World worldIn, BlockPos pos)
    {
        for (int index = 2; index >= -3; index--)
        {
            BlockPos blockPos = pos.up(index);
            Block block = worldIn.getBlockState(blockPos).getBlock();

            if (block == Blocks.grass || block == Blocks.dirt)
            {
                this.setBlockAndNotifyAdequately(worldIn, blockPos, PODZOL);
                break;
            }

            if (block.getMaterial() != Material.air && index < 0)
            {
                break;
            }
        }
    }
}
