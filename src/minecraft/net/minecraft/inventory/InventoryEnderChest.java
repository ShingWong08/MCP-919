package net.minecraft.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityEnderChest;

public class InventoryEnderChest extends InventoryBasic
{
    private TileEntityEnderChest associatedChest;

    public InventoryEnderChest()
    {
        super("container.enderchest", false, 27);
    }

    public void setChestTileEntity(TileEntityEnderChest chestTileEntity)
    {
        this.associatedChest = chestTileEntity;
    }

    public void loadInventoryFromNBT(NBTTagList nbtTagList)
    {
        for (int index = 0; index < this.getSizeInventory(); index++)
        {
            this.setInventorySlotContents(index, null);
        }

        for (int tagIndex = 0; tagIndex < nbtTagList.tagCount(); tagIndex++)
        {
            NBTTagCompound compoundTagAt = nbtTagList.getCompoundTagAt(tagIndex);
            int slotIndex = compoundTagAt.getByte("Slot") & 255;

            if (slotIndex >= 0 && slotIndex < this.getSizeInventory())
            {
                this.setInventorySlotContents(slotIndex, ItemStack.loadItemStackFromNBT(compoundTagAt));
            }
        }
    }

    public NBTTagList saveInventoryToNBT()
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (int index = 0; index < this.getSizeInventory(); index++)
        {
            ItemStack stackInSlot = this.getStackInSlot(index);

            if (stackInSlot != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setByte("Slot", (byte)index);
                stackInSlot.writeToNBT(nbtTagCompound);
                nbtTagList.appendTag(nbtTagCompound);
            }
        }

        return nbtTagList;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player)
    {
        return this.associatedChest != null && !this.associatedChest.canBeUsed(player) ? false : super.isUseableByPlayer(player);
    }

    @Override
    public void openInventory(EntityPlayer player)
    {
        if (this.associatedChest != null)
        {
            this.associatedChest.openChest();
        }

        super.openInventory(player);
    }

    @Override
    public void closeInventory(EntityPlayer player)
    {
        if (this.associatedChest != null)
        {
            this.associatedChest.closeChest();
        }

        super.closeInventory(player);
        this.associatedChest = null;
    }
}
