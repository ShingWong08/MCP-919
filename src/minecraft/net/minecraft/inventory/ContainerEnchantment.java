package net.minecraft.inventory;

import java.util.List;
import java.util.Random;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class ContainerEnchantment extends Container
{
    public IInventory tableInventory = new InventoryBasic("Enchant", true, 2)
    {
        @Override
        public int getInventoryStackLimit()
        {
            return 64;
        }
        @Override
        public void markDirty()
        {
            super.markDirty();
            ContainerEnchantment.this.onCraftMatrixChanged(this);
        }
    };
    private World worldPointer;
    private BlockPos position;
    private Random rand = new Random();
    public int xpSeed;
    public int[] enchantLevels = new int[3];
    public int[] enchantmentIds = new int[] {-1, -1, -1};

    public ContainerEnchantment(InventoryPlayer playerInv, World worldIn)
    {
        this(playerInv, worldIn, BlockPos.ORIGIN);
    }

    public ContainerEnchantment(InventoryPlayer playerInv, World worldIn, BlockPos pos)
    {
        this.worldPointer = worldIn;
        this.position = pos;
        this.xpSeed = playerInv.player.getXPSeed();
        this.addSlotToContainer(new Slot(this.tableInventory, 0, 15, 47)
        {
            @Override
            public boolean isItemValid(ItemStack stack)
            {
                return true;
            }
            @Override
            public int getSlotStackLimit()
            {
                return 1;
            }
        });
        this.addSlotToContainer(new Slot(this.tableInventory, 1, 35, 47)
        {
            @Override
            public boolean isItemValid(ItemStack stack)
            {
                return stack.getItem() == Items.dye && EnumDyeColor.byDyeDamage(stack.getMetadata()) == EnumDyeColor.BLUE;
            }
        });

        for (int row = 0; row < 3; row++)
        {
            for (int column = 0; column < 9; column++)
            {
                this.addSlotToContainer(new Slot(playerInv, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }

        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
        {
            this.addSlotToContainer(new Slot(playerInv, hotbarSlot, 8 + hotbarSlot * 18, 142));
        }
    }

    @Override
    public void onCraftGuiOpened(ICrafting listener)
    {
        super.onCraftGuiOpened(listener);
        listener.sendProgressBarUpdate(this, 0, this.enchantLevels[0]);
        listener.sendProgressBarUpdate(this, 1, this.enchantLevels[1]);
        listener.sendProgressBarUpdate(this, 2, this.enchantLevels[2]);
        listener.sendProgressBarUpdate(this, 3, this.xpSeed & -16);
        listener.sendProgressBarUpdate(this, 4, this.enchantmentIds[0]);
        listener.sendProgressBarUpdate(this, 5, this.enchantmentIds[1]);
        listener.sendProgressBarUpdate(this, 6, this.enchantmentIds[2]);
    }

    @Override
    public void detectAndSendChanges()
    {
        super.detectAndSendChanges();

        for (int index = 0; index < this.crafters.size(); index++)
        {
            ICrafting crafting = this.crafters.get(index);
            crafting.sendProgressBarUpdate(this, 0, this.enchantLevels[0]);
            crafting.sendProgressBarUpdate(this, 1, this.enchantLevels[1]);
            crafting.sendProgressBarUpdate(this, 2, this.enchantLevels[2]);
            crafting.sendProgressBarUpdate(this, 3, this.xpSeed & -16);
            crafting.sendProgressBarUpdate(this, 4, this.enchantmentIds[0]);
            crafting.sendProgressBarUpdate(this, 5, this.enchantmentIds[1]);
            crafting.sendProgressBarUpdate(this, 6, this.enchantmentIds[2]);
        }
    }

    @Override
    public void updateProgressBar(int id, int data)
    {
        if (id >= 0 && id <= 2)
        {
            this.enchantLevels[id] = data;
        }
        else if (id == 3)
        {
            this.xpSeed = data;
        }
        else if (id >= 4 && id <= 6)
        {
            this.enchantmentIds[id - 4] = data;
        }
        else
        {
            super.updateProgressBar(id, data);
        }
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventoryIn)
    {
        if (inventoryIn == this.tableInventory)
        {
            ItemStack stackInSlot = inventoryIn.getStackInSlot(0);

            if (stackInSlot != null && stackInSlot.isItemEnchantable())
            {
                if (!this.worldPointer.isRemote)
                {
                    int power = 0;

                    for (int index = -1; index <= 1; index++)
                    {
                        for (int offsetX = -1; offsetX <= 1; offsetX++)
                        {
                            if ((index != 0 || offsetX != 0)
                                    && this.worldPointer.isAirBlock(this.position.add(offsetX, 0, index))
                                    && this.worldPointer.isAirBlock(this.position.add(offsetX, 1, index)))
                            {
                                if (this.worldPointer.getBlockState(this.position.add(offsetX * 2, 0, index * 2)).getBlock() == Blocks.bookshelf)
                                {
                                    power++;
                                }

                                if (this.worldPointer.getBlockState(this.position.add(offsetX * 2, 1, index * 2)).getBlock() == Blocks.bookshelf)
                                {
                                    power++;
                                }

                                if (offsetX != 0 && index != 0)
                                {
                                    if (this.worldPointer.getBlockState(this.position.add(offsetX * 2, 0, index)).getBlock() == Blocks.bookshelf)
                                    {
                                        power++;
                                    }

                                    if (this.worldPointer.getBlockState(this.position.add(offsetX * 2, 1, index)).getBlock() == Blocks.bookshelf)
                                    {
                                        power++;
                                    }

                                    if (this.worldPointer.getBlockState(this.position.add(offsetX, 0, index * 2)).getBlock() == Blocks.bookshelf)
                                    {
                                        power++;
                                    }

                                    if (this.worldPointer.getBlockState(this.position.add(offsetX, 1, index * 2)).getBlock() == Blocks.bookshelf)
                                    {
                                        power++;
                                    }
                                }
                            }
                        }
                    }

                    this.rand.setSeed(this.xpSeed);

                    for (int levelSlot = 0; levelSlot < 3; levelSlot++)
                    {
                        this.enchantLevels[levelSlot] = EnchantmentHelper.calcItemStackEnchantability(this.rand, levelSlot, power, stackInSlot);
                        this.enchantmentIds[levelSlot] = -1;

                        if (this.enchantLevels[levelSlot] < levelSlot + 1)
                        {
                            this.enchantLevels[levelSlot] = 0;
                        }
                    }

                    for (int enchantSlot = 0; enchantSlot < 3; enchantSlot++)
                    {
                        if (this.enchantLevels[enchantSlot] > 0)
                        {
                            List<EnchantmentData> enchantmentList = this.getEnchantmentList(stackInSlot, enchantSlot, this.enchantLevels[enchantSlot]);

                            if (enchantmentList != null && !enchantmentList.isEmpty())
                            {
                                EnchantmentData enchantmentData = enchantmentList.get(this.rand.nextInt(enchantmentList.size()));
                                this.enchantmentIds[enchantSlot] = enchantmentData.enchantmentobj.effectId | enchantmentData.enchantmentLevel << 8;
                            }
                        }
                    }

                    this.detectAndSendChanges();
                }
            }
            else
            {
                for (int clearedSlot = 0; clearedSlot < 3; clearedSlot++)
                {
                    this.enchantLevels[clearedSlot] = 0;
                    this.enchantmentIds[clearedSlot] = -1;
                }
            }
        }
    }

    @Override
    public boolean enchantItem(EntityPlayer playerIn, int id)
    {
        ItemStack stackInSlot = this.tableInventory.getStackInSlot(0);
        ItemStack lapisStack = this.tableInventory.getStackInSlot(1);
        int levels = id + 1;

        if ((lapisStack == null || lapisStack.stackSize < levels) && !playerIn.capabilities.isCreativeMode)
        {
            return false;
        }

        if (this.enchantLevels[id] > 0
                && stackInSlot != null
                && (playerIn.experienceLevel >= levels && playerIn.experienceLevel >= this.enchantLevels[id] || playerIn.capabilities.isCreativeMode))
        {
            if (!this.worldPointer.isRemote)
            {
                List<EnchantmentData> enchantmentList = this.getEnchantmentList(stackInSlot, id, this.enchantLevels[id]);
                boolean isBook = stackInSlot.getItem() == Items.book;

                if (enchantmentList != null)
                {
                    playerIn.removeExperienceLevel(levels);

                    if (isBook)
                    {
                        stackInSlot.setItem(Items.enchanted_book);
                    }

                    for (int index = 0; index < enchantmentList.size(); index++)
                    {
                        EnchantmentData enchantmentData = enchantmentList.get(index);

                        if (isBook)
                        {
                            Items.enchanted_book.addEnchantment(stackInSlot, enchantmentData);
                        }
                        else
                        {
                            stackInSlot.addEnchantment(enchantmentData.enchantmentobj, enchantmentData.enchantmentLevel);
                        }
                    }

                    if (!playerIn.capabilities.isCreativeMode)
                    {
                        lapisStack.stackSize -= levels;

                        if (lapisStack.stackSize <= 0)
                        {
                            this.tableInventory.setInventorySlotContents(1, null);
                        }
                    }

                    playerIn.triggerAchievement(StatList.itemEnchantedStat);
                    this.tableInventory.markDirty();
                    this.xpSeed = playerIn.getXPSeed();
                    this.onCraftMatrixChanged(this.tableInventory);
                }
            }

            return true;
        }
        else
        {
            return false;
        }
    }

    private List<EnchantmentData> getEnchantmentList(ItemStack stack, int enchantSlot, int level)
    {
        this.rand.setSeed(this.xpSeed + enchantSlot);
        List<EnchantmentData> list = EnchantmentHelper.buildEnchantmentList(this.rand, stack, level);

        if (stack.getItem() == Items.book && list != null && list.size() > 1)
        {
            list.remove(this.rand.nextInt(list.size()));
        }

        return list;
    }

    public int getLapisAmount()
    {
        ItemStack stackInSlot = this.tableInventory.getStackInSlot(1);
        return stackInSlot == null ? 0 : stackInSlot.stackSize;
    }

    @Override
    public void onContainerClosed(EntityPlayer playerIn)
    {
        super.onContainerClosed(playerIn);

        if (!this.worldPointer.isRemote)
        {
            for (int index = 0; index < this.tableInventory.getSizeInventory(); index++)
            {
                ItemStack itemStack = this.tableInventory.removeStackFromSlot(index);

                if (itemStack != null)
                {
                    playerIn.dropPlayerItemWithRandomChoice(itemStack, false);
                }
            }
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn)
    {
        return this.worldPointer.getBlockState(this.position).getBlock() != Blocks.enchanting_table
               ? false
               : !(
                   playerIn.getDistanceSq(
                       this.position.getX() + 0.5, this.position.getY() + 0.5, this.position.getZ() + 0.5
                   )
                   > 64.0
               );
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
                if (!this.mergeItemStack(stack, 2, 38, true))
                {
                    return null;
                }
            }
            else if (index == 1)
            {
                if (!this.mergeItemStack(stack, 2, 38, true))
                {
                    return null;
                }
            }
            else if (stack.getItem() == Items.dye && EnumDyeColor.byDyeDamage(stack.getMetadata()) == EnumDyeColor.BLUE)
            {
                if (!this.mergeItemStack(stack, 1, 2, true))
                {
                    return null;
                }
            }
            else
            {
                if (this.inventorySlots.get(0).getHasStack() || !this.inventorySlots.get(0).isItemValid(stack))
                {
                    return null;
                }

                if (stack.hasTagCompound() && stack.stackSize == 1)
                {
                    this.inventorySlots.get(0).putStack(stack.copy());
                    stack.stackSize = 0;
                }
                else if (stack.stackSize >= 1)
                {
                    this.inventorySlots.get(0).putStack(new ItemStack(stack.getItem(), 1, stack.getMetadata()));
                    stack.stackSize--;
                }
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
}
