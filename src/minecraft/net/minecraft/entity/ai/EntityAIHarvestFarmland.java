package net.minecraft.entity.ai;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class EntityAIHarvestFarmland extends EntityAIMoveToBlock
{
    private final EntityVillager theVillager;
    private boolean hasFarmItem;
    private boolean wantsToReapStuff;

    /** 0 => harvest, 1 => replant, -1 => none */
    private int currentTask;

    public EntityAIHarvestFarmland(EntityVillager theVillagerIn, double speedIn)
    {
        super(theVillagerIn, speedIn, 16);
        this.theVillager = theVillagerIn;
    }

    @Override
    public boolean shouldExecute()
    {
        if (this.runDelay <= 0)
        {
            if (!this.theVillager.worldObj.getGameRules().getBoolean("mobGriefing"))
            {
                return false;
            }

            this.currentTask = -1;
            this.hasFarmItem = this.theVillager.isFarmItemInInventory();
            this.wantsToReapStuff = this.theVillager.wantsMoreFood();
        }

        return super.shouldExecute();
    }

    @Override
    public boolean continueExecuting()
    {
        return this.currentTask >= 0 && super.continueExecuting();
    }

    @Override
    public void startExecuting()
    {
        super.startExecuting();
    }

    @Override
    public void resetTask()
    {
        super.resetTask();
    }

    @Override
    public void updateTask()
    {
        super.updateTask();
        this.theVillager
        .getLookHelper()
        .setLookPosition(
            this.destinationBlock.getX() + 0.5,
            this.destinationBlock.getY() + 1,
            this.destinationBlock.getZ() + 0.5,
            10.0F,
            this.theVillager.getVerticalFaceSpeed()
        );

        if (this.getIsAboveDestination())
        {
            World worldObj = this.theVillager.worldObj;
            BlockPos blockPos = this.destinationBlock.up();
            IBlockState blockState = worldObj.getBlockState(blockPos);
            Block block = blockState.getBlock();

            if (this.currentTask == 0 && block instanceof BlockCrops && blockState.getValue(BlockCrops.AGE) == 7)
            {
                worldObj.destroyBlock(blockPos, true);
            }
            else if (this.currentTask == 1 && block == Blocks.air)
            {
                InventoryBasic villagerInventory = this.theVillager.getVillagerInventory();

                for (int index = 0; index < villagerInventory.getSizeInventory(); index++)
                {
                    ItemStack stackInSlot = villagerInventory.getStackInSlot(index);
                    boolean hasPlanted = false;

                    if (stackInSlot != null)
                    {
                        if (stackInSlot.getItem() == Items.wheat_seeds)
                        {
                            worldObj.setBlockState(blockPos, Blocks.wheat.getDefaultState(), 3);
                            hasPlanted = true;
                        }
                        else if (stackInSlot.getItem() == Items.potato)
                        {
                            worldObj.setBlockState(blockPos, Blocks.potatoes.getDefaultState(), 3);
                            hasPlanted = true;
                        }
                        else if (stackInSlot.getItem() == Items.carrot)
                        {
                            worldObj.setBlockState(blockPos, Blocks.carrots.getDefaultState(), 3);
                            hasPlanted = true;
                        }
                    }

                    if (hasPlanted)
                    {
                        stackInSlot.stackSize--;

                        if (stackInSlot.stackSize <= 0)
                        {
                            villagerInventory.setInventorySlotContents(index, null);
                        }

                        break;
                    }
                }
            }

            this.currentTask = -1;
            this.runDelay = 10;
        }
    }

    @Override
    protected boolean shouldMoveTo(World worldIn, BlockPos pos)
    {
        Block block = worldIn.getBlockState(pos).getBlock();

        if (block == Blocks.farmland)
        {
            pos = pos.up();
            IBlockState blockState = worldIn.getBlockState(pos);
            block = blockState.getBlock();

            if (block instanceof BlockCrops
                    && blockState.getValue(BlockCrops.AGE) == 7
                    && this.wantsToReapStuff
                    && (this.currentTask == 0 || this.currentTask < 0))
            {
                this.currentTask = 0;
                return true;
            }

            if (block == Blocks.air && this.hasFarmItem && (this.currentTask == 1 || this.currentTask < 0))
            {
                this.currentTask = 1;
                return true;
            }
        }

        return false;
    }
}
