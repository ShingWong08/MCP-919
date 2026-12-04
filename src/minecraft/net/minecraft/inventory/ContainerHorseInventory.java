package net.minecraft.inventory;

import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

public class ContainerHorseInventory extends Container
{
    private IInventory horseInventory;
    private EntityHorse theHorse;

    public ContainerHorseInventory(IInventory playerInventory, IInventory horseInventoryIn, final EntityHorse horse, EntityPlayer player)
    {
        this.horseInventory = horseInventoryIn;
        this.theHorse = horse;
        int chestRows = 3;
        horseInventoryIn.openInventory(player);
        int playerInventoryOffsetY = (chestRows - 4) * 18;
        this.addSlotToContainer(new Slot(horseInventoryIn, 0, 8, 18)
        {
            @Override
            public boolean isItemValid(ItemStack stack)
            {
                return super.isItemValid(stack) && stack.getItem() == Items.saddle && !this.getHasStack();
            }
        });
        this.addSlotToContainer(new Slot(horseInventoryIn, 1, 8, 36)
        {
            @Override
            public boolean isItemValid(ItemStack stack)
            {
                return super.isItemValid(stack) && horse.canWearArmor() && EntityHorse.isArmorItem(stack.getItem());
            }
            @Override
            public boolean canBeHovered()
            {
                return horse.canWearArmor();
            }
        });

        if (horse.isChested())
        {
            for (int chestRow = 0; chestRow < chestRows; chestRow++)
            {
                for (int chestColumn = 0; chestColumn < 5; chestColumn++)
                {
                    this.addSlotToContainer(new Slot(horseInventoryIn, 2 + chestColumn + chestRow * 5, 80 + chestColumn * 18, 18 + chestRow * 18));
                }
            }
        }

        for (int playerRow = 0; playerRow < 3; playerRow++)
        {
            for (int playerColumn = 0; playerColumn < 9; playerColumn++)
            {
                this.addSlotToContainer(new Slot(playerInventory, playerColumn + playerRow * 9 + 9, 8 + playerColumn * 18, 102 + playerRow * 18 + playerInventoryOffsetY));
            }
        }

        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
        {
            this.addSlotToContainer(new Slot(playerInventory, hotbarSlot, 8 + hotbarSlot * 18, 160 + playerInventoryOffsetY));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn)
    {
        return this.horseInventory.isUseableByPlayer(playerIn) && this.theHorse.isEntityAlive() && this.theHorse.getDistanceToEntity(playerIn) < 8.0F;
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

            if (index < this.horseInventory.getSizeInventory())
            {
                if (!this.mergeItemStack(stack, this.horseInventory.getSizeInventory(), this.inventorySlots.size(), true))
                {
                    return null;
                }
            }
            else if (this.getSlot(1).isItemValid(stack) && !this.getSlot(1).getHasStack())
            {
                if (!this.mergeItemStack(stack, 1, 2, false))
                {
                    return null;
                }
            }
            else if (this.getSlot(0).isItemValid(stack))
            {
                if (!this.mergeItemStack(stack, 0, 1, false))
                {
                    return null;
                }
            }
            else if (this.horseInventory.getSizeInventory() <= 2 || !this.mergeItemStack(stack, 2, this.horseInventory.getSizeInventory(), false))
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
        this.horseInventory.closeInventory(playerIn);
    }
}
