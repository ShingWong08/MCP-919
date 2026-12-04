package net.minecraft.block.state;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class BlockPistonStructureHelper
{
    private final World world;
    private final BlockPos pistonPos;
    private final BlockPos blockToMove;
    private final EnumFacing moveDirection;
    private final List<BlockPos> toMove = Lists.newArrayList();
    private final List<BlockPos> toDestroy = Lists.newArrayList();

    public BlockPistonStructureHelper(World worldIn, BlockPos posIn, EnumFacing pistonFacing, boolean extending)
    {
        this.world = worldIn;
        this.pistonPos = posIn;

        if (extending)
        {
            this.moveDirection = pistonFacing;
            this.blockToMove = posIn.offset(pistonFacing);
        }
        else
        {
            this.moveDirection = pistonFacing.getOpposite();
            this.blockToMove = posIn.offset(pistonFacing, 2);
        }
    }

    public boolean canMove()
    {
        this.toMove.clear();
        this.toDestroy.clear();
        Block block = this.world.getBlockState(this.blockToMove).getBlock();

        if (!BlockPistonBase.canPush(block, this.world, this.blockToMove, this.moveDirection, false))
        {
            if (block.getMobilityFlag() != 1)
            {
                return false;
            }

            this.toDestroy.add(this.blockToMove);
            return true;
        }
        else
        {
            if (!this.addBlockLine(this.blockToMove))
            {
                return false;
            }

            for (int index = 0; index < this.toMove.size(); index++)
            {
                BlockPos blockPos = this.toMove.get(index);

                if (this.world.getBlockState(blockPos).getBlock() == Blocks.slime_block && !this.addBranchingBlocks(blockPos))
                {
                    return false;
                }
            }

            return true;
        }
    }

    private boolean addBlockLine(BlockPos origin)
    {
        Block block = this.world.getBlockState(origin).getBlock();

        if (block.getMaterial() == Material.air)
        {
            return true;
        }

        if (!BlockPistonBase.canPush(block, this.world, origin, this.moveDirection, false))
        {
            return true;
        }

        if (origin.equals(this.pistonPos))
        {
            return true;
        }

        if (this.toMove.contains(origin))
        {
            return true;
        }

        int lineLength = 1;

        if (lineLength + this.toMove.size() > 12)
        {
            return false;
        }

        while (block == Blocks.slime_block)
        {
            BlockPos blockPos = origin.offset(this.moveDirection.getOpposite(), lineLength);
            block = this.world.getBlockState(blockPos).getBlock();

            if (block.getMaterial() == Material.air
                    || !BlockPistonBase.canPush(block, this.world, blockPos, this.moveDirection, false)
                    || blockPos.equals(this.pistonPos))
            {
                break;
            }

            if (++lineLength + this.toMove.size() > 12)
            {
                return false;
            }
        }

        int offsets = 0;

        for (int index = lineLength - 1; index >= 0; index--)
        {
            this.toMove.add(origin.offset(this.moveDirection.getOpposite(), index));
            offsets++;
        }

        int forwardDistance = 1;

        while (true)
        {
            BlockPos forwardPos = origin.offset(this.moveDirection, forwardDistance);
            int collisionIndex = this.toMove.indexOf(forwardPos);

            if (collisionIndex > -1)
            {
                this.reorderListAtCollision(offsets, collisionIndex);

                for (int movedIndex = 0; movedIndex <= collisionIndex + offsets; movedIndex++)
                {
                    BlockPos movedPos = this.toMove.get(movedIndex);

                    if (this.world.getBlockState(movedPos).getBlock() == Blocks.slime_block && !this.addBranchingBlocks(movedPos))
                    {
                        return false;
                    }
                }

                return true;
            }

            block = this.world.getBlockState(forwardPos).getBlock();

            if (block.getMaterial() == Material.air)
            {
                return true;
            }

            if (!BlockPistonBase.canPush(block, this.world, forwardPos, this.moveDirection, true) || forwardPos.equals(this.pistonPos))
            {
                return false;
            }

            if (block.getMobilityFlag() == 1)
            {
                this.toDestroy.add(forwardPos);
                return true;
            }

            if (this.toMove.size() >= 12)
            {
                return false;
            }

            this.toMove.add(forwardPos);
            offsets++;
            forwardDistance++;
        }
    }

    private void reorderListAtCollision(int offsets, int index)
    {
        List<BlockPos> list = Lists.newArrayList();
        List<BlockPos> addedLine = Lists.newArrayList();
        List<BlockPos> fromCollision = Lists.newArrayList();
        list.addAll(this.toMove.subList(0, index));
        addedLine.addAll(this.toMove.subList(this.toMove.size() - offsets, this.toMove.size()));
        fromCollision.addAll(this.toMove.subList(index, this.toMove.size() - offsets));
        this.toMove.clear();
        this.toMove.addAll(list);
        this.toMove.addAll(addedLine);
        this.toMove.addAll(fromCollision);
    }

    private boolean addBranchingBlocks(BlockPos fromPos)
    {
        for (EnumFacing facing : EnumFacing.values())
        {
            if (facing.getAxis() != this.moveDirection.getAxis() && !this.addBlockLine(fromPos.offset(facing)))
            {
                return false;
            }
        }

        return true;
    }

    public List<BlockPos> getBlocksToMove()
    {
        return this.toMove;
    }

    public List<BlockPos> getBlocksToDestroy()
    {
        return this.toDestroy;
    }
}
