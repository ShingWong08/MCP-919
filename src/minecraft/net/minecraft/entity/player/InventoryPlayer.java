package net.minecraft.entity.player;

import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ReportedException;

public class InventoryPlayer implements IInventory
{
    public ItemStack[] mainInventory = new ItemStack[36];
    public ItemStack[] armorInventory = new ItemStack[4];
    public int currentItem;
    public EntityPlayer player;
    private ItemStack itemStack;
    public boolean inventoryChanged;

    public InventoryPlayer(EntityPlayer playerIn)
    {
        this.player = playerIn;
    }

    public ItemStack getCurrentItem()
    {
        return this.currentItem < 9 && this.currentItem >= 0 ? this.mainInventory[this.currentItem] : null;
    }

    public static int getHotbarSize()
    {
        return 9;
    }

    private int getInventorySlotContainItem(Item itemIn)
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            if (this.mainInventory[index] != null && this.mainInventory[index].getItem() == itemIn)
            {
                return index;
            }
        }

        return -1;
    }

    private int getInventorySlotContainItemAndDamage(Item itemIn, int metadataIn)
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            if (this.mainInventory[index] != null && this.mainInventory[index].getItem() == itemIn && this.mainInventory[index].getMetadata() == metadataIn)
            {
                return index;
            }
        }

        return -1;
    }

    private int storeItemStack(ItemStack itemStackIn)
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            if (this.mainInventory[index] != null
                    && this.mainInventory[index].getItem() == itemStackIn.getItem()
                    && this.mainInventory[index].isStackable()
                    && this.mainInventory[index].stackSize < this.mainInventory[index].getMaxStackSize()
                    && this.mainInventory[index].stackSize < this.getInventoryStackLimit()
                    && (!this.mainInventory[index].getHasSubtypes() || this.mainInventory[index].getMetadata() == itemStackIn.getMetadata())
                    && ItemStack.areItemStackTagsEqual(this.mainInventory[index], itemStackIn))
            {
                return index;
            }
        }

        return -1;
    }

    public int getFirstEmptyStack()
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            if (this.mainInventory[index] == null)
            {
                return index;
            }
        }

        return -1;
    }

    public void setCurrentItem(Item itemIn, int metadataIn, boolean isMetaSpecific, boolean createIfMissing)
    {
        ItemStack currentItem = this.getCurrentItem();
        int matchingSlot = isMetaSpecific ? this.getInventorySlotContainItemAndDamage(itemIn, metadataIn) : this.getInventorySlotContainItem(itemIn);

        if (matchingSlot >= 0 && matchingSlot < 9)
        {
            this.currentItem = matchingSlot;
        }
        else if (createIfMissing && itemIn != null)
        {
            int firstEmptyStack = this.getFirstEmptyStack();

            if (firstEmptyStack >= 0 && firstEmptyStack < 9)
            {
                this.currentItem = firstEmptyStack;
            }

            if (currentItem == null || !currentItem.isItemEnchantable() || this.getInventorySlotContainItemAndDamage(currentItem.getItem(), currentItem.getItemDamage()) != this.currentItem)
            {
                int inventorySlotContainItemAndDamage = this.getInventorySlotContainItemAndDamage(itemIn, metadataIn);
                int amount;

                if (inventorySlotContainItemAndDamage >= 0)
                {
                    amount = this.mainInventory[inventorySlotContainItemAndDamage].stackSize;
                    this.mainInventory[inventorySlotContainItemAndDamage] = this.mainInventory[this.currentItem];
                }
                else
                {
                    amount = 1;
                }

                this.mainInventory[this.currentItem] = new ItemStack(itemIn, amount, metadataIn);
            }
        }
    }

    public void changeCurrentItem(int direction)
    {
        if (direction > 0)
        {
            direction = 1;
        }

        if (direction < 0)
        {
            direction = -1;
        }

        this.currentItem -= direction;

        while (this.currentItem < 0)
        {
            this.currentItem += 9;
        }

        while (this.currentItem >= 9)
        {
            this.currentItem -= 9;
        }
    }

    public int clearMatchingItems(Item itemIn, int metadataIn, int removeCount, NBTTagCompound itemNBT)
    {
        int totalRemoved = 0;

        for (int index = 0; index < this.mainInventory.length; index++)
        {
            ItemStack itemStack = this.mainInventory[index];

            if (itemStack != null
                    && (itemIn == null || itemStack.getItem() == itemIn)
                    && (metadataIn <= -1 || itemStack.getMetadata() == metadataIn)
                    && (itemNBT == null || NBTUtil.areNBTEquals(itemNBT, itemStack.getTagCompound(), true)))
            {
                int slotRemoveAmount = removeCount <= 0 ? itemStack.stackSize : Math.min(removeCount - totalRemoved, itemStack.stackSize);
                totalRemoved += slotRemoveAmount;

                if (removeCount != 0)
                {
                    this.mainInventory[index].stackSize -= slotRemoveAmount;

                    if (this.mainInventory[index].stackSize == 0)
                    {
                        this.mainInventory[index] = null;
                    }

                    if (removeCount > 0 && totalRemoved >= removeCount)
                    {
                        return totalRemoved;
                    }
                }
            }
        }

        for (int armorIndex = 0; armorIndex < this.armorInventory.length; armorIndex++)
        {
            ItemStack armorStack = this.armorInventory[armorIndex];

            if (armorStack != null
                    && (itemIn == null || armorStack.getItem() == itemIn)
                    && (metadataIn <= -1 || armorStack.getMetadata() == metadataIn)
                    && (itemNBT == null || NBTUtil.areNBTEquals(itemNBT, armorStack.getTagCompound(), false)))
            {
                int armorRemoveAmount = removeCount <= 0 ? armorStack.stackSize : Math.min(removeCount - totalRemoved, armorStack.stackSize);
                totalRemoved += armorRemoveAmount;

                if (removeCount != 0)
                {
                    this.armorInventory[armorIndex].stackSize -= armorRemoveAmount;

                    if (this.armorInventory[armorIndex].stackSize == 0)
                    {
                        this.armorInventory[armorIndex] = null;
                    }

                    if (removeCount > 0 && totalRemoved >= removeCount)
                    {
                        return totalRemoved;
                    }
                }
            }
        }

        if (this.itemStack != null)
        {
            if (itemIn != null && this.itemStack.getItem() != itemIn)
            {
                return totalRemoved;
            }

            if (metadataIn > -1 && this.itemStack.getMetadata() != metadataIn)
            {
                return totalRemoved;
            }

            if (itemNBT != null && !NBTUtil.areNBTEquals(itemNBT, this.itemStack.getTagCompound(), false))
            {
                return totalRemoved;
            }

            int cursorRemoveAmount = removeCount <= 0 ? this.itemStack.stackSize : Math.min(removeCount - totalRemoved, this.itemStack.stackSize);
            totalRemoved += cursorRemoveAmount;

            if (removeCount != 0)
            {
                this.itemStack.stackSize -= cursorRemoveAmount;

                if (this.itemStack.stackSize == 0)
                {
                    this.itemStack = null;
                }

                if (removeCount > 0 && totalRemoved >= removeCount)
                {
                    return totalRemoved;
                }
            }
        }

        return totalRemoved;
    }

    private int storePartialItemStack(ItemStack itemStackIn)
    {
        Item item = itemStackIn.getItem();
        int stackSize = itemStackIn.stackSize;
        int targetSlot = this.storeItemStack(itemStackIn);

        if (targetSlot < 0)
        {
            targetSlot = this.getFirstEmptyStack();
        }

        if (targetSlot < 0)
        {
            return stackSize;
        }

        if (this.mainInventory[targetSlot] == null)
        {
            this.mainInventory[targetSlot] = new ItemStack(item, 0, itemStackIn.getMetadata());

            if (itemStackIn.hasTagCompound())
            {
                this.mainInventory[targetSlot].setTagCompound((NBTTagCompound)itemStackIn.getTagCompound().copy());
            }
        }

        int transferAmount = stackSize;

        if (transferAmount > this.mainInventory[targetSlot].getMaxStackSize() - this.mainInventory[targetSlot].stackSize)
        {
            transferAmount = this.mainInventory[targetSlot].getMaxStackSize() - this.mainInventory[targetSlot].stackSize;
        }

        if (transferAmount > this.getInventoryStackLimit() - this.mainInventory[targetSlot].stackSize)
        {
            transferAmount = this.getInventoryStackLimit() - this.mainInventory[targetSlot].stackSize;
        }

        if (transferAmount == 0)
        {
            return stackSize;
        }

        stackSize -= transferAmount;
        this.mainInventory[targetSlot].stackSize += transferAmount;
        this.mainInventory[targetSlot].animationsToGo = 5;
        return stackSize;
    }

    public void decrementAnimations()
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            if (this.mainInventory[index] != null)
            {
                this.mainInventory[index].updateAnimation(this.player.worldObj, this.player, index, this.currentItem == index);
            }
        }
    }

    public boolean consumeInventoryItem(Item itemIn)
    {
        int inventorySlotContainItem = this.getInventorySlotContainItem(itemIn);

        if (inventorySlotContainItem < 0)
        {
            return false;
        }

        if (--this.mainInventory[inventorySlotContainItem].stackSize <= 0)
        {
            this.mainInventory[inventorySlotContainItem] = null;
        }

        return true;
    }

    public boolean hasItem(Item itemIn)
    {
        int inventorySlotContainItem = this.getInventorySlotContainItem(itemIn);
        return inventorySlotContainItem >= 0;
    }

    public boolean addItemStackToInventory(final ItemStack itemStackIn)
    {
        if (itemStackIn != null && itemStackIn.stackSize != 0 && itemStackIn.getItem() != null)
        {
            try
            {
                if (itemStackIn.isItemDamaged())
                {
                    int firstEmptyStack = this.getFirstEmptyStack();

                    if (firstEmptyStack >= 0)
                    {
                        this.mainInventory[firstEmptyStack] = ItemStack.copyItemStack(itemStackIn);
                        this.mainInventory[firstEmptyStack].animationsToGo = 5;
                        itemStackIn.stackSize = 0;
                        return true;
                    }
                    else if (this.player.capabilities.isCreativeMode)
                    {
                        itemStackIn.stackSize = 0;
                        return true;
                    }
                    else
                    {
                        return false;
                    }
                }
                else
                {
                    int previousStackSize;

                    do
                    {
                        previousStackSize = itemStackIn.stackSize;
                        itemStackIn.stackSize = this.storePartialItemStack(itemStackIn);
                    }
                    while (itemStackIn.stackSize > 0 && itemStackIn.stackSize < previousStackSize);

                    if (itemStackIn.stackSize == previousStackSize && this.player.capabilities.isCreativeMode)
                    {
                        itemStackIn.stackSize = 0;
                        return true;
                    }
                    else
                    {
                        return itemStackIn.stackSize < previousStackSize;
                    }
                }
            }
            catch (Throwable throwable)
            {
                CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Adding item to inventory");
                CrashReportCategory crashReportCategory = crashReport.makeCategory("Item being added");
                crashReportCategory.addCrashSection("Item ID", Item.getIdFromItem(itemStackIn.getItem()));
                crashReportCategory.addCrashSection("Item data", itemStackIn.getMetadata());
                crashReportCategory.addCrashSectionCallable("Item name", new Callable<String>()
                {
                    public String call() throws Exception
                    {
                        return itemStackIn.getDisplayName();
                    }
                });
                throw new ReportedException(crashReport);
            }
        }
        else
        {
            return false;
        }
    }

    @Override
    public ItemStack decrStackSize(int index, int count)
    {
        ItemStack[] mainInventory = this.mainInventory;

        if (index >= this.mainInventory.length)
        {
            mainInventory = this.armorInventory;
            index -= this.mainInventory.length;
        }

        if (mainInventory[index] != null)
        {
            if (mainInventory[index].stackSize <= count)
            {
                ItemStack itemStack = mainInventory[index];
                mainInventory[index] = null;
                return itemStack;
            }

            ItemStack splitOffStack = mainInventory[index].splitStack(count);

            if (mainInventory[index].stackSize == 0)
            {
                mainInventory[index] = null;
            }

            return splitOffStack;
        }
        else
        {
            return null;
        }
    }

    @Override
    public ItemStack removeStackFromSlot(int index)
    {
        ItemStack[] mainInventory = this.mainInventory;

        if (index >= this.mainInventory.length)
        {
            mainInventory = this.armorInventory;
            index -= this.mainInventory.length;
        }

        if (mainInventory[index] != null)
        {
            ItemStack itemStack = mainInventory[index];
            mainInventory[index] = null;
            return itemStack;
        }
        else
        {
            return null;
        }
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack)
    {
        ItemStack[] mainInventory = this.mainInventory;

        if (index >= mainInventory.length)
        {
            index -= mainInventory.length;
            mainInventory = this.armorInventory;
        }

        mainInventory[index] = stack;
    }

    public float getStrVsBlock(Block blockIn)
    {
        float digStrength = 1.0F;

        if (this.mainInventory[this.currentItem] != null)
        {
            digStrength *= this.mainInventory[this.currentItem].getStrVsBlock(blockIn);
        }

        return digStrength;
    }

    public NBTTagList writeToNBT(NBTTagList nbtTagListIn)
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            if (this.mainInventory[index] != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setByte("Slot", (byte)index);
                this.mainInventory[index].writeToNBT(nbtTagCompound);
                nbtTagListIn.appendTag(nbtTagCompound);
            }
        }

        for (int armorIndex = 0; armorIndex < this.armorInventory.length; armorIndex++)
        {
            if (this.armorInventory[armorIndex] != null)
            {
                NBTTagCompound armorSlotTag = new NBTTagCompound();
                armorSlotTag.setByte("Slot", (byte)(armorIndex + 100));
                this.armorInventory[armorIndex].writeToNBT(armorSlotTag);
                nbtTagListIn.appendTag(armorSlotTag);
            }
        }

        return nbtTagListIn;
    }

    public void readFromNBT(NBTTagList nbtTagListIn)
    {
        this.mainInventory = new ItemStack[36];
        this.armorInventory = new ItemStack[4];

        for (int index = 0; index < nbtTagListIn.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = nbtTagListIn.getCompoundTagAt(index);
            int slot = compoundTagAt.getByte("Slot") & 255;
            ItemStack itemStack = ItemStack.loadItemStackFromNBT(compoundTagAt);

            if (itemStack != null)
            {
                if (slot >= 0 && slot < this.mainInventory.length)
                {
                    this.mainInventory[slot] = itemStack;
                }

                if (slot >= 100 && slot < this.armorInventory.length + 100)
                {
                    this.armorInventory[slot - 100] = itemStack;
                }
            }
        }
    }

    @Override
    public int getSizeInventory()
    {
        return this.mainInventory.length + 4;
    }

    @Override
    public ItemStack getStackInSlot(int index)
    {
        ItemStack[] mainInventory = this.mainInventory;

        if (index >= mainInventory.length)
        {
            index -= mainInventory.length;
            mainInventory = this.armorInventory;
        }

        return mainInventory[index];
    }

    @Override
    public String getName()
    {
        return "container.inventory";
    }

    @Override
    public boolean hasCustomName()
    {
        return false;
    }

    @Override
    public IChatComponent getDisplayName()
    {
        return this.hasCustomName() ? new ChatComponentText(this.getName()) : new ChatComponentTranslation(this.getName());
    }

    @Override
    public int getInventoryStackLimit()
    {
        return 64;
    }

    public boolean canHeldItemHarvest(Block blockIn)
    {
        if (blockIn.getMaterial().isToolNotRequired())
        {
            return true;
        }

        ItemStack stackInSlot = this.getStackInSlot(this.currentItem);
        return stackInSlot != null ? stackInSlot.canHarvestBlock(blockIn) : false;
    }

    public ItemStack armorItemInSlot(int slotIn)
    {
        return this.armorInventory[slotIn];
    }

    public int getTotalArmorValue()
    {
        int totalArmor = 0;

        for (int index = 0; index < this.armorInventory.length; index++)
        {
            if (this.armorInventory[index] != null && this.armorInventory[index].getItem() instanceof ItemArmor)
            {
                int damageReduceAmount = ((ItemArmor)this.armorInventory[index].getItem()).damageReduceAmount;
                totalArmor += damageReduceAmount;
            }
        }

        return totalArmor;
    }

    public void damageArmor(float damage)
    {
        damage /= 4.0F;

        if (damage < 1.0F)
        {
            damage = 1.0F;
        }

        for (int index = 0; index < this.armorInventory.length; index++)
        {
            if (this.armorInventory[index] != null && this.armorInventory[index].getItem() instanceof ItemArmor)
            {
                this.armorInventory[index].damageItem((int)damage, this.player);

                if (this.armorInventory[index].stackSize == 0)
                {
                    this.armorInventory[index] = null;
                }
            }
        }
    }

    public void dropAllItems()
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            if (this.mainInventory[index] != null)
            {
                this.player.dropItem(this.mainInventory[index], true, false);
                this.mainInventory[index] = null;
            }
        }

        for (int armorIndex = 0; armorIndex < this.armorInventory.length; armorIndex++)
        {
            if (this.armorInventory[armorIndex] != null)
            {
                this.player.dropItem(this.armorInventory[armorIndex], true, false);
                this.armorInventory[armorIndex] = null;
            }
        }
    }

    @Override
    public void markDirty()
    {
        this.inventoryChanged = true;
    }

    public void setItemStack(ItemStack itemStackIn)
    {
        this.itemStack = itemStackIn;
    }

    public ItemStack getItemStack()
    {
        return this.itemStack;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player)
    {
        return this.player.isDead ? false : !(player.getDistanceSqToEntity(this.player) > 64.0);
    }

    public boolean hasItemStack(ItemStack itemStackIn)
    {
        for (int index = 0; index < this.armorInventory.length; index++)
        {
            if (this.armorInventory[index] != null && this.armorInventory[index].isItemEqual(itemStackIn))
            {
                return true;
            }
        }

        for (int mainIndex = 0; mainIndex < this.mainInventory.length; mainIndex++)
        {
            if (this.mainInventory[mainIndex] != null && this.mainInventory[mainIndex].isItemEqual(itemStackIn))
            {
                return true;
            }
        }

        return false;
    }

    @Override
    public void openInventory(EntityPlayer player)
    {
    }

    @Override
    public void closeInventory(EntityPlayer player)
    {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack)
    {
        return true;
    }

    public void copyInventory(InventoryPlayer playerInventory)
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            this.mainInventory[index] = ItemStack.copyItemStack(playerInventory.mainInventory[index]);
        }

        for (int armorIndex = 0; armorIndex < this.armorInventory.length; armorIndex++)
        {
            this.armorInventory[armorIndex] = ItemStack.copyItemStack(playerInventory.armorInventory[armorIndex]);
        }

        this.currentItem = playerInventory.currentItem;
    }

    @Override
    public int getField(int id)
    {
        return 0;
    }

    @Override
    public void setField(int id, int value)
    {
    }

    @Override
    public int getFieldCount()
    {
        return 0;
    }

    @Override
    public void clear()
    {
        for (int index = 0; index < this.mainInventory.length; index++)
        {
            this.mainInventory[index] = null;
        }

        for (int armorIndex = 0; armorIndex < this.armorInventory.length; armorIndex++)
        {
            this.armorInventory[armorIndex] = null;
        }
    }
}
