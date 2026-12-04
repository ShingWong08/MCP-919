package net.minecraft.inventory;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.MathHelper;

public class SlotFurnaceOutput extends Slot
{
    private EntityPlayer thePlayer;
    private int removeCount;

    public SlotFurnaceOutput(EntityPlayer player, IInventory inventoryIn, int slotIndex, int xPosition, int yPosition)
    {
        super(inventoryIn, slotIndex, xPosition, yPosition);
        this.thePlayer = player;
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
    public void onPickupFromSlot(EntityPlayer playerIn, ItemStack stack)
    {
        this.onCrafting(stack);
        super.onPickupFromSlot(playerIn, stack);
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

        if (!this.thePlayer.worldObj.isRemote)
        {
            int removeCount = this.removeCount;
            float smeltingExperience = FurnaceRecipes.instance().getSmeltingExperience(stack);

            if (smeltingExperience == 0.0F)
            {
                removeCount = 0;
            }
            else if (smeltingExperience < 1.0F)
            {
                int xpAmount = MathHelper.floor_float(removeCount * smeltingExperience);

                if (xpAmount < MathHelper.ceiling_float_int(removeCount * smeltingExperience) && Math.random() < removeCount * smeltingExperience - xpAmount)
                {
                    xpAmount++;
                }

                removeCount = xpAmount;
            }

            while (removeCount > 0)
            {
                int xpSplit = EntityXPOrb.getXPSplit(removeCount);
                removeCount -= xpSplit;
                this.thePlayer
                .worldObj
                .spawnEntityInWorld(
                    new EntityXPOrb(
                        this.thePlayer.worldObj,
                        this.thePlayer.posX,
                        this.thePlayer.posY + 0.5,
                        this.thePlayer.posZ + 0.5,
                        xpSplit
                    )
                );
            }
        }

        this.removeCount = 0;

        if (stack.getItem() == Items.iron_ingot)
        {
            this.thePlayer.triggerAchievement(AchievementList.acquireIron);
        }

        if (stack.getItem() == Items.cooked_fish)
        {
            this.thePlayer.triggerAchievement(AchievementList.cookFish);
        }
    }
}
