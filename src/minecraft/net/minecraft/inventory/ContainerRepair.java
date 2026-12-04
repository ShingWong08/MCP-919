package net.minecraft.inventory;

import java.util.Map;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ContainerRepair extends Container
{
    private static final Logger logger = LogManager.getLogger();
    private IInventory outputSlot = new InventoryCraftResult();
    private IInventory inputSlots = new InventoryBasic("Repair", true, 2)
    {
        @Override
        public void markDirty()
        {
            super.markDirty();
            ContainerRepair.this.onCraftMatrixChanged(this);
        }
    };
    private World theWorld;
    private BlockPos selfPosition;
    public int maximumCost;
    private int materialCost;
    private String repairedItemName;
    private final EntityPlayer thePlayer;

    public ContainerRepair(InventoryPlayer playerInventory, World worldIn, EntityPlayer player)
    {
        this(playerInventory, worldIn, BlockPos.ORIGIN, player);
    }

    public ContainerRepair(InventoryPlayer playerInventory, final World worldIn, final BlockPos blockPosIn, EntityPlayer player)
    {
        this.selfPosition = blockPosIn;
        this.theWorld = worldIn;
        this.thePlayer = player;
        this.addSlotToContainer(new Slot(this.inputSlots, 0, 27, 47));
        this.addSlotToContainer(new Slot(this.inputSlots, 1, 76, 47));
        this.addSlotToContainer(
            new Slot(this.outputSlot, 2, 134, 47)
            {
                @Override
                public boolean isItemValid(ItemStack stack)
                {
                    return false;
                }
                @Override
                public boolean canTakeStack(EntityPlayer playerIn)
                {
                    return (playerIn.capabilities.isCreativeMode || playerIn.experienceLevel >= ContainerRepair.this.maximumCost)
                           && ContainerRepair.this.maximumCost > 0
                           && this.getHasStack();
                }
                @Override
                public void onPickupFromSlot(EntityPlayer playerIn, ItemStack stack)
                {
                    if (!playerIn.capabilities.isCreativeMode)
                    {
                        playerIn.addExperienceLevel(-ContainerRepair.this.maximumCost);
                    }

                    ContainerRepair.this.inputSlots.setInventorySlotContents(0, null);

                    if (ContainerRepair.this.materialCost > 0)
                    {
                        ItemStack stackInSlot = ContainerRepair.this.inputSlots.getStackInSlot(1);

                        if (stackInSlot != null && stackInSlot.stackSize > ContainerRepair.this.materialCost)
                        {
                            stackInSlot.stackSize = stackInSlot.stackSize - ContainerRepair.this.materialCost;
                            ContainerRepair.this.inputSlots.setInventorySlotContents(1, stackInSlot);
                        }
                        else
                        {
                            ContainerRepair.this.inputSlots.setInventorySlotContents(1, null);
                        }
                    }
                    else
                    {
                        ContainerRepair.this.inputSlots.setInventorySlotContents(1, null);
                    }

                    ContainerRepair.this.maximumCost = 0;
                    IBlockState blockState = worldIn.getBlockState(blockPosIn);

                    if (!playerIn.capabilities.isCreativeMode
                        && !worldIn.isRemote
                        && blockState.getBlock() == Blocks.anvil
                        && playerIn.getRNG().nextFloat() < 0.12F)
                    {
                        int value = blockState.getValue(BlockAnvil.DAMAGE);

                        if (++value > 2)
                        {
                            worldIn.setBlockToAir(blockPosIn);
                            worldIn.playAuxSFX(1020, blockPosIn, 0);
                        }
                        else
                        {
                            worldIn.setBlockState(blockPosIn, blockState.withProperty(BlockAnvil.DAMAGE, value), 2);
                            worldIn.playAuxSFX(1021, blockPosIn, 0);
                        }
                    }
                    else if (!worldIn.isRemote)
                    {
                        worldIn.playAuxSFX(1021, blockPosIn, 0);
                    }
                }
            }
        );

        for (int playerRow = 0; playerRow < 3; playerRow++)
        {
            for (int playerColumn = 0; playerColumn < 9; playerColumn++)
            {
                this.addSlotToContainer(new Slot(playerInventory, playerColumn + playerRow * 9 + 9, 8 + playerColumn * 18, 84 + playerRow * 18));
            }
        }

        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
        {
            this.addSlotToContainer(new Slot(playerInventory, hotbarSlot, 8 + hotbarSlot * 18, 142));
        }
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventoryIn)
    {
        super.onCraftMatrixChanged(inventoryIn);

        if (inventoryIn == this.inputSlots)
        {
            this.updateRepairOutput();
        }
    }

    public void updateRepairOutput()
    {
        int firstUnused = 0;
        int secondUnused = 1;
        int thirdUnused = 1;
        int fourthUnused = 1;
        int fifthUnused = 2;
        int sixthUnused = 1;
        int seventhUnused = 1;
        ItemStack stackInSlot = this.inputSlots.getStackInSlot(0);
        this.maximumCost = 1;
        int operationCost = 0;
        int priorRepairCost = 0;
        int renameCost = 0;

        if (stackInSlot == null)
        {
            this.outputSlot.setInventorySlotContents(0, null);
            this.maximumCost = 0;
        }
        else
        {
            ItemStack itemStack = stackInSlot.copy();
            ItemStack secondInputStack = this.inputSlots.getStackInSlot(1);
            Map<Integer, Integer> enchantments = EnchantmentHelper.getEnchantments(itemStack);
            boolean isEnchantedBook = false;
            priorRepairCost += stackInSlot.getRepairCost() + (secondInputStack == null ? 0 : secondInputStack.getRepairCost());
            this.materialCost = 0;

            if (secondInputStack != null)
            {
                isEnchantedBook = secondInputStack.getItem() == Items.enchanted_book && Items.enchanted_book.getEnchantments(secondInputStack).tagCount() > 0;

                if (itemStack.isItemStackDamageable() && itemStack.getItem().getIsRepairable(stackInSlot, secondInputStack))
                {
                    int repairAmount = Math.min(itemStack.getItemDamage(), itemStack.getMaxDamage() / 4);

                    if (repairAmount <= 0)
                    {
                        this.outputSlot.setInventorySlotContents(0, null);
                        this.maximumCost = 0;
                        return;
                    }

                    int materialCost;

                    for (materialCost = 0; repairAmount > 0 && materialCost < secondInputStack.stackSize; materialCost++)
                    {
                        int meta = itemStack.getItemDamage() - repairAmount;
                        itemStack.setItemDamage(meta);
                        operationCost++;
                        repairAmount = Math.min(itemStack.getItemDamage(), itemStack.getMaxDamage() / 4);
                    }

                    this.materialCost = materialCost;
                }
                else
                {
                    if (!isEnchantedBook && (itemStack.getItem() != secondInputStack.getItem() || !itemStack.isItemStackDamageable()))
                    {
                        this.outputSlot.setInventorySlotContents(0, null);
                        this.maximumCost = 0;
                        return;
                    }

                    if (itemStack.isItemStackDamageable() && !isEnchantedBook)
                    {
                        int firstDurability = stackInSlot.getMaxDamage() - stackInSlot.getItemDamage();
                        int secondDurability = secondInputStack.getMaxDamage() - secondInputStack.getItemDamage();
                        int addedDurability = secondDurability + itemStack.getMaxDamage() * 12 / 100;
                        int combinedDurability = firstDurability + addedDurability;
                        int newDamage = itemStack.getMaxDamage() - combinedDurability;

                        if (newDamage < 0)
                        {
                            newDamage = 0;
                        }

                        if (newDamage < itemStack.getMetadata())
                        {
                            itemStack.setItemDamage(newDamage);
                            operationCost += 2;
                        }
                    }

                    Map<Integer, Integer> secondInputEnchantments = EnchantmentHelper.getEnchantments(secondInputStack);

                    for (int enchID : secondInputEnchantments.keySet())
                    {
                        Enchantment enchantment = Enchantment.getEnchantmentById(enchID);

                        if (enchantment != null)
                        {
                            int currentLevel = enchantments.containsKey(enchID) ? enchantments.get(enchID) : 0;
                            int newLevel = secondInputEnchantments.get(enchID);
                            newLevel = currentLevel == newLevel ? ++newLevel : Math.max(newLevel, currentLevel);
                            boolean canApply = enchantment.canApply(stackInSlot);

                            if (this.thePlayer.capabilities.isCreativeMode || stackInSlot.getItem() == Items.enchanted_book)
                            {
                                canApply = true;
                            }

                            for (int otherEnchID : enchantments.keySet())
                            {
                                if (otherEnchID != enchID && !enchantment.canApplyTogether(Enchantment.getEnchantmentById(otherEnchID)))
                                {
                                    canApply = false;
                                    operationCost++;
                                }
                            }

                            if (canApply)
                            {
                                if (newLevel > enchantment.getMaxLevel())
                                {
                                    newLevel = enchantment.getMaxLevel();
                                }

                                enchantments.put(enchID, newLevel);
                                int rarityCost = 0;

                                switch (enchantment.getWeight())
                                {
                                    case 1:
                                        rarityCost = 8;
                                        break;

                                    case 2:
                                        rarityCost = 4;

                                    case 3:
                                    case 4:
                                    case 6:
                                    case 7:
                                    case 8:
                                    case 9:
                                    default:
                                        break;

                                    case 5:
                                        rarityCost = 2;
                                        break;

                                    case 10:
                                        rarityCost = 1;
                                }

                                if (isEnchantedBook)
                                {
                                    rarityCost = Math.max(1, rarityCost / 2);
                                }

                                operationCost += rarityCost * newLevel;
                            }
                        }
                    }
                }
            }

            if (StringUtils.isBlank(this.repairedItemName))
            {
                if (stackInSlot.hasDisplayName())
                {
                    renameCost = 1;
                    operationCost += renameCost;
                    itemStack.clearCustomName();
                }
            }
            else if (!this.repairedItemName.equals(stackInSlot.getDisplayName()))
            {
                renameCost = 1;
                operationCost += renameCost;
                itemStack.setStackDisplayName(this.repairedItemName);
            }

            this.maximumCost = priorRepairCost + operationCost;

            if (operationCost <= 0)
            {
                itemStack = null;
            }

            if (renameCost == operationCost && renameCost > 0 && this.maximumCost >= 40)
            {
                this.maximumCost = 39;
            }

            if (this.maximumCost >= 40 && !this.thePlayer.capabilities.isCreativeMode)
            {
                itemStack = null;
            }

            if (itemStack != null)
            {
                int repairCost = itemStack.getRepairCost();

                if (secondInputStack != null && repairCost < secondInputStack.getRepairCost())
                {
                    repairCost = secondInputStack.getRepairCost();
                }

                repairCost = repairCost * 2 + 1;
                itemStack.setRepairCost(repairCost);
                EnchantmentHelper.setEnchantments(enchantments, itemStack);
            }

            this.outputSlot.setInventorySlotContents(0, itemStack);
            this.detectAndSendChanges();
        }
    }

    @Override
    public void onCraftGuiOpened(ICrafting listener)
    {
        super.onCraftGuiOpened(listener);
        listener.sendProgressBarUpdate(this, 0, this.maximumCost);
    }

    @Override
    public void updateProgressBar(int id, int data)
    {
        if (id == 0)
        {
            this.maximumCost = data;
        }
    }

    @Override
    public void onContainerClosed(EntityPlayer playerIn)
    {
        super.onContainerClosed(playerIn);

        if (!this.theWorld.isRemote)
        {
            for (int index = 0; index < this.inputSlots.getSizeInventory(); index++)
            {
                ItemStack itemStack = this.inputSlots.removeStackFromSlot(index);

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
        return this.theWorld.getBlockState(this.selfPosition).getBlock() != Blocks.anvil
               ? false
               : !(
                   playerIn.getDistanceSq(
                       this.selfPosition.getX() + 0.5, this.selfPosition.getY() + 0.5, this.selfPosition.getZ() + 0.5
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

            if (index == 2)
            {
                if (!this.mergeItemStack(stack, 3, 39, true))
                {
                    return null;
                }

                slot.onSlotChange(stack, itemStack);
            }
            else if (index != 0 && index != 1)
            {
                if (index >= 3 && index < 39 && !this.mergeItemStack(stack, 0, 2, false))
                {
                    return null;
                }
            }
            else if (!this.mergeItemStack(stack, 3, 39, false))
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

    public void updateItemName(String newName)
    {
        this.repairedItemName = newName;

        if (this.getSlot(2).getHasStack())
        {
            ItemStack stack = this.getSlot(2).getStack();

            if (StringUtils.isBlank(newName))
            {
                stack.clearCustomName();
            }
            else
            {
                stack.setStackDisplayName(this.repairedItemName);
            }
        }

        this.updateRepairOutput();
    }
}
