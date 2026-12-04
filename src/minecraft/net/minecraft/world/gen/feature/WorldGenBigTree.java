package net.minecraft.world.gen.feature;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class WorldGenBigTree extends WorldGenAbstractTree
{
    private Random rand;
    private World world;
    private BlockPos basePos = BlockPos.ORIGIN;
    int heightLimit;
    int height;
    double heightAttenuation = 0.618;
    double branchSlope = 0.381;
    double scaleWidth = 1.0;
    double leafDensity = 1.0;
    int trunkSize = 1;
    int heightLimitLimit = 12;
    int leafDistanceLimit = 4;
    List<WorldGenBigTree.FoliageCoordinates> foliageCoords;

    public WorldGenBigTree(boolean notify)
    {
        super(notify);
    }

    void generateLeafNodeList()
    {
        this.height = (int)(this.heightLimit * this.heightAttenuation);

        if (this.height >= this.heightLimit)
        {
            this.height = this.heightLimit - 1;
        }

        int clustersPerLayer = (int)(1.382 + Math.pow(this.leafDensity * this.heightLimit / 13.0, 2.0));

        if (clustersPerLayer < 1)
        {
            clustersPerLayer = 1;
        }

        int trunkTopY = this.basePos.getY() + this.height;
        int y = this.heightLimit - this.leafDistanceLimit;
        this.foliageCoords = Lists.newArrayList();
        this.foliageCoords.add(new WorldGenBigTree.FoliageCoordinates(this.basePos.up(y), trunkTopY));

        for (; y >= 0; y--)
        {
            float layerRadius = this.layerSize(y);

            if (!(layerRadius < 0.0F))
            {
                for (int index = 0; index < clustersPerLayer; index++)
                {
                    double branchLength = this.scaleWidth * layerRadius * (this.rand.nextFloat() + 0.328);
                    double branchAngle = this.rand.nextFloat() * 2.0F * Math.PI;
                    double x = branchLength * Math.sin(branchAngle) + 0.5;
                    double z = branchLength * Math.cos(branchAngle) + 0.5;
                    BlockPos blockPos = this.basePos.add(x, y - 1, z);
                    BlockPos clusterTopPos = blockPos.up(this.leafDistanceLimit);

                    if (this.checkBlockLine(blockPos, clusterTopPos) == -1)
                    {
                        int trunkOffsetX = this.basePos.getX() - blockPos.getX();
                        int trunkOffsetZ = this.basePos.getZ() - blockPos.getZ();
                        double idealBranchBaseY = blockPos.getY() - Math.sqrt(trunkOffsetX * trunkOffsetX + trunkOffsetZ * trunkOffsetZ) * this.branchSlope;
                        int branchBaseY = idealBranchBaseY > trunkTopY ? trunkTopY : (int)idealBranchBaseY;
                        BlockPos branchBasePos = new BlockPos(this.basePos.getX(), branchBaseY, this.basePos.getZ());

                        if (this.checkBlockLine(branchBasePos, blockPos) == -1)
                        {
                            this.foliageCoords.add(new WorldGenBigTree.FoliageCoordinates(blockPos, branchBasePos.getY()));
                        }
                    }
                }
            }
        }
    }

    void crosSection(BlockPos pos, float radius, IBlockState blockState)
    {
        int extent = (int)(radius + 0.618);

        for (int index = -extent; index <= extent; index++)
        {
            for (int offsetZ = -extent; offsetZ <= extent; offsetZ++)
            {
                if (Math.pow(Math.abs(index) + 0.5, 2.0) + Math.pow(Math.abs(offsetZ) + 0.5, 2.0) <= radius * radius)
                {
                    BlockPos blockPos = pos.add(index, 0, offsetZ);
                    Material material = this.world.getBlockState(blockPos).getBlock().getMaterial();

                    if (material == Material.air || material == Material.leaves)
                    {
                        this.setBlockAndNotifyAdequately(this.world, blockPos, blockState);
                    }
                }
            }
        }
    }

    float layerSize(int y)
    {
        if (y < this.heightLimit * 0.3F)
        {
            return -1.0F;
        }

        float halfHeight = this.heightLimit / 2.0F;
        float distanceFromMiddle = halfHeight - y;
        float layerRadius = MathHelper.sqrt_float(halfHeight * halfHeight - distanceFromMiddle * distanceFromMiddle);

        if (distanceFromMiddle == 0.0F)
        {
            layerRadius = halfHeight;
        }
        else if (Math.abs(distanceFromMiddle) >= halfHeight)
        {
            return 0.0F;
        }

        return layerRadius * 0.5F;
    }

    float leafSize(int y)
    {
        if (y < 0 || y >= this.leafDistanceLimit)
        {
            return -1.0F;
        }
        else
        {
            return y != 0 && y != this.leafDistanceLimit - 1 ? 3.0F : 2.0F;
        }
    }

    void generateLeafNode(BlockPos pos)
    {
        for (int index = 0; index < this.leafDistanceLimit; index++)
        {
            this.crosSection(
                pos.up(index), this.leafSize(index), Blocks.leaves.getDefaultState().withProperty(BlockLeaves.CHECK_DECAY, false)
            );
        }
    }

    void limb(BlockPos blockPos, BlockPos endPos, Block block)
    {
        BlockPos limbDelta = endPos.add(-blockPos.getX(), -blockPos.getY(), -blockPos.getZ());
        int greatestDistance = this.getGreatestDistance(limbDelta);
        float stepX = (float)limbDelta.getX() / greatestDistance;
        float stepY = (float)limbDelta.getY() / greatestDistance;
        float stepZ = (float)limbDelta.getZ() / greatestDistance;

        for (int index = 0; index <= greatestDistance; index++)
        {
            BlockPos limbPos = blockPos.add(0.5F + index * stepX, 0.5F + index * stepY, 0.5F + index * stepZ);
            BlockLog.EnumAxis blocklog$enumaxis = this.getLogAxis(blockPos, limbPos);
            this.setBlockAndNotifyAdequately(this.world, limbPos, block.getDefaultState().withProperty(BlockLog.LOG_AXIS, blocklog$enumaxis));
        }
    }

    private int getGreatestDistance(BlockPos posIn)
    {
        int absX = MathHelper.abs_int(posIn.getX());
        int absY = MathHelper.abs_int(posIn.getY());
        int absZ = MathHelper.abs_int(posIn.getZ());

        if (absZ > absX && absZ > absY)
        {
            return absZ;
        }
        else
        {
            return absY > absX ? absY : absX;
        }
    }

    private BlockLog.EnumAxis getLogAxis(BlockPos blockPos, BlockPos targetPos)
    {
        BlockLog.EnumAxis blocklog$enumaxis = BlockLog.EnumAxis.Y;
        int deltaX = Math.abs(targetPos.getX() - blockPos.getX());
        int deltaZ = Math.abs(targetPos.getZ() - blockPos.getZ());
        int maxDelta = Math.max(deltaX, deltaZ);

        if (maxDelta > 0)
        {
            if (deltaX == maxDelta)
            {
                blocklog$enumaxis = BlockLog.EnumAxis.X;
            }
            else if (deltaZ == maxDelta)
            {
                blocklog$enumaxis = BlockLog.EnumAxis.Z;
            }
        }

        return blocklog$enumaxis;
    }

    void generateLeaves()
    {
        for (WorldGenBigTree.FoliageCoordinates worldgenbigtree$foliagecoordinates : this.foliageCoords)
        {
            this.generateLeafNode(worldgenbigtree$foliagecoordinates);
        }
    }

    boolean leafNodeNeedsBase(int heightAboveBase)
    {
        return heightAboveBase >= this.heightLimit * 0.2;
    }

    void generateTrunk()
    {
        BlockPos basePos = this.basePos;
        BlockPos blockPos = this.basePos.up(this.height);
        Block log = Blocks.log;
        this.limb(basePos, blockPos, log);

        if (this.trunkSize == 2)
        {
            this.limb(basePos.east(), blockPos.east(), log);
            this.limb(basePos.east().south(), blockPos.east().south(), log);
            this.limb(basePos.south(), blockPos.south(), log);
        }
    }

    void generateLeafNodeBases()
    {
        for (WorldGenBigTree.FoliageCoordinates worldgenbigtree$foliagecoordinates : this.foliageCoords)
        {
            int branchBase = worldgenbigtree$foliagecoordinates.getBranchBase();
            BlockPos blockPos = new BlockPos(this.basePos.getX(), branchBase, this.basePos.getZ());

            if (!blockPos.equals(worldgenbigtree$foliagecoordinates) && this.leafNodeNeedsBase(branchBase - this.basePos.getY()))
            {
                this.limb(blockPos, worldgenbigtree$foliagecoordinates, Blocks.log);
            }
        }
    }

    int checkBlockLine(BlockPos posOne, BlockPos posTwo)
    {
        BlockPos blockPos = posTwo.add(-posOne.getX(), -posOne.getY(), -posOne.getZ());
        int greatestDistance = this.getGreatestDistance(blockPos);
        float stepX = (float)blockPos.getX() / greatestDistance;
        float stepY = (float)blockPos.getY() / greatestDistance;
        float stepZ = (float)blockPos.getZ() / greatestDistance;

        if (greatestDistance == 0)
        {
            return -1;
        }

        for (int index = 0; index <= greatestDistance; index++)
        {
            BlockPos checkPos = posOne.add(0.5F + index * stepX, 0.5F + index * stepY, 0.5F + index * stepZ);

            if (!this.canGrowInto(this.world.getBlockState(checkPos).getBlock()))
            {
                return index;
            }
        }

        return -1;
    }

    @Override
    public void setDecorationDefaults()
    {
        this.leafDistanceLimit = 5;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        this.world = worldIn;
        this.basePos = position;
        this.rand = new Random(rand.nextLong());

        if (this.heightLimit == 0)
        {
            this.heightLimit = 5 + this.rand.nextInt(this.heightLimitLimit);
        }

        if (!this.validTreeLocation())
        {
            return false;
        }

        this.generateLeafNodeList();
        this.generateLeaves();
        this.generateTrunk();
        this.generateLeafNodeBases();
        return true;
    }

    private boolean validTreeLocation()
    {
        Block block = this.world.getBlockState(this.basePos.down()).getBlock();

        if (block != Blocks.dirt && block != Blocks.grass && block != Blocks.farmland)
        {
            return false;
        }

        int heightLimit = this.checkBlockLine(this.basePos, this.basePos.up(this.heightLimit - 1));

        if (heightLimit == -1)
        {
            return true;
        }

        if (heightLimit < 6)
        {
            return false;
        }

        this.heightLimit = heightLimit;
        return true;
    }

    static class FoliageCoordinates extends BlockPos
    {
        private final int branchBase;

        public FoliageCoordinates(BlockPos pos, int branchBase)
        {
            super(pos.getX(), pos.getY(), pos.getZ());
            this.branchBase = branchBase;
        }

        public int getBranchBase()
        {
            return this.branchBase;
        }
    }
}
