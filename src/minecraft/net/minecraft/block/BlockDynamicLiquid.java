package net.minecraft.block;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class BlockDynamicLiquid extends BlockLiquid
{
    int adjacentSourceBlocks;

    protected BlockDynamicLiquid(Material materialIn)
    {
        super(materialIn);
    }

    private void placeStaticBlock(World worldIn, BlockPos pos, IBlockState currentState)
    {
        worldIn.setBlockState(
            pos, getStaticBlock(this.blockMaterial).getDefaultState().withProperty(LEVEL, currentState.getValue(LEVEL)), 2
        );
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        int value = state.getValue(LEVEL);
        int flowDecay = 1;

        if (this.blockMaterial == Material.lava && !worldIn.provider.doesWaterVaporize())
        {
            flowDecay = 2;
        }

        int delay = this.tickRate(worldIn);

        if (value > 0)
        {
            int currentMinLevel = -100;
            this.adjacentSourceBlocks = 0;

            for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
            {
                currentMinLevel = this.checkAdjacentBlock(worldIn, pos.offset(facing), currentMinLevel);
            }

            int newLevel = currentMinLevel + flowDecay;

            if (newLevel >= 8 || currentMinLevel < 0)
            {
                newLevel = -1;
            }

            if (this.getLevel(worldIn, pos.up()) >= 0)
            {
                int level = this.getLevel(worldIn, pos.up());

                if (level >= 8)
                {
                    newLevel = level;
                }
                else
                {
                    newLevel = level + 8;
                }
            }

            if (this.adjacentSourceBlocks >= 2 && this.blockMaterial == Material.water)
            {
                IBlockState blockState = worldIn.getBlockState(pos.down());

                if (blockState.getBlock().getMaterial().isSolid())
                {
                    newLevel = 0;
                }
                else if (blockState.getBlock().getMaterial() == this.blockMaterial && blockState.getValue(LEVEL) == 0)
                {
                    newLevel = 0;
                }
            }

            if (this.blockMaterial == Material.lava && value < 8 && newLevel < 8 && newLevel > value && rand.nextInt(4) != 0)
            {
                delay *= 4;
            }

            if (newLevel == value)
            {
                this.placeStaticBlock(worldIn, pos, state);
            }
            else
            {
                value = newLevel;

                if (value < 0)
                {
                    worldIn.setBlockToAir(pos);
                }
                else
                {
                    state = state.withProperty(LEVEL, value);
                    worldIn.setBlockState(pos, state, 2);
                    worldIn.scheduleUpdate(pos, this, delay);
                    worldIn.notifyNeighborsOfStateChange(pos, this);
                }
            }
        }
        else
        {
            this.placeStaticBlock(worldIn, pos, state);
        }

        IBlockState belowState = worldIn.getBlockState(pos.down());

        if (this.canFlowInto(worldIn, pos.down(), belowState))
        {
            if (this.blockMaterial == Material.lava
                    && worldIn.getBlockState(pos.down()).getBlock().getMaterial() == Material.water)
            {
                worldIn.setBlockState(pos.down(), Blocks.stone.getDefaultState());
                this.triggerMixEffects(worldIn, pos.down());
                return;
            }

            if (value >= 8)
            {
                this.tryFlowInto(worldIn, pos.down(), belowState, value);
            }
            else
            {
                this.tryFlowInto(worldIn, pos.down(), belowState, value + 8);
            }
        }
        else if (value >= 0 && (value == 0 || this.isBlocked(worldIn, pos.down(), belowState)))
        {
            Set<EnumFacing> possibleFlowDirections = this.getPossibleFlowDirections(worldIn, pos);
            int sideFlowLevel = value + flowDecay;

            if (value >= 8)
            {
                sideFlowLevel = 1;
            }

            if (sideFlowLevel >= 8)
            {
                return;
            }

            for (EnumFacing flowDirection : possibleFlowDirections)
            {
                this.tryFlowInto(worldIn, pos.offset(flowDirection), worldIn.getBlockState(pos.offset(flowDirection)), sideFlowLevel);
            }
        }
    }

    private void tryFlowInto(World worldIn, BlockPos pos, IBlockState state, int level)
    {
        if (this.canFlowInto(worldIn, pos, state))
        {
            if (state.getBlock() != Blocks.air)
            {
                if (this.blockMaterial == Material.lava)
                {
                    this.triggerMixEffects(worldIn, pos);
                }
                else
                {
                    state.getBlock().dropBlockAsItem(worldIn, pos, state, 0);
                }
            }

            worldIn.setBlockState(pos, this.getDefaultState().withProperty(LEVEL, level), 3);
        }
    }

    private int getSlopeDistance(World worldIn, BlockPos pos, int distance, EnumFacing calculateFlowCost)
    {
        int shortestDistance = 1000;

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            if (facing != calculateFlowCost)
            {
                BlockPos blockPos = pos.offset(facing);
                IBlockState blockState = worldIn.getBlockState(blockPos);

                if (!this.isBlocked(worldIn, blockPos, blockState)
                        && (blockState.getBlock().getMaterial() != this.blockMaterial || blockState.getValue(LEVEL) > 0))
                {
                    if (!this.isBlocked(worldIn, blockPos.down(), blockState))
                    {
                        return distance;
                    }

                    if (distance < 4)
                    {
                        int slopeDistance = this.getSlopeDistance(worldIn, blockPos, distance + 1, facing.getOpposite());

                        if (slopeDistance < shortestDistance)
                        {
                            shortestDistance = slopeDistance;
                        }
                    }
                }
            }
        }

        return shortestDistance;
    }

    private Set<EnumFacing> getPossibleFlowDirections(World worldIn, BlockPos pos)
    {
        int shortestDistance = 1000;
        Set<EnumFacing> set = EnumSet.noneOf(EnumFacing.class);

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            BlockPos blockPos = pos.offset(facing);
            IBlockState blockState = worldIn.getBlockState(blockPos);

            if (!this.isBlocked(worldIn, blockPos, blockState)
                    && (blockState.getBlock().getMaterial() != this.blockMaterial || blockState.getValue(LEVEL) > 0))
            {
                int slopeDistance;

                if (this.isBlocked(worldIn, blockPos.down(), worldIn.getBlockState(blockPos.down())))
                {
                    slopeDistance = this.getSlopeDistance(worldIn, blockPos, 1, facing.getOpposite());
                }
                else
                {
                    slopeDistance = 0;
                }

                if (slopeDistance < shortestDistance)
                {
                    set.clear();
                }

                if (slopeDistance <= shortestDistance)
                {
                    set.add(facing);
                    shortestDistance = slopeDistance;
                }
            }
        }

        return set;
    }

    private boolean isBlocked(World worldIn, BlockPos pos, IBlockState state)
    {
        Block block = worldIn.getBlockState(pos).getBlock();

        if (block instanceof BlockDoor || block == Blocks.standing_sign || block == Blocks.ladder || block == Blocks.reeds)
        {
            return true;
        }
        else
        {
            return block.blockMaterial == Material.portal ? true : block.blockMaterial.blocksMovement();
        }
    }

    protected int checkAdjacentBlock(World worldIn, BlockPos pos, int currentMinLevel)
    {
        int level = this.getLevel(worldIn, pos);

        if (level < 0)
        {
            return currentMinLevel;
        }

        if (level == 0)
        {
            this.adjacentSourceBlocks++;
        }

        if (level >= 8)
        {
            level = 0;
        }

        return currentMinLevel >= 0 && level >= currentMinLevel ? currentMinLevel : level;
    }

    private boolean canFlowInto(World worldIn, BlockPos pos, IBlockState state)
    {
        Material material = state.getBlock().getMaterial();
        return material != this.blockMaterial && material != Material.lava && !this.isBlocked(worldIn, pos, state);
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        if (!this.checkForMixing(worldIn, pos, state))
        {
            worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn));
        }
    }
}
