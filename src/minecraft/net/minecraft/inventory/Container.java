package net.minecraft.inventory;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;

public abstract class Container
{
    public List<ItemStack> inventoryItemStacks = Lists.newArrayList();
    public List<Slot> inventorySlots = Lists.newArrayList();
    public int windowId;
    private short transactionID;
    private int dragMode = -1;
    private int dragEvent;
    private final Set<Slot> dragSlots = Sets.newHashSet();
    protected List<ICrafting> crafters = Lists.newArrayList();
    private Set<EntityPlayer> playerList = Sets.newHashSet();

    protected Slot addSlotToContainer(Slot slotIn)
    {
        slotIn.slotNumber = this.inventorySlots.size();
        this.inventorySlots.add(slotIn);
        this.inventoryItemStacks.add(null);
        return slotIn;
    }

    public void onCraftGuiOpened(ICrafting listener)
    {
        if (this.crafters.contains(listener))
        {
            throw new IllegalArgumentException("Listener already listening");
        }

        this.crafters.add(listener);
        listener.updateCraftingInventory(this, this.getInventory());
        this.detectAndSendChanges();
    }

    public void removeCraftingFromCrafters(ICrafting listeners)
    {
        this.crafters.remove(listeners);
    }

    public List<ItemStack> getInventory()
    {
        List<ItemStack> list = Lists.newArrayList();

        for (int index = 0; index < this.inventorySlots.size(); index++)
        {
            list.add(this.inventorySlots.get(index).getStack());
        }

        return list;
    }

    public void detectAndSendChanges()
    {
        for (int index = 0; index < this.inventorySlots.size(); index++)
        {
            ItemStack stack = this.inventorySlots.get(index).getStack();
            ItemStack itemStack = this.inventoryItemStacks.get(index);

            if (!ItemStack.areItemStacksEqual(itemStack, stack))
            {
                itemStack = stack == null ? null : stack.copy();
                this.inventoryItemStacks.set(index, itemStack);

                for (int crafterIndex = 0; crafterIndex < this.crafters.size(); crafterIndex++)
                {
                    this.crafters.get(crafterIndex).sendSlotContents(this, index, itemStack);
                }
            }
        }
    }

    public boolean enchantItem(EntityPlayer playerIn, int id)
    {
        return false;
    }

    public Slot getSlotFromInventory(IInventory inv, int slotIn)
    {
        for (int index = 0; index < this.inventorySlots.size(); index++)
        {
            Slot slot = this.inventorySlots.get(index);

            if (slot.isHere(inv, slotIn))
            {
                return slot;
            }
        }

        return null;
    }

    public Slot getSlot(int slotId)
    {
        return this.inventorySlots.get(slotId);
    }

    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index)
    {
        Slot slot = this.inventorySlots.get(index);
        return slot != null ? slot.getStack() : null;
    }

    public ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer playerIn)
    {
        ItemStack itemStack = null;
        InventoryPlayer inventory = playerIn.inventory;

        if (mode == 5)
        {
            int dragEvent = this.dragEvent;
            this.dragEvent = getDragEvent(clickedButton);

            if ((dragEvent != 1 || this.dragEvent != 2) && dragEvent != this.dragEvent)
            {
                this.resetDrag();
            }
            else if (inventory.getItemStack() == null)
            {
                this.resetDrag();
            }
            else if (this.dragEvent == 0)
            {
                this.dragMode = extractDragMode(clickedButton);

                if (isValidDragMode(this.dragMode, playerIn))
                {
                    this.dragEvent = 1;
                    this.dragSlots.clear();
                }
                else
                {
                    this.resetDrag();
                }
            }
            else if (this.dragEvent == 1)
            {
                Slot slot = this.inventorySlots.get(slotId);

                if (slot != null
                        && canAddItemToSlot(slot, inventory.getItemStack(), true)
                        && slot.isItemValid(inventory.getItemStack())
                        && inventory.getItemStack().stackSize > this.dragSlots.size()
                        && this.canDragIntoSlot(slot))
                {
                    this.dragSlots.add(slot);
                }
            }
            else if (this.dragEvent == 2)
            {
                if (!this.dragSlots.isEmpty())
                {
                    ItemStack heldStackCopy = inventory.getItemStack().copy();
                    int stackSize = inventory.getItemStack().stackSize;

                    for (Slot dragSlot : this.dragSlots)
                    {
                        if (dragSlot != null
                                && canAddItemToSlot(dragSlot, inventory.getItemStack(), true)
                                && dragSlot.isItemValid(inventory.getItemStack())
                                && inventory.getItemStack().stackSize >= this.dragSlots.size()
                                && this.canDragIntoSlot(dragSlot))
                        {
                            ItemStack placedStack = heldStackCopy.copy();
                            int slotStackSize = dragSlot.getHasStack() ? dragSlot.getStack().stackSize : 0;
                            computeStackSize(this.dragSlots, this.dragMode, placedStack, slotStackSize);

                            if (placedStack.stackSize > placedStack.getMaxStackSize())
                            {
                                placedStack.stackSize = placedStack.getMaxStackSize();
                            }

                            if (placedStack.stackSize > dragSlot.getItemStackLimit(placedStack))
                            {
                                placedStack.stackSize = dragSlot.getItemStackLimit(placedStack);
                            }

                            stackSize -= placedStack.stackSize - slotStackSize;
                            dragSlot.putStack(placedStack);
                        }
                    }

                    heldStackCopy.stackSize = stackSize;

                    if (heldStackCopy.stackSize <= 0)
                    {
                        heldStackCopy = null;
                    }

                    inventory.setItemStack(heldStackCopy);
                }

                this.resetDrag();
            }
            else
            {
                this.resetDrag();
            }
        }
        else if (this.dragEvent != 0)
        {
            this.resetDrag();
        }
        else if ((mode == 0 || mode == 1) && (clickedButton == 0 || clickedButton == 1))
        {
            if (slotId == -999)
            {
                if (inventory.getItemStack() != null)
                {
                    if (clickedButton == 0)
                    {
                        playerIn.dropPlayerItemWithRandomChoice(inventory.getItemStack(), true);
                        inventory.setItemStack(null);
                    }

                    if (clickedButton == 1)
                    {
                        playerIn.dropPlayerItemWithRandomChoice(inventory.getItemStack().splitStack(1), true);

                        if (inventory.getItemStack().stackSize == 0)
                        {
                            inventory.setItemStack(null);
                        }
                    }
                }
            }
            else if (mode == 1)
            {
                if (slotId < 0)
                {
                    return null;
                }

                Slot quickMoveSlot = this.inventorySlots.get(slotId);

                if (quickMoveSlot != null && quickMoveSlot.canTakeStack(playerIn))
                {
                    ItemStack transferredStack = this.transferStackInSlot(playerIn, slotId);

                    if (transferredStack != null)
                    {
                        Item item = transferredStack.getItem();
                        itemStack = transferredStack.copy();

                        if (quickMoveSlot.getStack() != null && quickMoveSlot.getStack().getItem() == item)
                        {
                            this.retrySlotClick(slotId, clickedButton, true, playerIn);
                        }
                    }
                }
            }
            else
            {
                if (slotId < 0)
                {
                    return null;
                }

                Slot clickedSlot = this.inventorySlots.get(slotId);

                if (clickedSlot != null)
                {
                    ItemStack stack = clickedSlot.getStack();
                    ItemStack heldStack = inventory.getItemStack();

                    if (stack != null)
                    {
                        itemStack = stack.copy();
                    }

                    if (stack == null)
                    {
                        if (heldStack != null && clickedSlot.isItemValid(heldStack))
                        {
                            int amount = clickedButton == 0 ? heldStack.stackSize : 1;

                            if (amount > clickedSlot.getItemStackLimit(heldStack))
                            {
                                amount = clickedSlot.getItemStackLimit(heldStack);
                            }

                            if (heldStack.stackSize >= amount)
                            {
                                clickedSlot.putStack(heldStack.splitStack(amount));
                            }

                            if (heldStack.stackSize == 0)
                            {
                                inventory.setItemStack(null);
                            }
                        }
                    }
                    else if (clickedSlot.canTakeStack(playerIn))
                    {
                        if (heldStack == null)
                        {
                            int pickupAmount = clickedButton == 0 ? stack.stackSize : (stack.stackSize + 1) / 2;
                            ItemStack takenStack = clickedSlot.decrStackSize(pickupAmount);
                            inventory.setItemStack(takenStack);

                            if (stack.stackSize == 0)
                            {
                                clickedSlot.putStack(null);
                            }

                            clickedSlot.onPickupFromSlot(playerIn, inventory.getItemStack());
                        }
                        else if (clickedSlot.isItemValid(heldStack))
                        {
                            if (stack.getItem() == heldStack.getItem()
                                    && stack.getMetadata() == heldStack.getMetadata()
                                    && ItemStack.areItemStackTagsEqual(stack, heldStack))
                            {
                                int mergeAmount = clickedButton == 0 ? heldStack.stackSize : 1;

                                if (mergeAmount > clickedSlot.getItemStackLimit(heldStack) - stack.stackSize)
                                {
                                    mergeAmount = clickedSlot.getItemStackLimit(heldStack) - stack.stackSize;
                                }

                                if (mergeAmount > heldStack.getMaxStackSize() - stack.stackSize)
                                {
                                    mergeAmount = heldStack.getMaxStackSize() - stack.stackSize;
                                }

                                heldStack.splitStack(mergeAmount);

                                if (heldStack.stackSize == 0)
                                {
                                    inventory.setItemStack(null);
                                }

                                stack.stackSize += mergeAmount;
                            }
                            else if (heldStack.stackSize <= clickedSlot.getItemStackLimit(heldStack))
                            {
                                clickedSlot.putStack(heldStack);
                                inventory.setItemStack(stack);
                            }
                        }
                        else if (stack.getItem() == heldStack.getItem()
                                 && heldStack.getMaxStackSize() > 1
                                 && (!stack.getHasSubtypes() || stack.getMetadata() == heldStack.getMetadata())
                                 && ItemStack.areItemStackTagsEqual(stack, heldStack))
                        {
                            int slotItemCount = stack.stackSize;

                            if (slotItemCount > 0 && slotItemCount + heldStack.stackSize <= heldStack.getMaxStackSize())
                            {
                                heldStack.stackSize += slotItemCount;
                                stack = clickedSlot.decrStackSize(slotItemCount);

                                if (stack.stackSize == 0)
                                {
                                    clickedSlot.putStack(null);
                                }

                                clickedSlot.onPickupFromSlot(playerIn, inventory.getItemStack());
                            }
                        }
                    }

                    clickedSlot.onSlotChanged();
                }
            }
        }
        else if (mode == 2 && clickedButton >= 0 && clickedButton < 9)
        {
            Slot swapSlot = this.inventorySlots.get(slotId);

            if (swapSlot.canTakeStack(playerIn))
            {
                ItemStack stackInSlot = inventory.getStackInSlot(clickedButton);
                boolean canSwap = stackInSlot == null || swapSlot.inventory == inventory && swapSlot.isItemValid(stackInSlot);
                int firstEmptySlot = -1;

                if (!canSwap)
                {
                    firstEmptySlot = inventory.getFirstEmptyStack();
                    canSwap |= firstEmptySlot > -1;
                }

                if (swapSlot.getHasStack() && canSwap)
                {
                    ItemStack clickedSlotStack = swapSlot.getStack();
                    inventory.setInventorySlotContents(clickedButton, clickedSlotStack.copy());

                    if ((swapSlot.inventory != inventory || !swapSlot.isItemValid(stackInSlot)) && stackInSlot != null)
                    {
                        if (firstEmptySlot > -1)
                        {
                            inventory.addItemStackToInventory(stackInSlot);
                            swapSlot.decrStackSize(clickedSlotStack.stackSize);
                            swapSlot.putStack(null);
                            swapSlot.onPickupFromSlot(playerIn, clickedSlotStack);
                        }
                    }
                    else
                    {
                        swapSlot.decrStackSize(clickedSlotStack.stackSize);
                        swapSlot.putStack(stackInSlot);
                        swapSlot.onPickupFromSlot(playerIn, clickedSlotStack);
                    }
                }
                else if (!swapSlot.getHasStack() && stackInSlot != null && swapSlot.isItemValid(stackInSlot))
                {
                    inventory.setInventorySlotContents(clickedButton, null);
                    swapSlot.putStack(stackInSlot);
                }
            }
        }
        else if (mode == 3 && playerIn.capabilities.isCreativeMode && inventory.getItemStack() == null && slotId >= 0)
        {
            Slot cloneSlot = this.inventorySlots.get(slotId);

            if (cloneSlot != null && cloneSlot.getHasStack())
            {
                ItemStack clonedStack = cloneSlot.getStack().copy();
                clonedStack.stackSize = clonedStack.getMaxStackSize();
                inventory.setItemStack(clonedStack);
            }
        }
        else if (mode == 4 && inventory.getItemStack() == null && slotId >= 0)
        {
            Slot dropSlot = this.inventorySlots.get(slotId);

            if (dropSlot != null && dropSlot.getHasStack() && dropSlot.canTakeStack(playerIn))
            {
                ItemStack droppedStack = dropSlot.decrStackSize(clickedButton == 0 ? 1 : dropSlot.getStack().stackSize);
                dropSlot.onPickupFromSlot(playerIn, droppedStack);
                playerIn.dropPlayerItemWithRandomChoice(droppedStack, true);
            }
        }
        else if (mode == 6 && slotId >= 0)
        {
            Slot doubleClickedSlot = this.inventorySlots.get(slotId);
            ItemStack collectingStack = inventory.getItemStack();

            if (collectingStack != null && (doubleClickedSlot == null || !doubleClickedSlot.getHasStack() || !doubleClickedSlot.canTakeStack(playerIn)))
            {
                int startSlot = clickedButton == 0 ? 0 : this.inventorySlots.size() - 1;
                int slotStep = clickedButton == 0 ? 1 : -1;

                for (int index = 0; index < 2; index++)
                {
                    for (int slotIndex = startSlot; slotIndex >= 0 && slotIndex < this.inventorySlots.size() && collectingStack.stackSize < collectingStack.getMaxStackSize(); slotIndex += slotStep)
                    {
                        Slot collectSourceSlot = this.inventorySlots.get(slotIndex);

                        if (collectSourceSlot.getHasStack()
                                && canAddItemToSlot(collectSourceSlot, collectingStack, true)
                                && collectSourceSlot.canTakeStack(playerIn)
                                && this.canMergeSlot(collectingStack, collectSourceSlot)
                                && (index != 0 || collectSourceSlot.getStack().stackSize != collectSourceSlot.getStack().getMaxStackSize()))
                        {
                            int collectAmount = Math.min(collectingStack.getMaxStackSize() - collectingStack.stackSize, collectSourceSlot.getStack().stackSize);
                            ItemStack collectedStack = collectSourceSlot.decrStackSize(collectAmount);
                            collectingStack.stackSize += collectAmount;

                            if (collectedStack.stackSize <= 0)
                            {
                                collectSourceSlot.putStack(null);
                            }

                            collectSourceSlot.onPickupFromSlot(playerIn, collectedStack);
                        }
                    }
                }
            }

            this.detectAndSendChanges();
        }

        return itemStack;
    }

    public boolean canMergeSlot(ItemStack stack, Slot slotIn)
    {
        return true;
    }

    protected void retrySlotClick(int slotId, int clickedButton, boolean mode, EntityPlayer playerIn)
    {
        this.slotClick(slotId, clickedButton, 1, playerIn);
    }

    public void onContainerClosed(EntityPlayer playerIn)
    {
        InventoryPlayer inventory = playerIn.inventory;

        if (inventory.getItemStack() != null)
        {
            playerIn.dropPlayerItemWithRandomChoice(inventory.getItemStack(), false);
            inventory.setItemStack(null);
        }
    }

    public void onCraftMatrixChanged(IInventory inventoryIn)
    {
        this.detectAndSendChanges();
    }

    public void putStackInSlot(int slotID, ItemStack stack)
    {
        this.getSlot(slotID).putStack(stack);
    }

    public void putStacksInSlots(ItemStack[] itemStacks)
    {
        for (int index = 0; index < itemStacks.length; index++)
        {
            this.getSlot(index).putStack(itemStacks[index]);
        }
    }

    public void updateProgressBar(int id, int data)
    {
    }

    public short getNextTransactionID(InventoryPlayer inventoryPlayer)
    {
        this.transactionID++;
        return this.transactionID;
    }

    public boolean getCanCraft(EntityPlayer player)
    {
        return !this.playerList.contains(player);
    }

    public void setCanCraft(EntityPlayer player, boolean canCraft)
    {
        if (canCraft)
        {
            this.playerList.remove(player);
        }
        else
        {
            this.playerList.add(player);
        }
    }

    public abstract boolean canInteractWith(EntityPlayer playerIn);

    protected boolean mergeItemStack(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection)
    {
        boolean merged = false;
        int slotIndex = startIndex;

        if (reverseDirection)
        {
            slotIndex = endIndex - 1;
        }

        if (stack.isStackable())
        {
            while (stack.stackSize > 0 && (!reverseDirection && slotIndex < endIndex || reverseDirection && slotIndex >= startIndex))
            {
                Slot slot = this.inventorySlots.get(slotIndex);
                ItemStack slotStack = slot.getStack();

                if (slotStack != null
                        && slotStack.getItem() == stack.getItem()
                        && (!stack.getHasSubtypes() || stack.getMetadata() == slotStack.getMetadata())
                        && ItemStack.areItemStackTagsEqual(stack, slotStack))
                {
                    int stackSize = slotStack.stackSize + stack.stackSize;

                    if (stackSize <= stack.getMaxStackSize())
                    {
                        stack.stackSize = 0;
                        slotStack.stackSize = stackSize;
                        slot.onSlotChanged();
                        merged = true;
                    }
                    else if (slotStack.stackSize < stack.getMaxStackSize())
                    {
                        stack.stackSize = stack.stackSize - (stack.getMaxStackSize() - slotStack.stackSize);
                        slotStack.stackSize = stack.getMaxStackSize();
                        slot.onSlotChanged();
                        merged = true;
                    }
                }

                if (reverseDirection)
                {
                    slotIndex--;
                }
                else
                {
                    slotIndex++;
                }
            }
        }

        if (stack.stackSize > 0)
        {
            if (reverseDirection)
            {
                slotIndex = endIndex - 1;
            }
            else
            {
                slotIndex = startIndex;
            }

            while (!reverseDirection && slotIndex < endIndex || reverseDirection && slotIndex >= startIndex)
            {
                Slot candidateSlot = this.inventorySlots.get(slotIndex);
                ItemStack candidateStack = candidateSlot.getStack();

                if (candidateStack == null)
                {
                    candidateSlot.putStack(stack.copy());
                    candidateSlot.onSlotChanged();
                    stack.stackSize = 0;
                    merged = true;
                    break;
                }

                if (reverseDirection)
                {
                    slotIndex--;
                }
                else
                {
                    slotIndex++;
                }
            }
        }

        return merged;
    }

    public static int extractDragMode(int eventButton)
    {
        return eventButton >> 2 & 3;
    }

    public static int getDragEvent(int clickedButton)
    {
        return clickedButton & 3;
    }

    /**
     * Packs a drag event (low two bits) and a drag mode (next two bits) into the mouse button value sent with a drag
     * click.
     */
    public static int getDragClickButton(int dragEventIn, int dragModeIn)
    {
        return dragEventIn & 3 | (dragModeIn & 3) << 2;
    }

    public static boolean isValidDragMode(int dragModeIn, EntityPlayer player)
    {
        if (dragModeIn == 0)
        {
            return true;
        }
        else
        {
            return dragModeIn == 1 ? true : dragModeIn == 2 && player.capabilities.isCreativeMode;
        }
    }

    protected void resetDrag()
    {
        this.dragEvent = 0;
        this.dragSlots.clear();
    }

    public static boolean canAddItemToSlot(Slot slotIn, ItemStack stack, boolean stackSizeMatters)
    {
        boolean canAdd = slotIn == null || !slotIn.getHasStack();

        if (slotIn != null
                && slotIn.getHasStack()
                && stack != null
                && stack.isItemEqual(slotIn.getStack())
                && ItemStack.areItemStackTagsEqual(slotIn.getStack(), stack))
        {
            int addedCount = stackSizeMatters ? 0 : stack.stackSize;
            canAdd |= slotIn.getStack().stackSize + addedCount <= stack.getMaxStackSize();
        }

        return canAdd;
    }

    public static void computeStackSize(Set<Slot> dragSlotsIn, int dragModeIn, ItemStack stack, int slotStackSize)
    {
        switch (dragModeIn)
        {
            case 0:
                stack.stackSize = MathHelper.floor_float((float)stack.stackSize / dragSlotsIn.size());
                break;

            case 1:
                stack.stackSize = 1;
                break;

            case 2:
                stack.stackSize = stack.getItem().getItemStackLimit();
        }

        stack.stackSize += slotStackSize;
    }

    public boolean canDragIntoSlot(Slot slotIn)
    {
        return true;
    }

    public static int calcRedstone(TileEntity te)
    {
        return te instanceof IInventory ? calcRedstoneFromInventory((IInventory)te) : 0;
    }

    public static int calcRedstoneFromInventory(IInventory inv)
    {
        if (inv == null)
        {
            return 0;
        }

        int filledSlots = 0;
        float fullness = 0.0F;

        for (int index = 0; index < inv.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = inv.getStackInSlot(index);

            if (stackInSlot != null)
            {
                fullness += (float)stackInSlot.stackSize / Math.min(inv.getInventoryStackLimit(), stackInSlot.getMaxStackSize());
                filledSlots++;
            }
        }

        fullness /= inv.getSizeInventory();
        return MathHelper.floor_float(fullness * 14.0F) + (filledSlots > 0 ? 1 : 0);
    }
}
