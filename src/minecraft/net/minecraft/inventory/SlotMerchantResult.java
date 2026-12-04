package net.minecraft.inventory;

import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.village.MerchantRecipe;

public class SlotMerchantResult extends Slot
{
    private final InventoryMerchant theMerchantInventory;
    private EntityPlayer thePlayer;
    private int removeCount;
    private final IMerchant theMerchant;

    public SlotMerchantResult(EntityPlayer player, IMerchant merchant, InventoryMerchant merchantInventory, int slotIndex, int xPosition, int yPosition)
    {
        super(merchantInventory, slotIndex, xPosition, yPosition);
        this.thePlayer = player;
        this.theMerchant = merchant;
        this.theMerchantInventory = merchantInventory;
    }

    @Override
    public boolean isItemValid(ItemStack stack)
    {
        return false;
    }

    @Override
    public ItemStack decrStackSize(int amount)
    {
        if (this.getHasStack())
        {
            this.removeCount = this.removeCount + Math.min(amount, this.getStack().stackSize);
        }

        return super.decrStackSize(amount);
    }

    @Override
    protected void onCrafting(ItemStack stack, int amount)
    {
        this.removeCount += amount;
        this.onCrafting(stack);
    }

    @Override
    protected void onCrafting(ItemStack stack)
    {
        stack.onCrafting(this.thePlayer.worldObj, this.thePlayer, this.removeCount);
        this.removeCount = 0;
    }

    @Override
    public void onPickupFromSlot(EntityPlayer playerIn, ItemStack stack)
    {
        this.onCrafting(stack);
        MerchantRecipe currentRecipe = this.theMerchantInventory.getCurrentRecipe();

        if (currentRecipe != null)
        {
            ItemStack stackInSlot = this.theMerchantInventory.getStackInSlot(0);
            ItemStack secondInputStack = this.theMerchantInventory.getStackInSlot(1);

            if (this.doTrade(currentRecipe, stackInSlot, secondInputStack) || this.doTrade(currentRecipe, secondInputStack, stackInSlot))
            {
                this.theMerchant.useRecipe(currentRecipe);
                playerIn.triggerAchievement(StatList.timesTradedWithVillagerStat);

                if (stackInSlot != null && stackInSlot.stackSize <= 0)
                {
                    stackInSlot = null;
                }

                if (secondInputStack != null && secondInputStack.stackSize <= 0)
                {
                    secondInputStack = null;
                }

                this.theMerchantInventory.setInventorySlotContents(0, stackInSlot);
                this.theMerchantInventory.setInventorySlotContents(1, secondInputStack);
            }
        }
    }

    private boolean doTrade(MerchantRecipe trade, ItemStack firstItem, ItemStack secondItem)
    {
        ItemStack itemToBuy = trade.getItemToBuy();
        ItemStack secondItemToBuy = trade.getSecondItemToBuy();

        if (firstItem != null && firstItem.getItem() == itemToBuy.getItem())
        {
            if (secondItemToBuy != null && secondItem != null && secondItemToBuy.getItem() == secondItem.getItem())
            {
                firstItem.stackSize = firstItem.stackSize - itemToBuy.stackSize;
                secondItem.stackSize = secondItem.stackSize - secondItemToBuy.stackSize;
                return true;
            }

            if (secondItemToBuy == null && secondItem == null)
            {
                firstItem.stackSize = firstItem.stackSize - itemToBuy.stackSize;
                return true;
            }
        }

        return false;
    }
}
