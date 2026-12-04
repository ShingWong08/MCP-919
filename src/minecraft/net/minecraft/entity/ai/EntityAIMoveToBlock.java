package net.minecraft.entity.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public abstract class EntityAIMoveToBlock extends EntityAIBase
{
    private final EntityCreature theEntity;
    private final double movementSpeed;
    protected int runDelay;
    private int timeoutCounter;
    private int maxStayTicks;
    protected BlockPos destinationBlock = BlockPos.ORIGIN;
    private boolean isAboveDestination;
    private int searchLength;

    public EntityAIMoveToBlock(EntityCreature creature, double speedIn, int length)
    {
        this.theEntity = creature;
        this.movementSpeed = speedIn;
        this.searchLength = length;
        this.setMutexBits(5);
    }

    @Override
    public boolean shouldExecute()
    {
        if (this.runDelay > 0)
        {
            this.runDelay--;
            return false;
        }
        else
        {
            this.runDelay = 200 + this.theEntity.getRNG().nextInt(200);
            return this.searchForDestination();
        }
    }

    @Override
    public boolean continueExecuting()
    {
        return this.timeoutCounter >= -this.maxStayTicks
               && this.timeoutCounter <= 1200
               && this.shouldMoveTo(this.theEntity.worldObj, this.destinationBlock);
    }

    @Override
    public void startExecuting()
    {
        this.theEntity
        .getNavigator()
        .tryMoveToXYZ(
            this.destinationBlock.getX() + 0.5, this.destinationBlock.getY() + 1, this.destinationBlock.getZ() + 0.5, this.movementSpeed
        );
        this.timeoutCounter = 0;
        this.maxStayTicks = this.theEntity.getRNG().nextInt(this.theEntity.getRNG().nextInt(1200) + 1200) + 1200;
    }

    @Override
    public void resetTask()
    {
    }

    @Override
    public void updateTask()
    {
        if (this.theEntity.getDistanceSqToCenter(this.destinationBlock.up()) > 1.0)
        {
            this.isAboveDestination = false;
            this.timeoutCounter++;

            if (this.timeoutCounter % 40 == 0)
            {
                this.theEntity
                .getNavigator()
                .tryMoveToXYZ(
                    this.destinationBlock.getX() + 0.5,
                    this.destinationBlock.getY() + 1,
                    this.destinationBlock.getZ() + 0.5,
                    this.movementSpeed
                );
            }
        }
        else
        {
            this.isAboveDestination = true;
            this.timeoutCounter--;
        }
    }

    protected boolean getIsAboveDestination()
    {
        return this.isAboveDestination;
    }

    private boolean searchForDestination()
    {
        int searchLength = this.searchLength;
        int verticalSearchRange = 1;
        BlockPos blockPos = new BlockPos(this.theEntity);

        for (int index = 0; index <= 1; index = index > 0 ? -index : 1 - index)
        {
            for (int searchRadius = 0; searchRadius < searchLength; searchRadius++)
            {
                for (int offsetX = 0; offsetX <= searchRadius; offsetX = offsetX > 0 ? -offsetX : 1 - offsetX)
                {
                    for (int offsetZ = offsetX < searchRadius && offsetX > -searchRadius ? searchRadius : 0; offsetZ <= searchRadius; offsetZ = offsetZ > 0 ? -offsetZ : 1 - offsetZ)
                    {
                        BlockPos candidatePos = blockPos.add(offsetX, index - 1, offsetZ);

                        if (this.theEntity.isWithinHomeDistanceFromPosition(candidatePos) && this.shouldMoveTo(this.theEntity.worldObj, candidatePos))
                        {
                            this.destinationBlock = candidatePos;
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    protected abstract boolean shouldMoveTo(World worldIn, BlockPos pos);
}
