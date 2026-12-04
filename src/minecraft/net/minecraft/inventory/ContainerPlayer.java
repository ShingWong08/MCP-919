package net.minecraft.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;

public class ContainerPlayer extends Container
{
    public InventoryCrafting craftMatrix = new InventoryCrafting(this, 2, 2);
    public IInventory craftResult = new InventoryCraftResult();
    public boolean isLocalWorld;
    private final EntityPlayer thePlayer;

    public ContainerPlayer(InventoryPlayer playerInventory, boolean localWorld, EntityPlayer player)
    {
        this.isLocalWorld = localWorld;
        this.thePlayer = player;
        // The 26.3 inventory texture moves the crafting grid 10 pixels right and 8 up, next to the offhand slot.
        this.addSlotToContainer(new SlotCrafting(playerInventory.player, this.craftMatrix, this.craftResult, 0, 154, 28));

        for (int craftRow = 0; craftRow < 2; craftRow++)
        {
            for (int craftColumn = 0; craftColumn < 2; craftColumn++)
            {
                this.addSlotToContainer(new Slot(this.craftMatrix, craftColumn + craftRow * 2, 98 + craftColumn * 18, 18 + craftRow * 18));
            }
        }

        for (int armorSlot = 0; armorSlot < 4; armorSlot++)
        {
            final int armorType = armorSlot;
            this.addSlotToContainer(
                new Slot(playerInventory, playerInventory.getSizeInventory() - 1 - armorSlot, 8, 8 + armorSlot * 18)
                {
                    @Override
                    public int getSlotStackLimit()
                    {
                        return 1;
                    }
                    @Override
                    public boolean isItemValid(ItemStack stack)
                    {
                        if (stack == null)
                        {
                            return false;
                        }
                        else if (stack.getItem() instanceof ItemArmor)
                        {
                            return ((ItemArmor)stack.getItem()).armorType == armorType;
                        }
                        else
                        {
                            return stack.getItem() != Item.getItemFromBlock(Blocks.pumpkin) && stack.getItem() != Items.skull
                                   ? false
                                   : armorType == 0;
                        }
                    }
                    @Override
                    public String getSlotTexture()
                    {
                        return ItemArmor.EMPTY_SLOT_NAMES[armorType];
                    }
                }
            );
        }

        for (int playerRow = 0; playerRow < 3; playerRow++)
        {
            for (int playerColumn = 0; playerColumn < 9; playerColumn++)
            {
                this.addSlotToContainer(new Slot(playerInventory, playerColumn + (playerRow + 1) * 9, 8 + playerColumn * 18, 84 + playerRow * 18));
            }
        }

        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
        {
            this.addSlotToContainer(new Slot(playerInventory, hotbarSlot, 8 + hotbarSlot * 18, 142));
        }

        this.onCraftMatrixChanged(this.craftMatrix);
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventoryIn)
    {
        this.craftResult.setInventorySlotContents(0, CraftingManager.getInstance().findMatchingRecipe(this.craftMatrix, this.thePlayer.worldObj));
    }

    @Override
    public void onContainerClosed(EntityPlayer playerIn)
    {
        super.onContainerClosed(playerIn);

        for (int index = 0; index < 4; index++)
        {
            ItemStack itemStack = this.craftMatrix.removeStackFromSlot(index);

            if (itemStack != null)
            {
                playerIn.dropPlayerItemWithRandomChoice(itemStack, false);
            }
        }

        this.craftResult.setInventorySlotContents(0, null);
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn)
    {
        return true;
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

            if (index == 0)
            {
                if (!this.mergeItemStack(stack, 9, 45, true))
                {
                    return null;
                }

                slot.onSlotChange(stack, itemStack);
            }
            else if (index >= 1 && index < 5)
            {
                if (!this.mergeItemStack(stack, 9, 45, false))
                {
                    return null;
                }
            }
            else if (index >= 5 && index < 9)
            {
                if (!this.mergeItemStack(stack, 9, 45, false))
                {
                    return null;
                }
            }
            else if (itemStack.getItem() instanceof ItemArmor
                     && !this.inventorySlots.get(5 + ((ItemArmor)itemStack.getItem()).armorType).getHasStack())
            {
                int startIndex = 5 + ((ItemArmor)itemStack.getItem()).armorType;

                if (!this.mergeItemStack(stack, startIndex, startIndex + 1, false))
                {
                    return null;
                }
            }
            else if (index >= 9 && index < 36)
            {
                if (!this.mergeItemStack(stack, 36, 45, false))
                {
                    return null;
                }
            }
            else if (index >= 36 && index < 45)
            {
                if (!this.mergeItemStack(stack, 9, 36, false))
                {
                    return null;
                }
            }
            else if (!this.mergeItemStack(stack, 9, 45, false))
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

            if (stack.stackSize == itemStack.stackSize)
            {
                return null;
            }

            slot.onPickupFromSlot(playerIn, stack);
        }

        return itemStack;
    }

    @Override
    public boolean canMergeSlot(ItemStack stack, Slot slotIn)
    {
        return slotIn.inventory != this.craftResult && super.canMergeSlot(stack, slotIn);
    }
}
