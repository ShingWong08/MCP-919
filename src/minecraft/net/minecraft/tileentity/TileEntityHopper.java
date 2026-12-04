package net.minecraft.tileentity;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockHopper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerHopper;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class TileEntityHopper extends TileEntityLockable implements IHopper, ITickable
{
    private ItemStack[] inventory = new ItemStack[5];
    private String customName;
    private int transferCooldown = -1;

    @Override
    public void readFromNBT(NBTTagCompound compound)
    {
        super.readFromNBT(compound);
        NBTTagList tagList = compound.getTagList("Items", 10);
        this.inventory = new ItemStack[this.getSizeInventory()];

        if (compound.hasKey("CustomName", 8))
        {
            this.customName = compound.getString("CustomName");
        }

        this.transferCooldown = compound.getInteger("TransferCooldown");

        for (int index = 0; index < tagList.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
            int slot = compoundTagAt.getByte("Slot");

            if (slot >= 0 && slot < this.inventory.length)
            {
                this.inventory[slot] = ItemStack.loadItemStackFromNBT(compoundTagAt);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound)
    {
        super.writeToNBT(compound);
        NBTTagList nbtTagList = new NBTTagList();

        for (int index = 0; index < this.inventory.length; index++)
        {
            if (this.inventory[index] != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setByte("Slot", (byte)index);
                this.inventory[index].writeToNBT(nbtTagCompound);
                nbtTagList.appendTag(nbtTagCompound);
            }
        }

        compound.setTag("Items", nbtTagList);
        compound.setInteger("TransferCooldown", this.transferCooldown);

        if (this.hasCustomName())
        {
            compound.setString("CustomName", this.customName);
        }
    }

    @Override
    public void markDirty()
    {
        super.markDirty();
    }

    @Override
    public int getSizeInventory()
    {
        return this.inventory.length;
    }

    @Override
    public ItemStack getStackInSlot(int index)
    {
        return this.inventory[index];
    }

    @Override
    public ItemStack decrStackSize(int index, int count)
    {
        if (this.inventory[index] != null)
        {
            if (this.inventory[index].stackSize <= count)
            {
                ItemStack itemStack = this.inventory[index];
                this.inventory[index] = null;
                return itemStack;
            }

            ItemStack splitStack = this.inventory[index].splitStack(count);

            if (this.inventory[index].stackSize == 0)
            {
                this.inventory[index] = null;
            }

            return splitStack;
        }
        else
        {
            return null;
        }
    }

    @Override
    public ItemStack removeStackFromSlot(int index)
    {
        if (this.inventory[index] != null)
        {
            ItemStack itemStack = this.inventory[index];
            this.inventory[index] = null;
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
        this.inventory[index] = stack;

        if (stack != null && stack.stackSize > this.getInventoryStackLimit())
        {
            stack.stackSize = this.getInventoryStackLimit();
        }
    }

    @Override
    public String getName()
    {
        return this.hasCustomName() ? this.customName : "container.hopper";
    }

    @Override
    public boolean hasCustomName()
    {
        return this.customName != null && this.customName.length() > 0;
    }

    public void setCustomName(String customNameIn)
    {
        this.customName = customNameIn;
    }

    @Override
    public int getInventoryStackLimit()
    {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player)
    {
        return this.worldObj.getTileEntity(this.pos) != this
               ? false
               : !(
                   player.getDistanceSq(
                       this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5
                   )
                   > 64.0
               );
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

    @Override
    public void update()
    {
        if (this.worldObj != null && !this.worldObj.isRemote)
        {
            this.transferCooldown--;

            if (!this.isOnTransferCooldown())
            {
                this.setTransferCooldown(0);
                this.updateHopper();
            }
        }
    }

    public boolean updateHopper()
    {
        if (this.worldObj != null && !this.worldObj.isRemote)
        {
            if (!this.isOnTransferCooldown() && BlockHopper.isEnabled(this.getBlockMetadata()))
            {
                boolean hasTransferred = false;

                if (!this.isEmpty())
                {
                    hasTransferred = this.transferItemsOut();
                }

                if (!this.isFull())
                {
                    hasTransferred = captureDroppedItems(this) || hasTransferred;
                }

                if (hasTransferred)
                {
                    this.setTransferCooldown(8);
                    this.markDirty();
                    return true;
                }
            }

            return false;
        }
        else
        {
            return false;
        }
    }

    private boolean isEmpty()
    {
        for (ItemStack itemStack : this.inventory)
        {
            if (itemStack != null)
            {
                return false;
            }
        }

        return true;
    }

    private boolean isFull()
    {
        for (ItemStack itemStack : this.inventory)
        {
            if (itemStack == null || itemStack.stackSize != itemStack.getMaxStackSize())
            {
                return false;
            }
        }

        return true;
    }

    private boolean transferItemsOut()
    {
        IInventory inventory = this.getInventoryForHopperTransfer();

        if (inventory == null)
        {
            return false;
        }

        EnumFacing opposite = BlockHopper.getFacing(this.getBlockMetadata()).getOpposite();

        if (this.isInventoryFull(inventory, opposite))
        {
            return false;
        }

        for (int index = 0; index < this.getSizeInventory(); index++)
        {
            if (this.getStackInSlot(index) != null)
            {
                ItemStack itemStack = this.getStackInSlot(index).copy();
                ItemStack remainingStack = putStackInInventoryAllSlots(inventory, this.decrStackSize(index, 1), opposite);

                if (remainingStack == null || remainingStack.stackSize == 0)
                {
                    inventory.markDirty();
                    return true;
                }

                this.setInventorySlotContents(index, itemStack);
            }
        }

        return false;
    }

    private boolean isInventoryFull(IInventory inventoryIn, EnumFacing side)
    {
        if (inventoryIn instanceof ISidedInventory)
        {
            ISidedInventory sidedInventory = (ISidedInventory)inventoryIn;
            int[] slots = sidedInventory.getSlotsForFace(side);

            for (int index = 0; index < slots.length; index++)
            {
                ItemStack stackInSlot = sidedInventory.getStackInSlot(slots[index]);

                if (stackInSlot == null || stackInSlot.stackSize != stackInSlot.getMaxStackSize())
                {
                    return false;
                }
            }
        }
        else
        {
            int sizeInventory = inventoryIn.getSizeInventory();

            for (int slotIndex = 0; slotIndex < sizeInventory; slotIndex++)
            {
                ItemStack slotStack = inventoryIn.getStackInSlot(slotIndex);

                if (slotStack == null || slotStack.stackSize != slotStack.getMaxStackSize())
                {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean isInventoryEmpty(IInventory inventoryIn, EnumFacing side)
    {
        if (inventoryIn instanceof ISidedInventory)
        {
            ISidedInventory sidedInventory = (ISidedInventory)inventoryIn;
            int[] slots = sidedInventory.getSlotsForFace(side);

            for (int index = 0; index < slots.length; index++)
            {
                if (sidedInventory.getStackInSlot(slots[index]) != null)
                {
                    return false;
                }
            }
        }
        else
        {
            int sizeInventory = inventoryIn.getSizeInventory();

            for (int slotIndex = 0; slotIndex < sizeInventory; slotIndex++)
            {
                if (inventoryIn.getStackInSlot(slotIndex) != null)
                {
                    return false;
                }
            }
        }

        return true;
    }

    public static boolean captureDroppedItems(IHopper hopper)
    {
        IInventory hopperInventory = getHopperInventory(hopper);

        if (hopperInventory != null)
        {
            EnumFacing facing = EnumFacing.DOWN;

            if (isInventoryEmpty(hopperInventory, facing))
            {
                return false;
            }

            if (hopperInventory instanceof ISidedInventory)
            {
                ISidedInventory sidedInventory = (ISidedInventory)hopperInventory;
                int[] slots = sidedInventory.getSlotsForFace(facing);

                for (int index = 0; index < slots.length; index++)
                {
                    if (pullItemFromSlot(hopper, hopperInventory, slots[index], facing))
                    {
                        return true;
                    }
                }
            }
            else
            {
                int sizeInventory = hopperInventory.getSizeInventory();

                for (int slotIndex = 0; slotIndex < sizeInventory; slotIndex++)
                {
                    if (pullItemFromSlot(hopper, hopperInventory, slotIndex, facing))
                    {
                        return true;
                    }
                }
            }
        }
        else
        {
            for (EntityItem entityItem : getItemEntitiesAt(
                        hopper.getWorld(), hopper.getXPos(), hopper.getYPos() + 1.0, hopper.getZPos()
                    ))
            {
                if (putDropInInventoryAllSlots(hopper, entityItem))
                {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean pullItemFromSlot(IHopper hopper, IInventory inventoryIn, int index, EnumFacing direction)
    {
        ItemStack stackInSlot = inventoryIn.getStackInSlot(index);

        if (stackInSlot != null && canExtractItemFromSlot(inventoryIn, stackInSlot, index, direction))
        {
            ItemStack itemStack = stackInSlot.copy();
            ItemStack remainingStack = putStackInInventoryAllSlots(hopper, inventoryIn.decrStackSize(index, 1), null);

            if (remainingStack == null || remainingStack.stackSize == 0)
            {
                inventoryIn.markDirty();
                return true;
            }

            inventoryIn.setInventorySlotContents(index, itemStack);
        }

        return false;
    }

    public static boolean putDropInInventoryAllSlots(IInventory inventory, EntityItem itemIn)
    {
        boolean isFullyInserted = false;

        if (itemIn == null)
        {
            return false;
        }

        ItemStack itemStack = itemIn.getEntityItem().copy();
        ItemStack remainingStack = putStackInInventoryAllSlots(inventory, itemStack, null);

        if (remainingStack != null && remainingStack.stackSize != 0)
        {
            itemIn.setEntityItemStack(remainingStack);
        }
        else
        {
            isFullyInserted = true;
            itemIn.setDead();
        }

        return isFullyInserted;
    }

    public static ItemStack putStackInInventoryAllSlots(IInventory inventoryIn, ItemStack stack, EnumFacing side)
    {
        if (inventoryIn instanceof ISidedInventory && side != null)
        {
            ISidedInventory sidedInventory = (ISidedInventory)inventoryIn;
            int[] slots = sidedInventory.getSlotsForFace(side);

            for (int index = 0; index < slots.length && stack != null && stack.stackSize > 0; index++)
            {
                stack = insertStack(inventoryIn, stack, slots[index], side);
            }
        }
        else
        {
            int sizeInventory = inventoryIn.getSizeInventory();

            for (int slotIndex = 0; slotIndex < sizeInventory && stack != null && stack.stackSize > 0; slotIndex++)
            {
                stack = insertStack(inventoryIn, stack, slotIndex, side);
            }
        }

        if (stack != null && stack.stackSize == 0)
        {
            stack = null;
        }

        return stack;
    }

    private static boolean canInsertItemInSlot(IInventory inventoryIn, ItemStack stack, int index, EnumFacing side)
    {
        return !inventoryIn.isItemValidForSlot(index, stack)
               ? false
               : !(inventoryIn instanceof ISidedInventory) || ((ISidedInventory)inventoryIn).canInsertItem(index, stack, side);
    }

    private static boolean canExtractItemFromSlot(IInventory inventoryIn, ItemStack stack, int index, EnumFacing side)
    {
        return !(inventoryIn instanceof ISidedInventory) || ((ISidedInventory)inventoryIn).canExtractItem(index, stack, side);
    }

    private static ItemStack insertStack(IInventory inventoryIn, ItemStack stack, int index, EnumFacing side)
    {
        ItemStack stackInSlot = inventoryIn.getStackInSlot(index);

        if (canInsertItemInSlot(inventoryIn, stack, index, side))
        {
            boolean hasInserted = false;

            if (stackInSlot == null)
            {
                inventoryIn.setInventorySlotContents(index, stack);
                stack = null;
                hasInserted = true;
            }
            else if (canCombine(stackInSlot, stack))
            {
                int freeSpace = stack.getMaxStackSize() - stackInSlot.stackSize;
                int transferAmount = Math.min(stack.stackSize, freeSpace);
                stack.stackSize -= transferAmount;
                stackInSlot.stackSize += transferAmount;
                hasInserted = transferAmount > 0;
            }

            if (hasInserted)
            {
                if (inventoryIn instanceof TileEntityHopper)
                {
                    TileEntityHopper tileEntityHopper = (TileEntityHopper)inventoryIn;

                    if (tileEntityHopper.mayTransfer())
                    {
                        tileEntityHopper.setTransferCooldown(8);
                    }

                    inventoryIn.markDirty();
                }

                inventoryIn.markDirty();
            }
        }

        return stack;
    }

    private IInventory getInventoryForHopperTransfer()
    {
        EnumFacing facing = BlockHopper.getFacing(this.getBlockMetadata());
        return getInventoryAtPosition(
                   this.getWorld(),
                   this.pos.getX() + facing.getFrontOffsetX(),
                   this.pos.getY() + facing.getFrontOffsetY(),
                   this.pos.getZ() + facing.getFrontOffsetZ()
               );
    }

    public static IInventory getHopperInventory(IHopper hopper)
    {
        return getInventoryAtPosition(hopper.getWorld(), hopper.getXPos(), hopper.getYPos() + 1.0, hopper.getZPos());
    }

    public static List<EntityItem> getItemEntitiesAt(World world, double centerX, double centerY, double centerZ)
    {
        return world.getEntitiesWithinAABB(
                   EntityItem.class,
                   new AxisAlignedBB(centerX - 0.5, centerY - 0.5, centerZ - 0.5, centerX + 0.5, centerY + 0.5, centerZ + 0.5),
                   EntitySelectors.selectAnything
               );
    }

    public static IInventory getInventoryAtPosition(World worldIn, double x, double y, double z)
    {
        IInventory inventory = null;
        int blockX = MathHelper.floor_double(x);
        int blockY = MathHelper.floor_double(y);
        int blockZ = MathHelper.floor_double(z);
        BlockPos blockPos = new BlockPos(blockX, blockY, blockZ);
        Block block = worldIn.getBlockState(blockPos).getBlock();

        if (block.hasTileEntity())
        {
            TileEntity tileEntity = worldIn.getTileEntity(blockPos);

            if (tileEntity instanceof IInventory)
            {
                inventory = (IInventory)tileEntity;

                if (inventory instanceof TileEntityChest && block instanceof BlockChest)
                {
                    inventory = ((BlockChest)block).getLockableContainer(worldIn, blockPos);
                }
            }
        }

        if (inventory == null)
        {
            List<Entity> entitiesInAABBexcluding = worldIn.getEntitiesInAABBexcluding(
                                    null,
                                    new AxisAlignedBB(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z + 0.5),
                                    EntitySelectors.selectInventories
                                );

            if (entitiesInAABBexcluding.size() > 0)
            {
                inventory = (IInventory)entitiesInAABBexcluding.get(worldIn.rand.nextInt(entitiesInAABBexcluding.size()));
            }
        }

        return inventory;
    }

    private static boolean canCombine(ItemStack stack1, ItemStack stack2)
    {
        if (stack1.getItem() != stack2.getItem())
        {
            return false;
        }
        else if (stack1.getMetadata() != stack2.getMetadata())
        {
            return false;
        }
        else
        {
            return stack1.stackSize > stack1.getMaxStackSize() ? false : ItemStack.areItemStackTagsEqual(stack1, stack2);
        }
    }

    @Override
    public double getXPos()
    {
        return this.pos.getX() + 0.5;
    }

    @Override
    public double getYPos()
    {
        return this.pos.getY() + 0.5;
    }

    @Override
    public double getZPos()
    {
        return this.pos.getZ() + 0.5;
    }

    public void setTransferCooldown(int ticks)
    {
        this.transferCooldown = ticks;
    }

    public boolean isOnTransferCooldown()
    {
        return this.transferCooldown > 0;
    }

    public boolean mayTransfer()
    {
        return this.transferCooldown <= 1;
    }

    @Override
    public String getGuiID()
    {
        return "minecraft:hopper";
    }

    @Override
    public Container createContainer(InventoryPlayer playerInventory, EntityPlayer playerIn)
    {
        return new ContainerHopper(playerInventory, this, playerIn);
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
        for (int index = 0; index < this.inventory.length; index++)
        {
            this.inventory[index] = null;
        }
    }
}
