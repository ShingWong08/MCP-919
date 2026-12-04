package net.minecraft.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public class ContainerChest extends Container
{
    private IInventory lowerChestInventory;
    private int numRows;

    public ContainerChest(IInventory playerInventory, IInventory chestInventory, EntityPlayer player)
    {
        this.lowerChestInventory = chestInventory;
        this.numRows = chestInventory.getSizeInventory() / 9;
        chestInventory.openInventory(player);
        int playerInventoryOffsetY = (this.numRows - 4) * 18;

        for (int index = 0; index < this.numRows; index++)
        {
            for (int column = 0; column < 9; column++)
            {
                this.addSlotToContainer(new Slot(chestInventory, column + index * 9, 8 + column * 18, 18 + index * 18));
            }
        }

        for (int playerRow = 0; playerRow < 3; playerRow++)
        {
            for (int playerColumn = 0; playerColumn < 9; playerColumn++)
            {
                this.addSlotToContainer(new Slot(playerInventory, playerColumn + playerRow * 9 + 9, 8 + playerColumn * 18, 103 + playerRow * 18 + playerInventoryOffsetY));
            }
        }

        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
        {
            this.addSlotToContainer(new Slot(playerInventory, hotbarSlot, 8 + hotbarSlot * 18, 161 + playerInventoryOffsetY));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn)
    {
        return this.lowerChestInventory.isUseableByPlayer(playerIn);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index)
    {
        ItemStack itemStack = null;
        Slot slot = this.inventorySlots.get(index);

        if (slot != null && slot.getHasStack())
        {
            ItemStack stack = slot.getStack();
            itemStack = stack.copy();

            if (index < this.numRows * 9)
            {
                if (!this.mergeItemStack(stack, this.numRows * 9, this.inventorySlots.size(), true))
                {
                    return null;
                }
            }
            else if (!this.mergeItemStack(stack, 0, this.numRows * 9, false))
            {
                return null;
            }

            if (stack.stackSize == 0)
            {
                slot.putStack(null);
            }
            else
            {
                slot.onSlotChanged();
            }
        }

        return itemStack;
    }

    @Override
    public void onContainerClosed(EntityPlayer playerIn)
    {
        super.onContainerClosed(playerIn);
        this.lowerChestInventory.closeInventory(playerIn);
    }

    public IInventory getLowerChestInventory()
    {
        return this.lowerChestInventory;
    }
}
